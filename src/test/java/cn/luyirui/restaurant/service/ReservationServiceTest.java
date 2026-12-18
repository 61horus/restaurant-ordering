package cn.luyirui.restaurant.service;

import cn.luyirui.restaurant.BaseSpringTest;
import cn.luyirui.restaurant.mapper.ReservationMapper;
import cn.luyirui.restaurant.pojo.Reservation;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 预约冲突的验收（D3 的核心）。
 *
 * <p>所有写操作都落在 2027-03 的测试时段上，跑完按日期区间清理，
 * 不碰 11 月那批演示数据。清理按时间范围、不按顾客编号——
 * 按业务字段删会把别人的真实行一起带走。
 */
public class ReservationServiceTest extends BaseSpringTest {

    /** 测试专用时段，离演示数据很远。 */
    private static final LocalDate TEST_DAY = LocalDate.of(2027, 3, 10);
    /** 桌位 5：4 个座位，测试日没有任何预约。 */
    private static final int TABLE_ID = 5;
    /** 顾客 1：演示数据里确定存在。 */
    private static final int CUSTOMER_ID = 1;

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private ReservationMapper reservationMapper;
    @Autowired
    private DataSource dataSource;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private JdbcTemplate jdbc;

    @Before
    public void cleanBefore() {
        jdbc = new JdbcTemplate(dataSource);
        cleanTestRange();
    }

    @After
    public void cleanAfter() {
        cleanTestRange();
    }

    private void cleanTestRange() {
        jdbc.update("DELETE FROM RESERVATION WHERE start_time >= '2027-01-01'");
    }

    private int rowsInTestRange() {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM RESERVATION WHERE start_time >= '2027-01-01'", Integer.class);
        return n == null ? 0 : n;
    }

    private static LocalDateTime at(String hhmm) {
        return LocalDateTime.of(TEST_DAY, LocalTime.parse(hhmm));
    }

    @Test
    public void springProxyIsCglibSoTransactionalWorks() {
        // Service 没实现接口，若代理方式是 JDK 动态代理，这里会是 false，
        // 也就是说 @Transactional 根本没生效，而代码不会有任何报错。
        assertTrue("ReservationService 必须是 CGLIB 代理，否则事务不生效",
                AopUtils.isCglibProxy(reservationService));
    }

    @Test
    public void freeSlotIsBooked() {
        BookingResult result = reservationService.book(TABLE_ID, CUSTOMER_ID, at("18:00"), 4);

        assertTrue("空时段应该订得上：" + result.getMessage(), result.isSuccess());
        assertNotNull("成功后应返回预约号", result.getReservationId());
        assertEquals("数据库里应多一行", 1, rowsInTestRange());
    }

    @Test
    public void backToBackSlotIsAllowed() {
        assertTrue(reservationService.book(TABLE_ID, CUSTOMER_ID, at("18:00"), 2).isSuccess());

        // 18:00—20:00 已存在，新预约从 20:00 开始：首尾相接，允许
        BookingResult second = reservationService.book(TABLE_ID, CUSTOMER_ID, at("20:00"), 2);

        assertTrue("首尾相接不算冲突，应该订得上：" + second.getMessage(), second.isSuccess());
        assertEquals(2, rowsInTestRange());
    }

    @Test
    public void overlappingSlotIsRejectedAndNothingIsWritten() {
        reservationService.book(TABLE_ID, CUSTOMER_ID, at("18:00"), 2);

        int before = rowsInTestRange();
        BookingResult second = reservationService.book(TABLE_ID, CUSTOMER_ID, at("19:00"), 2);

        assertFalse("19:00 与 18:00—20:00 相交，必须拒绝", second.isSuccess());
        assertTrue("提示里应给出可读原因，实际：" + second.getMessage(),
                second.getMessage().contains("该时段已被预约"));
        assertTrue("提示里应带冲突的预约号，实际：" + second.getMessage(),
                second.getMessage().contains("预约号"));
        assertEquals("被拒时库里不能多行", before, rowsInTestRange());
        assertNull("失败时不该有预约号", second.getReservationId());
    }

    @Test
    public void minuteGranularityIsEnforced() {
        BookingResult result = reservationService.book(TABLE_ID, CUSTOMER_ID, at("19:59"), 2);

        assertFalse("19:59 不是整点或半点，必须拒绝", result.isSuccess());
        // 注意：这里是 R3 粒度规则拒绝的，不是 R2 重叠规则。
        // 需求文档 A2 写的是"把开始时间改成 19:59 必须被拒"，
        // 如果只有粒度规则，A2 会以错误的理由通过——所以重叠要另用 19:30 验。
        assertTrue("应提示时间粒度问题，实际：" + result.getMessage(),
                result.getMessage().contains("整点或半点"));
        assertEquals(0, rowsInTestRange());
    }

