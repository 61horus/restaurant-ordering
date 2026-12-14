package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.CustomerMapper;
import cn.luyirui.restaurant.pojo.Customer;
import cn.luyirui.restaurant.util.MyBatisUtils;
import org.apache.ibatis.session.SqlSession;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * 环境自检页：/health
 *
 * <p>D1 的验收点——浏览器能打开页面，说明 Tomcat 通了；这个页面能打出数据，
 * 说明 JDBC、db.properties、MyBatis 映射整条链路都通了。
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain;charset=UTF-8");
        try (PrintWriter out = resp.getWriter()) {
            out.println("restaurant-ordering health check");
            out.println("java.version = " + System.getProperty("java.version"));
            out.println("servlet      = " + getServletContext().getServerInfo());

            try (SqlSession session = MyBatisUtils.openSession()) {
                List<Customer> customers = session.getMapper(CustomerMapper.class).findAll();
                out.println("db           = OK, CUSTOMER rows = " + customers.size());
                if (!customers.isEmpty()) {
                    Customer first = customers.get(0);
                    out.println("first row    = " + first.getCustomerId() + " / " + first.getName()
                            + " / " + first.getPhone());
                }
            } catch (RuntimeException e) {
                out.println("db           = FAIL: " + e.getMessage());
            }
        }
    }
}
