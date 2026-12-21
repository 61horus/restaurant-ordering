package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.Order;
import cn.luyirui.restaurant.pojo.OrderDetail;

public interface OrderMapper {

    Order findById(Integer orderId);

    /** 该桌当前进行中的订单；没有返回 null。 */
    Order findOpenByTable(Integer tableId);

    /**
     * 在当前事务里锁住订单行。加菜和结账都要先拿这把锁，
     * 否则"检查状态"和"改状态"之间会被别人插进来。
     */
    Order lockById(Integer orderId);

    int insert(Order order);

    /**
     * 置为已结账。带 {@code status='OPEN'} 条件，重复结账时影响 0 行——
     * 这就是幂等的兜底：靠一条 UPDATE 的受影响行数判断，不靠先查后改。
     */
    int markPaid(Integer orderId);

    /** 一次查询拿到订单 + 明细（MyBatis &lt;collection&gt; 嵌套结果）。 */
    OrderDetail findDetailById(Integer orderId);
}
