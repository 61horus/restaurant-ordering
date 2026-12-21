package cn.luyirui.restaurant.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletRequest;

/**
 * 首页。原来直接放 webapp 根目录的 index.jsp 现在放在 WEB-INF/views 下，
 * 由这里转发过去——因为 DispatcherServlet 映射了 "/"，根路径要先经过 Controller。
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Model model, HttpServletRequest request) {
        model.addAttribute("serverInfo", request.getServletContext().getServerInfo());
        model.addAttribute("javaVersion", System.getProperty("java.version"));
        return "home";
    }
}
