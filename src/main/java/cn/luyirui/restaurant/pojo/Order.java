package cn.luyirui.restaurant.pojo;

import java.time.LocalDateTime;

/**
 * 订单。对应表 ORDERS(order_id, table_id, order_time, is_paid, status)。
 *
 * <p>status 取值：OPEN 进行中 / PAID 已结账 / CANCELLED 已取消。
 * 只有 OPEN 的订单可以加菜，结账后冻结。
 */
public class Order {

    private Integer orderId;
    private Integer tableId;
    private LocalDateTime orderTime;
    private Boolean isPaid;
    private String status;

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

    public LocalDateTime getOrderTime() {
        return orderTime;
    }

    public void setOrderTime(LocalDateTime orderTime) {
        this.orderTime = orderTime;
    }

    public Boolean getIsPaid() {
        return isPaid;
    }

    public void setIsPaid(Boolean isPaid) {
        this.isPaid = isPaid;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Order{orderId=" + orderId + ", tableId=" + tableId + ", orderTime=" + orderTime
                + ", isPaid=" + isPaid + ", status='" + status + "'}";
    }
}
