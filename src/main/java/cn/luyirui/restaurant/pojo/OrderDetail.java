package cn.luyirui.restaurant.pojo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单详情：订单本体 + 明细列表，一次查询由 MyBatis 的 &lt;collection&gt; 嵌套结果装好。
 *
 * <p>金额不落库，用明细算出来：金额 = Σ(数量 × 快照单价)。落库反而会有一致性风险。
 */
public class OrderDetail {

    private static final DateTimeFormatter TEXT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private Integer orderId;
    private Integer tableId;
    private String tableNo;
    private LocalDateTime orderTime;
    private String status;
    private Boolean isPaid;
    private List<OrderItem> items = new ArrayList<>();

    /** 是否还能加菜。结账后一律 false。 */
    public boolean isOpen() {
        return "OPEN".equals(status);
    }

    public BigDecimal getTotalAmount() {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : items) {
            total = total.add(item.getLineTotal());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public String getOrderTimeText() {
        return orderTime == null ? "" : orderTime.format(TEXT);
    }

    /** 明细行数，页面上给个提示用。 */
    public int getItemKinds() {
        return items == null ? 0 : items.size();
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getTableId() {
        return tableId;
    }

    public void setTableId(Integer tableId) {
        this.tableId = tableId;
    }

    public String getTableNo() {
        return tableNo;
    }

    public void setTableNo(String tableNo) {
        this.tableNo = tableNo;
    }

    public LocalDateTime getOrderTime() {
        return orderTime;
    }

    public void setOrderTime(LocalDateTime orderTime) {
        this.orderTime = orderTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getIsPaid() {
        return isPaid;
    }

    public void setIsPaid(Boolean isPaid) {
        this.isPaid = isPaid;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }

    @Override
    public String toString() {
        return "OrderDetail{orderId=" + orderId + ", tableNo='" + tableNo + "', status='" + status
                + "', items=" + items.size() + ", total=" + getTotalAmount() + "}";
    }
}
