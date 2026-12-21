package cn.luyirui.restaurant.service;

import java.math.BigDecimal;

/**
 * 结账结果。金额只在成功时有值，失败时为 null——
 * 让调用方不可能把"没算出来的金额"当成 0 显示出去。
 */
public class CheckoutResult {

    private final boolean success;
    private final String message;
    private final BigDecimal amount;

    private CheckoutResult(boolean success, String message, BigDecimal amount) {
        this.success = success;
        this.message = message;
        this.amount = amount;
    }

    public static CheckoutResult ok(BigDecimal amount) {
        return new CheckoutResult(true, "结账成功，应收 " + amount + " 元", amount);
    }

    public static CheckoutResult fail(String message) {
        return new CheckoutResult(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
