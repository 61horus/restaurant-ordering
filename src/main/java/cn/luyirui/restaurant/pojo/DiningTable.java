package cn.luyirui.restaurant.pojo;

/**
 * 桌位。对应表 DINING_TABLE(table_id, table_no, seat_count)。
 */
public class DiningTable {

    private Integer tableId;
    private String tableNo;
    private Integer seatCount;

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

    public Integer getSeatCount() {
        return seatCount;
    }

    public void setSeatCount(Integer seatCount) {
        this.seatCount = seatCount;
    }

    @Override
    public String toString() {
        return "DiningTable{tableId=" + tableId + ", tableNo='" + tableNo + "', seatCount=" + seatCount + "}";
    }
}
