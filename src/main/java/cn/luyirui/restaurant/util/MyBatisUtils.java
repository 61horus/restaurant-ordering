package cn.luyirui.restaurant.util;

import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

import java.io.IOException;
import java.io.InputStream;

/**
 * MyBatis 工具类。
 *
 * <p>SqlSessionFactory 只在类加载时构建一次：它内部持有连接池和全部映射配置，
 * 每次调用都重新构建既慢又浪费连接。
 *
 * <p>SqlSession 每次现开现关：它代表一次数据库会话，不是线程安全的，
 * 不能做成 static 字段被多个请求共用。
 */
public final class MyBatisUtils {

    private static final SqlSessionFactory FACTORY;

    static {
        try (InputStream in = Resources.getResourceAsStream("mybatis-config.xml")) {
            FACTORY = new SqlSessionFactoryBuilder().build(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError("无法加载 mybatis-config.xml: " + e.getMessage());
        }
    }

    private MyBatisUtils() {
    }

    public static SqlSession openSession() {
        return FACTORY.openSession();
    }
}
