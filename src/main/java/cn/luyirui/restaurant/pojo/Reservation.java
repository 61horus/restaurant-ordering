package cn.luyirui.restaurant.pojo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 预约。对应表 RESERVATION(reservation_id, customer_id, table_id, start_time, end_time, party_size, status)。
 *
 * <p>status 取值：BOOKED 已订 / ARRIVED 已到店 / CANCELLED 已取消 / NO_SHOW 未到。
 * 只有 BOOKED 和 ARRIVED 占用桌位，CANCELLED 与 NO_SHOW 不占。
 *
 * <p>tableNo、customerName 来自联表查询，仅用于页面展示，不是本表的列。
 */
public class Reservation {

    private Integer reservationId;
    private Integer customerId;
    private Integer tableId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer partySize;
    private String status;

    /** 联表展示用，非本表字段 */
    private String tableNo;
    /** 联表展示用，非本表字段 */
    private String customerName;

    private static final DateTimeFormatter TEXT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    public Integer getReservationId() {
        return reservationId;
    }

    public void setReservationId(Integer reservationId) {
        this.reservationId = reservationId;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public Integer getTableId() {
        return tableId;
    }

    public void setTableId(Integer tableId) {
        this.tableId = tableId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Integer getPartySize() {
        return partySize;
    }

    public void setPartySize(Integer partySize) {
        this.partySize = partySize;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTableNo() {
        return tableNo;
    }

    public void setTableNo(String tableNo) {
        this.tableNo = tableNo;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    /** JSP 展示用：把 LocalDateTime 格式化成 MM-dd HH:mm。 */
    public String getStartText() {
        return startTime == null ? "" : startTime.format(TEXT);
    }

    /** JSP 展示用。 */
    public String getEndText() {
        return endTime == null ? "" : endTime.format(TEXT);
    }

    @Override
    public String toString() {        return "Reservation{reservationId=" + reservationId + ", tableNo='" + tableNo + "', startTime="
                + startTime + ", endTime=" + endTime + ", partySize=" + partySize + ", status='" + status + "'}";
    }
}
