package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.CustomerMapper;
import cn.luyirui.restaurant.pojo.Customer;
import org.springframework.web.context.support.WebApplicationContextUtils;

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
 * <p>现在数据源由 Spring 管，Servlet 不再自己创建 SqlSession，
 * 而是从 Spring 容器里取 Mapper 代理（Bean 在 init 里取一次就够）。
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    private CustomerMapper customerMapper;

    @Override
    public void init() {
        customerMapper = WebApplicationContextUtils
                .getRequiredWebApplicationContext(getServletContext())
                .getBean(CustomerMapper.class);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain;charset=UTF-8");
        try (PrintWriter out = resp.getWriter()) {
            out.println("restaurant-ordering health check");
            out.println("java.version = " + System.getProperty("java.version"));
            out.println("servlet      = " + getServletContext().getServerInfo());

            try {
                List<Customer> customers = customerMapper.findAll();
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
