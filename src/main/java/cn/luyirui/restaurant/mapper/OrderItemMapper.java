package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.OrderItem;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

public interface OrderItemMapper {

    /** 同订单里是否已经点过这道菜（用于合并数量）。 */
    OrderItem findByOrderAndItem(@Param("orderId") Integer orderId,
                                 @Param("menuItemId") Integer menuItemId);

    int insert(OrderItem item);

    /** 同菜累加数量：单价是快照，绝不能跟着变。 */
    int increaseQuantity(@Param("itemId") Integer itemId,
                         @Param("delta") Integer delta);

    /** 订单金额 = Σ(数量 × 快照单价)。 */
    BigDecimal sumAmount(Integer orderId);
}
