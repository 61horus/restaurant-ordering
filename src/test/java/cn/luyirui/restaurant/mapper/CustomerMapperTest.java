package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.Customer;
import cn.luyirui.restaurant.util.MyBatisUtils;
import org.apache.ibatis.session.SqlSession;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * D1 的数据层冒烟测试。跑 `mvn test` 能通过，说明：
 * db.properties 在 classpath 上、连接串可用、MyBatis 配置能加载、映射文件能解析、
 * customer_id -> customerId 的下划线转驼峰生效。
 */
public class CustomerMapperTest {

    @Test
    public void findAllReturnsRows() {
        try (SqlSession session = MyBatisUtils.openSession()) {
            List<Customer> customers = session.getMapper(CustomerMapper.class).findAll();
            System.out.println("CUSTOMER rows = " + customers.size());
            assertTrue("CUSTOMER 表应有演示数据", customers.size() > 0);
        }
    }

    @Test
    public void findByIdMapsColumns() {
        try (SqlSession session = MyBatisUtils.openSession()) {
            CustomerMapper mapper = session.getMapper(CustomerMapper.class);
            List<Customer> all = mapper.findAll();
            Customer expected = all.get(0);

            Customer actual = mapper.findById(expected.getCustomerId());
            assertNotNull(actual);
            assertEquals(expected.getCustomerId(), actual.getCustomerId());
            assertEquals(expected.getName(), actual.getName());
            assertEquals(expected.getPhone(), actual.getPhone());
            System.out.println("findById(" + expected.getCustomerId() + ") -> " + actual);
        }
    }
}
