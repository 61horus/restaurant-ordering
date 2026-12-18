package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.BaseSpringTest;
import cn.luyirui.restaurant.pojo.Customer;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 数据层冒烟：db.properties、连接串、映射文件、下划线转驼峰是否都对。
 */
public class CustomerMapperTest extends BaseSpringTest {

    @Autowired
    private CustomerMapper customerMapper;

    @Test
    public void findAllReturnsRows() {
        List<Customer> customers = customerMapper.findAll();
        System.out.println("CUSTOMER rows = " + customers.size());
        assertTrue("CUSTOMER 表应有演示数据", customers.size() > 0);
    }

    @Test
    public void findByIdMapsColumns() {
        Customer expected = customerMapper.findAll().get(0);
        Customer actual = customerMapper.findById(expected.getCustomerId());

        assertNotNull(actual);
        assertEquals(expected.getCustomerId(), actual.getCustomerId());
        assertEquals(expected.getName(), actual.getName());
        assertEquals(expected.getPhone(), actual.getPhone());
        System.out.println("findById(" + expected.getCustomerId() + ") -> " + actual);
    }
}
