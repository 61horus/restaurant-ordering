package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.DiningTable;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface DiningTableMapper {

    List<DiningTable> findAll();

    DiningTable findById(Integer tableId);

    /**
     * 查询在 [start, end) 时段内、能坐下 partySize 人、且没有有效预约冲突的桌位。
     *
     * <p>"没有冲突"用的是 NOT EXISTS 而不是 NOT IN：只要存在一条有效预约与目标时段相交，
     * 这张桌就被排除。相交判定是 {@code 已有.start < 目标.end AND 目标.start < 已有.end}，
     * 首尾相接（已有.end == 目标.start）不算相交。
     */
    List<DiningTable> findAvailable(@Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end,
                                    @Param("partySize") Integer partySize);

    /**
     * 在当前事务里锁住桌位这一行（SELECT ... FOR UPDATE），用来给同一张桌的预约串行化。
     *
     * <p>为什么锁桌位行、不锁预约行：FOR UPDATE 只能锁"已经存在的行"。
     * 新时段往往一条预约都没有，锁不到任何东西，两个并发请求会同时通过冲突检查。
     * 桌位行总存在，天然是一个稳定的互斥点。
     */
    DiningTable lockById(Integer tableId);
}
