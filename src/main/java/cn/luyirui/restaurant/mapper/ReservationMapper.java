package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.Reservation;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationMapper {

    /**
     * 查询与 [from, to) 有交集的有效预约（BOOKED / ARRIVED），带桌号与顾客姓名。
     * 页面上用来展示"这一时段已被谁订走"。
     */
    List<Reservation> findActiveBetween(@Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    /**
     * 查桌位 tableId 在 [start, end) 内的冲突预约。
     *
     * <p>必须和 {@code DiningTableMapper.lockById} 在同一个事务里调用，否则加锁没有意义。
     */
    List<Reservation> findConflicts(@Param("tableId") Integer tableId,
                                    @Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);

    /** 新增预约，自增主键写回 reservationId。 */
    int insert(Reservation reservation);

    int deleteById(Integer reservationId);
}
