package cn.luyirui.restaurant.pojo;

/**
 * 顾客。对应表 CUSTOMER(customer_id, name, phone)。
 */
public class Customer {

    private Integer customerId;
    private String name;
    private String phone;

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    @Override
    public String toString() {
        return "Customer{customerId=" + customerId + ", name='" + name + "', phone='" + phone + "'}";
    }
}
