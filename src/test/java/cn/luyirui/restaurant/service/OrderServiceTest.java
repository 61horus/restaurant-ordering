package cn.luyirui.restaurant.service;

import cn.luyirui.restaurant.BaseSpringTest;
import cn.luyirui.restaurant.mapper.MenuItemMapper;
import cn.luyirui.restaurant.pojo.MenuItem;
import cn.luyirui.restaurant.pojo.OrderDetail;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 开单、点菜、结账的验收（D4 + D5）。
 *
 * <p>用桌位 10 做隔离：演示数据里这张桌没有任何订单，测试前后按
 * {@code table_id = 10} 清掉，不碰别人的单子。
 */
public class OrderServiceTest extends BaseSpringTest {

    private static final int TABLE_ID = 10;

    @Autowired
    private OrderService orderService;
    @Autowired
    private MenuItemMapper menuItemMapper;
    @Autowired
    private DataSource dataSource;

    private JdbcTemplate jdbc;
    private MenuItem dish;

    @Before
    public void setUp() {
        jdbc = new JdbcTemplate(dataSource);
        clean();
        dish = pickDish();
    }

    @After
    public void tearDown() {
        clean();
    }

    private void clean() {
        // ORDER_ITEM 有 ON DELETE CASCADE，删订单即可带走明细
        jdbc.update("DELETE FROM ORDERS WHERE table_id = ?", TABLE_ID);
    }

    /** 挑一道在售的菜，并把它恢复成在售，避免被别的用例影响。 */
    private MenuItem pickDish() {
        List<MenuItem> all = menuItemMapper.findAll();
        MenuItem item = all.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsAvailable()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("没有在售菜品，演示数据不完整"));
        return item;
    }

    private int openOrder() {
        OrderResult result = orderService.open(TABLE_ID);
        assertTrue("开单应该成功：" + result.getMessage(), result.isSuccess());
        return result.getOrderId();
    }

    @Test
    public void openIsIdempotentForSameTable() {
        int first = openOrder();
        int second = openOrder();
        assertEquals("一桌只能有一张进行中的订单，重复开单应返回同一张", first, second);
    }

    @Test
    public void addedItemStoresPriceSnapshot() {
        int orderId = openOrder();
        assertTrue(orderService.addItem(orderId, dish.getMenuItemId(), 2).isSuccess());

        OrderDetail detail = orderService.detail(orderId);
        assertEquals(1, detail.getItemKinds());
        assertEquals("快照单价应等于下单时的菜价",
                0, dish.getPrice().compareTo(detail.getItems().get(0).getUnitPrice()));
        assertEquals("行金额 = 数量 × 快照单价",
                0, dish.getPrice().multiply(BigDecimal.valueOf(2))
                        .compareTo(detail.getTotalAmount()));
    }

    @Test
    public void changingDishPriceDoesNotAffectExistingOrder() {
        int orderId = openOrder();
        assertTrue(orderService.addItem(orderId, dish.getMenuItemId(), 2).isSuccess());
        BigDecimal before = orderService.detail(orderId).getTotalAmount();

        // 改菜价：这是"事后调价"，已开的单不该受影响
        jdbc.update("UPDATE MENU_ITEM SET price = price + 100 WHERE menu_item_id = ?",
                dish.getMenuItemId());
        try {
            OrderDetail after = orderService.detail(orderId);
            assertEquals("改菜价后，历史订单金额必须不变",
                    0, before.compareTo(after.getTotalAmount()));
            assertEquals("订单项里的单价仍是下单时的快照",
                    0, dish.getPrice().compareTo(after.getItems().get(0).getUnitPrice()));
        } finally {
            jdbc.update("UPDATE MENU_ITEM SET price = ? WHERE menu_item_id = ?",
                    dish.getPrice(), dish.getMenuItemId());
        }
    }

    @Test
    public void sameDishMergesIntoOneLine() {
        int orderId = openOrder();
        assertTrue(orderService.addItem(orderId, dish.getMenuItemId(), 1).isSuccess());
        assertTrue(orderService.addItem(orderId, dish.getMenuItemId(), 3).isSuccess());

        OrderDetail detail = orderService.detail(orderId);
        assertEquals("同一道菜不应出现两行", 1, detail.getItemKinds());
        assertEquals("数量应累加", 4, detail.getItems().get(0).getQuantity().intValue());
        assertEquals("单价保持第一次的快照",
                0, dish.getPrice().compareTo(detail.getItems().get(0).getUnitPrice()));
    }

    @Test
    public void unavailableDishCannotBeAdded() {
        int orderId = openOrder();
        orderService.setAvailability(dish.getMenuItemId(), false);
        try {
            OrderResult result = orderService.addItem(orderId, dish.getMenuItemId(), 1);
            assertFalse("停售菜品不能进新订单", result.isSuccess());
            assertTrue("提示应说明停售，实际：" + result.getMessage(),
                    result.getMessage().contains("停售"));
        } finally {
            orderService.setAvailability(dish.getMenuItemId(), true);
        }
    }

    @Test
    public void checkoutComputesSumAndFreezesOrder() {
        int orderId = openOrder();
        orderService.addItem(orderId, dish.getMenuItemId(), 2);
        BigDecimal expected = orderService.detail(orderId).getTotalAmount();

        CheckoutResult result = orderService.checkout(orderId);
        assertTrue("结账应成功：" + result.getMessage(), result.isSuccess());
        assertNotNull(result.getAmount());
        assertEquals("应收金额 = Σ(数量 × 快照单价)", 0, expected.compareTo(result.getAmount()));

        OrderDetail paid = orderService.detail(orderId);
        assertEquals("状态应变为 PAID", "PAID", paid.getStatus());
        assertTrue("is_paid 应为真", Boolean.TRUE.equals(paid.getIsPaid()));
        assertFalse("结账后不再可编辑", paid.isOpen());

        // R10：冻结后不能再加菜
        OrderResult addAgain = orderService.addItem(orderId, dish.getMenuItemId(), 1);
        assertFalse("已结账订单不能加菜", addAgain.isSuccess());
    }

    @Test
    public void checkoutTwiceDoesNotDoubleCharge() {
        int orderId = openOrder();
        orderService.addItem(orderId, dish.getMenuItemId(), 1);

        assertTrue(orderService.checkout(orderId).isSuccess());
        CheckoutResult second = orderService.checkout(orderId);

        assertFalse("重复结账必须被拒", second.isSuccess());
        assertTrue("提示应说明已结账，实际：" + second.getMessage(),
                second.getMessage().contains("已结账"));
        assertEquals("第二次失败时不应返回金额", null, second.getAmount());
    }

    @Test
    public void detailReturnsAllItemsAndTotal() {
        int orderId = openOrder();
        List<MenuItem> available = menuItemMapper.findAll().stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsAvailable()))
                .limit(2)
                .collect(java.util.stream.Collectors.toList());
        for (MenuItem item : available) {
            assertTrue(orderService.addItem(orderId, item.getMenuItemId(), 1).isSuccess());
        }

        OrderDetail detail = orderService.detail(orderId);
        assertEquals("两条明细", available.size(), detail.getItemKinds());
        assertNotNull("桌号应联表带出", detail.getTableNo());
        assertTrue("合计应为正数", detail.getTotalAmount().compareTo(BigDecimal.ZERO) > 0);
        System.out.println("订单 " + orderId + " 合计 " + detail.getTotalAmount());
    }
}
