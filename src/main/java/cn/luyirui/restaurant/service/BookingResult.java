package cn.luyirui.restaurant.service;

/**
 * 预约结果。成功时带预约号，失败时带一句能直接显示给前台的说明。
 *
 * <p>用它而不是抛异常：冲突、超员、时间粒度不对都是**业务上的正常分支**，
 * 抛异常会让调用方分不清"业务拒绝"和"程序出错"。
 */
public class BookingResult {

    private final boolean success;
    private final String message;
    private final Integer reservationId;

    private BookingResult(boolean success, String message, Integer reservationId) {
        this.success = success;
        this.message = message;
        this.reservationId = reservationId;
    }

    public static BookingResult ok(Integer reservationId) {
        return new BookingResult(true, "预约成功，预约号 " + reservationId, reservationId);
    }

    public static BookingResult fail(String message) {
        return new BookingResult(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Integer getReservationId() {
        return reservationId;
    }
}
