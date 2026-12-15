package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.MenuItem;
import cn.luyirui.restaurant.util.MyBatisUtils;
import org.apache.ibatis.session.SqlSession;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 菜品联表查询。主要盯两件事：category_name 能带出来，
 * 以及 is_available 能正确映射到 isAvailable（下划线转驼峰在这两个名字上最容易出错）。
 */
public class MenuItemMapperTest {

    @Test
    public void findAllJoinsCategoryAndMapsAvailability() {
        try (SqlSession session = MyBatisUtils.openSession()) {
            List<MenuItem> items = session.getMapper(MenuItemMapper.class).findAll();
            System.out.println("MENU_ITEM rows = " + items.size());

            assertFalse("菜品表应有演示数据", items.isEmpty());
            for (MenuItem item : items) {
                assertNotNull("分类名应联表带出，菜品 " + item.getItemName(), item.getCategoryName());
                assertNotNull("is_available 应映射到 isAvailable", item.getIsAvailable());
                assertNotNull("价格不应为空", item.getPrice());
                assertTrue("价格应为正数", item.getPrice().compareTo(BigDecimal.ZERO) > 0);
            }
            MenuItem first = items.get(0);
            System.out.println("first item -> " + first);
        }
    }
}
