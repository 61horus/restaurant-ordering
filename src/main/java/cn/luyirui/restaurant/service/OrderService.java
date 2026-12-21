package cn.luyirui.restaurant.service;

import cn.luyirui.restaurant.mapper.MenuItemMapper;
import cn.luyirui.restaurant.mapper.OrderItemMapper;
import cn.luyirui.restaurant.mapper.OrderMapper;
import cn.luyirui.restaurant.pojo.MenuItem;
import cn.luyirui.restaurant.pojo.Order;
import cn.luyirui.restaurant.pojo.OrderDetail;
import cn.luyirui.restaurant.pojo.OrderItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * 开单、点菜、结账。
 *
 * <p>这一层要守住三条规则：
 * R6 单价快照——写入 ORDER_ITEM.unit_price 后不再跟 MENU_ITEM.price 走；
 * R5/R10 冻结——只有 OPEN 订单能加菜，结账后一律拒绝；
 * R8 结账金额——Σ(数量 × 快照单价)，只改标记，不改任何金额列。
 */
@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final MenuItemMapper menuItemMapper;

    public OrderService(OrderMapper orderMapper,
                        OrderItemMapper orderItemMapper,
                        MenuItemMapper menuItemMapper) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.menuItemMapper = menuItemMapper;
    }

    /**
     * 开单。一桌同时只允许一张进行中的订单；已经有就返回它，不重复开。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderResult open(int tableId) {
        Order existing = orderMapper.findOpenByTable(tableId);
        if (existing != null) {
            return OrderResult.ok(existing.getOrderId(),
                    "该桌已有进行中的订单（" + existing.getOrderId() + "），直接接着用。");
        }

        Order order = new Order();
        order.setTableId(tableId);
        order.setOrderTime(LocalDateTime.now());
        order.setIsPaid(Boolean.FALSE);
        order.setStatus("OPEN");
        orderMapper.insert(order);

        return OrderResult.ok(order.getOrderId(), "开单成功，订单号 " + order.getOrderId());
    }

    /**
     * 加菜。同菜合并数量，单价取"此刻的菜价"写进快照。
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderResult addItem(int orderId, int menuItemId, int quantity) {
        if (quantity <= 0) {
            return OrderResult.fail("数量必须大于 0。");
        }

        // 先锁订单行：并发的两次加菜在这里排队，避免同时插入同一道菜的重复行
        Order order = orderMapper.lockById(orderId);
        if (order == null) {
            return OrderResult.fail("订单不存在：" + orderId);
        }
        // R5 / R10：只有进行中的订单能加菜
        if (!"OPEN".equals(order.getStatus())) {
            return OrderResult.fail("订单已结账或已取消，不能再加菜。");
        }

        MenuItem item = menuItemMapper.findById(menuItemId);
        if (item == null) {
            return OrderResult.fail("菜品不存在：" + menuItemId);
        }
        // R9：停售菜品不能进新订单
        if (!Boolean.TRUE.equals(item.getIsAvailable())) {
            return OrderResult.fail("「" + item.getItemName() + "」已停售，不能点。");
        }

        // R7：同菜合并，只加数量；单价保持第一次下当时的快照
        OrderItem existing = orderItemMapper.findByOrderAndItem(orderId, menuItemId);
        if (existing != null) {
            orderItemMapper.increaseQuantity(existing.getItemId(), quantity);
            return OrderResult.ok(orderId, "「" + item.getItemName() + "」数量 +" + quantity + "。");
        }

        // R6：把当前菜价写进快照。之后再改价，这一行不会变。
        OrderItem orderItem = new OrderItem();
        orderItem.setOrderId(orderId);
        orderItem.setMenuItemId(menuItemId);
        orderItem.setQuantity(quantity);
        orderItem.setUnitPrice(item.getPrice());
        orderItemMapper.insert(orderItem);

        return OrderResult.ok(orderId, "已下单「" + item.getItemName() + "」× " + quantity + "。");
    }

    /**
     * 结账。先锁订单行，再用带条件的 UPDATE 判断是否真的改动了——这就是幂等的实现。
     */
    @Transactional(rollbackFor = Exception.class)
    public CheckoutResult checkout(int orderId) {
        Order order = orderMapper.lockById(orderId);
        if (order == null) {
            return CheckoutResult.fail("订单不存在：" + orderId);
        }
        if ("PAID".equals(order.getStatus())) {
            return CheckoutResult.fail("该订单已结账，请勿重复操作。");
        }
        if (!"OPEN".equals(order.getStatus())) {
            return CheckoutResult.fail("订单状态为 " + order.getStatus() + "，不能结账。");
        }

        BigDecimal amount = orderItemMapper.sumAmount(orderId);
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);

        int updated = orderMapper.markPaid(orderId);
        if (updated == 0) {
            // 并发兜底：另一个请求已经把它改成 PAID，这个 UPDATE 影响 0 行
            return CheckoutResult.fail("该订单已结账，请勿重复操作。");
        }

        return CheckoutResult.ok(amount);
    }

    /** 订单详情（订单 + 明细），没有明细时把占位行滤掉。 */
    public OrderDetail detail(int orderId) {
        OrderDetail detail = orderMapper.findDetailById(orderId);
        if (detail != null && detail.getItems() != null) {
            // LEFT JOIN 在没有明细时会造出一行全 null 的"假明细"
            detail.getItems().removeIf(item -> item.getItemId() == null);
        }
        return detail;
    }

    /** 上架 / 停售。 */
    @Transactional(rollbackFor = Exception.class)
    public void setAvailability(int menuItemId, boolean available) {
        MenuItem item = menuItemMapper.findById(menuItemId);
        if (item == null) {
            throw new IllegalArgumentException("菜品不存在：" + menuItemId);
        }
        item.setIsAvailable(available);
        menuItemMapper.updateAvailability(item);
    }
}
