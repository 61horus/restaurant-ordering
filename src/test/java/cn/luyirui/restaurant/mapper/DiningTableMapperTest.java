package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.DiningTable;
import cn.luyirui.restaurant.util.MyBatisUtils;
import org.apache.ibatis.session.SqlSession;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 空桌查询的验收。
 *
 * <p>用演示数据里确定存在的两条预约来验：
 * 桌位 1 在 11-20 18:00—20:00 被占，桌位 3 在 11-20 19:00—21:00 被占。
 */
public class DiningTableMapperTest {

    private static final LocalDateTime FROM = LocalDateTime.of(2026, 11, 20, 18, 0);
    private static final LocalDateTime TO = LocalDateTime.of(2026, 11, 20, 20, 0);

    private Set<Integer> availableIds(LocalDateTime from, LocalDateTime to, int partySize) {
        try (SqlSession session = MyBatisUtils.openSession()) {
            return session.getMapper(DiningTableMapper.class)
                    .findAvailable(from, to, partySize)
                    .stream()
                    .map(DiningTable::getTableId)
                    .collect(Collectors.toSet());
        }
    }

    @Test
    public void overlappingReservationsAreExcluded() {
        Set<Integer> ids = availableIds(FROM, TO, 2);
        System.out.println("18:00-20:00 可用桌: " + ids);
        assertFalse("桌位 1 在 18:00-20:00 已被预约，不该出现", ids.contains(1));
        assertFalse("桌位 3 的预约 19:00-21:00 与目标时段相交，不该出现", ids.contains(3));
        assertFalse("总该剩下一些空桌", ids.isEmpty());
    }

    @Test
    public void backToBackReservationIsAllowed() {
        // 桌位 1 的预约 20:00 结束，从 20:00 开始的新时段不算冲突
        Set<Integer> ids = availableIds(LocalDateTime.of(2026, 11, 20, 20, 0),
                                        LocalDateTime.of(2026, 11, 20, 22, 0), 2);
        assertTrue("首尾相接不算冲突，桌位 1 应该可用", ids.contains(1));
        assertFalse("桌位 3 的预约到 21:00 才结束，仍该被排除", ids.contains(3));
    }

    @Test
    public void seatCountFiltersSmallTables() {
        Set<Integer> ids = availableIds(LocalDateTime.of(2026, 12, 25, 18, 0),
                                        LocalDateTime.of(2026, 12, 25, 20, 0), 8);
        try (SqlSession session = MyBatisUtils.openSession()) {
            DiningTableMapper mapper = session.getMapper(DiningTableMapper.class);
            List<DiningTable> all = mapper.findAll();
            for (DiningTable t : all) {
                if (ids.contains(t.getTableId())) {
                    assertTrue("返回的桌位必须坐得下，桌号 " + t.getTableNo(),
                            t.getSeatCount() >= 8);
                }
            }
        }
    }

    @Test
    public void freeDayReturnsEveryTable() {
        try (SqlSession session = MyBatisUtils.openSession()) {
            DiningTableMapper mapper = session.getMapper(DiningTableMapper.class);
            int all = mapper.findAll().size();
            int available = mapper.findAvailable(LocalDateTime.of(2026, 12, 25, 10, 0),
                                                 LocalDateTime.of(2026, 12, 25, 11, 0), 1).size();
            assertEquals("没有任何预约的时段，全部桌位都应可用", all, available);
        }
    }

    @Test
    public void impossiblePartySizeReturnsNothing() {
        assertTrue("99 人没有桌位坐得下，应返回空",
                availableIds(LocalDateTime.of(2026, 12, 25, 18, 0),
                             LocalDateTime.of(2026, 12, 25, 20, 0), 99).isEmpty());
    }
}
