package cn.luyirui.restaurant;

import org.junit.runner.RunWith;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

/**
 * 测试基类：让测试跑在 Spring 容器里。
 *
 * <p>不是可有可无的讲究——Service 的 @Transactional 只在 Spring 代理里生效，
 * 直接 new 一个 Service 去测，事务根本不存在，并发用例会假通过。
 */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(locations = "classpath:applicationContext.xml")
public abstract class BaseSpringTest {
}
