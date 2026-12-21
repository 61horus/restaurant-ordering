package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.CustomerMapper;
import cn.luyirui.restaurant.pojo.Customer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 环境自检：/health
 *
 * <p>返回纯文本，供命令行或浏览器直接看。@RestController = @Controller + 每个方法 @ResponseBody。
 */
@RestController
public class HealthController {

    private final CustomerMapper customerMapper;

    public HealthController(CustomerMapper customerMapper) {
        this.customerMapper = customerMapper;
    }

    @GetMapping(value = "/health", produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public String health() {
        StringBuilder sb = new StringBuilder();
        sb.append("restaurant-ordering health check\n");
        sb.append("java.version = ").append(System.getProperty("java.version")).append('\n');
        try {
            List<Customer> customers = customerMapper.findAll();
            sb.append("db           = OK, CUSTOMER rows = ").append(customers.size()).append('\n');
            if (!customers.isEmpty()) {
                Customer first = customers.get(0);
                sb.append("first row    = ").append(first.getCustomerId()).append(" / ")
                        .append(first.getName()).append(" / ").append(first.getPhone()).append('\n');
            }
        } catch (RuntimeException e) {
            sb.append("db           = FAIL: ").append(e.getMessage()).append('\n');
        }
        return sb.toString();
    }
}
