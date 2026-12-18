package cn.luyirui.restaurant.service;

import cn.luyirui.restaurant.mapper.DiningTableMapper;
import cn.luyirui.restaurant.mapper.ReservationMapper;
import cn.luyirui.restaurant.pojo.DiningTable;
import cn.luyirui.restaurant.pojo.Reservation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约业务：判定冲突并落库，整个过程在一个事务里。
 *
 * <p>三个规则都在这里把关，不依赖页面：
 * R3 时间粒度（整点或半点）、R4 人数不超过座位数、R2 时段不重叠。
 *
 * <p>并发的正确性靠两点配合：
 * 1) 先对桌位行 {@code SELECT ... FOR UPDATE}，把同一张桌的预约串行化；
 * 2) 再查冲突，因为锁已经拿到，这次查到的结果在事务结束前不会被别人改变。
 * 顺序不能反：先查后锁等于没锁。
 */
@Service
public class ReservationService {

    /** R2：一次预约默认占用 120 分钟。 */
    private static final int DEFAULT_MINUTES = 120;

    private final DiningTableMapper diningTableMapper;
    private final ReservationMapper reservationMapper;

    public ReservationService(DiningTableMapper diningTableMapper,
                              ReservationMapper reservationMapper) {
        this.diningTableMapper = diningTableMapper;
        this.reservationMapper = reservationMapper;
    }

    /**
     * 为某位顾客预约某张桌。
     *
     * @param tableId    桌位编号
     * @param customerId 顾客编号（必须是已建档的顾客）
     * @param start      开始时间，分钟数必须是 00 或 30
     * @param partySize  用餐人数
     */
    @Transactional(rollbackFor = Exception.class)
    public BookingResult book(int tableId, int customerId, LocalDateTime start, int partySize) {
        if (start == null) {
            return BookingResult.fail("开始时间不能为空。");
        }
        // R3：时间粒度
        if (start.getMinute() != 0 && start.getMinute() != 30) {
            return BookingResult.fail("开始时间必须是整点或半点（分钟数为 00 或 30）。");
        }
        if (start.getSecond() != 0 || start.getNano() != 0) {
            return BookingResult.fail("开始时间不要带秒。");
        }
        if (partySize < 1) {
            return BookingResult.fail("用餐人数至少 1 人。");
        }

        LocalDateTime end = start.plusMinutes(DEFAULT_MINUTES);

        // 1) 先锁桌位行。拿不到锁就在这里等，等到的那一刻，别人的事务已经提交或回滚。
        DiningTable table = diningTableMapper.lockById(tableId);
        if (table == null) {
            return BookingResult.fail("桌位不存在：" + tableId);
        }

        // R4：人数不超座位
        if (partySize > table.getSeatCount()) {
            return BookingResult.fail(
                    table.getTableNo() + " 只有 " + table.getSeatCount()
                            + " 个座位，坐不下 " + partySize + " 人。");
        }

        // 2) 锁在手再查冲突，这次结果才可信
        List<Reservation> conflicts = reservationMapper.findConflicts(tableId, start, end);
        if (!conflicts.isEmpty()) {
            Reservation clash = conflicts.get(0);
            return BookingResult.fail("该时段已被预约："
                    + table.getTableNo() + " 在 " + clash.getStartText() + "—" + clash.getEndText()
                    + " 已有预约（预约号 " + clash.getReservationId() + "）。");
        }

        Reservation reservation = new Reservation();
        reservation.setCustomerId(customerId);
        reservation.setTableId(tableId);
        reservation.setStartTime(start);
        reservation.setEndTime(end);
        reservation.setPartySize(partySize);
        reservation.setStatus("BOOKED");

        reservationMapper.insert(reservation);
        return BookingResult.ok(reservation.getReservationId());
    }
}
