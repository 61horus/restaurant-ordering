package cn.luyirui.restaurant.service;

/**
 * 开单 / 加菜的结果。
 */
public class OrderResult {

    private final boolean success;
    private final String message;
    private final Integer orderId;

    private OrderResult(boolean success, String message, Integer orderId) {
        this.success = success;
        this.message = message;
        this.orderId = orderId;
    }

    public static OrderResult ok(Integer orderId, String message) {
        return new OrderResult(true, message, orderId);
    }

    public static OrderResult fail(String message) {
        return new OrderResult(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Integer getOrderId() {
        return orderId;
    }
}