    @Test
    public void partyLargerThanSeatsIsRejected() {
        BookingResult result = reservationService.book(TABLE_ID, CUSTOMER_ID, at("18:00"), 99);

        assertFalse("坐不下就不能订", result.isSuccess());
        assertTrue("应提示座位数不足，实际：" + result.getMessage(),
                result.getMessage().contains("座位"));
        assertEquals(0, rowsInTestRange());
    }

    /**
     * 并发：两个线程同时订同一张桌的同一时段，必须只有一个成功。
     *
     * <p>这里能拦住问题的只有"先锁桌位行、再查冲突"。
     * 去掉 FOR UPDATE 后，两个线程会同时查到无冲突、同时插入，两行都进库。
     */
    @Test
    public void concurrentBookingOnlyOneSucceeds() throws Exception {
        final LocalDateTime start = at("18:00");
        final int threads = 2;
        final CountDownLatch ready = new CountDownLatch(threads);
        final CountDownLatch go = new CountDownLatch(1);
        final AtomicInteger success = new AtomicInteger();
        final AtomicInteger failure = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    BookingResult r = reservationService.book(TABLE_ID, CUSTOMER_ID, start, 2);
                    if (r.isSuccess()) {
                        success.incrementAndGet();
                    } else {
                        failure.incrementAndGet();
                    }
                } catch (Exception e) {
                    failure.incrementAndGet();
                }
                return null;
            });
        }

        ready.await(5, TimeUnit.SECONDS);
        go.countDown();
        pool.shutdown();
        assertTrue("线程没在 15 秒内跑完", pool.awaitTermination(15, TimeUnit.SECONDS));

        System.out.println("并发结果：成功 " + success.get() + " 次，失败 " + failure.get() + " 次");
        assertEquals("同一时段只允许一个成功", 1, success.get());
        assertEquals("另一个必须被拒", 1, failure.get());
        assertEquals("库里只能有一行", 1, rowsInTestRange());
    }

    /**
     * 数据库兜底：绕过应用直接插一条重叠预约，触发器必须拦住。
     * 这一条是"应用层判 + 数据库层兜"里的后半句。
     */
    @Test
    public void triggerRejectsOverlapEvenWhenServiceIsBypassed() {
        reservationService.book(TABLE_ID, CUSTOMER_ID, at("18:00"), 2);

        Reservation sneaky = new Reservation();
        sneaky.setCustomerId(CUSTOMER_ID);
        sneaky.setTableId(TABLE_ID);
        sneaky.setStartTime(at("19:00"));
        sneaky.setEndTime(at("21:00"));
        sneaky.setPartySize(2);
        sneaky.setStatus("BOOKED");

        boolean blocked = false;
        try {
            reservationMapper.insert(sneaky);
        } catch (RuntimeException expected) {
            blocked = true;
            System.out.println("触发器拦住了直接插入：" + expected.getMessage());
        }

        assertTrue("绕过 Service 直接插入重叠预约，触发器应该拦住", blocked);
        assertEquals("被拦下后库里仍只有一行", 1, rowsInTestRange());
    }

    /**
     * 事务回滚：在事务里写一行然后抛异常，提交时这一行必须消失。
     * 验证的是 DataSourceTransactionManager 真的在管这段连接。
     */
    @Test
    public void transactionRollsBackWhenExceptionThrown() {
        try {
            transactionTemplate.execute(status -> {
                Reservation r = new Reservation();
                r.setCustomerId(CUSTOMER_ID);
                r.setTableId(TABLE_ID);
                r.setStartTime(at("18:00"));
                r.setEndTime(at("20:00"));
                r.setPartySize(2);
                r.setStatus("BOOKED");
                reservationMapper.insert(r);

                throw new IllegalStateException("故意失败");
            });
        } catch (IllegalStateException expected) {
            // 预期内
        }

        List<Reservation> rows = jdbc.query(
                "SELECT * FROM RESERVATION WHERE start_time >= '2027-01-01'",
                (rs, i) -> new Reservation());
        assertTrue("事务回滚后不应留下任何行", rows.isEmpty());
    }
}
