package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.MenuItem;

import java.util.List;

public interface MenuItemMapper {

    /** 全部菜品，带分类名，按分类与菜名排序。 */
    List<MenuItem> findAll();

    /** 某个分类下的菜品。 */
    List<MenuItem> findByCategory(Integer categoryId);

    MenuItem findById(Integer menuItemId);
}
