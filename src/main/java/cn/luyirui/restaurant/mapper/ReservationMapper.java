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
}
