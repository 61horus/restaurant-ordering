package cn.luyirui.restaurant.pojo;

import java.math.BigDecimal;

/**
 * 订单项。对应表 ORDER_ITEM(item_id, order_id, menu_item_id, quantity, unit_price)。
 *
 * <p>unit_price 是下单时刻的单价快照：写入后不再跟随 MENU_ITEM.price 变化，
 * 这是"事后改价不影响历史账单"的实现方式。
 *
 * <p>itemName 来自联表查询，仅用于展示，不是本表的列。
 */
public class OrderItem {

    private Integer itemId;
    private Integer orderId;
    private Integer menuItemId;
    private Integer quantity;
    private BigDecimal unitPrice;

    /** 联表展示用，非本表字段 */
    private String itemName;

    /** 行金额 = 数量 × 快照单价，保留两位小数。 */
    public BigDecimal getLineTotal() {
        if (unitPrice == null || quantity == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getMenuItemId() {
        return menuItemId;
    }

    public void setMenuItemId(Integer menuItemId) {
        this.menuItemId = menuItemId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    @Override
    public String toString() {
        return "OrderItem{itemId=" + itemId + ", menuItemId=" + menuItemId + ", itemName='" + itemName
                + "', quantity=" + quantity + ", unitPrice=" + unitPrice + "}";
    }
}
