package cn.luyirui.restaurant.pojo;

import java.math.BigDecimal;

/**
 * 菜品。对应表 MENU_ITEM(menu_item_id, category_id, item_name, price, is_available)。
 *
 * <p>categoryName 来自联表查询，仅用于页面展示，不是本表的列。
 */
public class MenuItem {

    private Integer menuItemId;
    private Integer categoryId;
    private String itemName;
    private BigDecimal price;
    private Boolean isAvailable;

    /** 联表展示用，非本表字段 */
    private String categoryName;

    public Integer getMenuItemId() {
        return menuItemId;
    }

    public void setMenuItemId(Integer menuItemId) {
        this.menuItemId = menuItemId;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Boolean getIsAvailable() {
        return isAvailable;
    }

    public void setIsAvailable(Boolean isAvailable) {
        this.isAvailable = isAvailable;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    @Override
    public String toString() {
        return "MenuItem{menuItemId=" + menuItemId + ", itemName='" + itemName + "', price=" + price
                + ", isAvailable=" + isAvailable + ", categoryName='" + categoryName + "'}";
    }
}
