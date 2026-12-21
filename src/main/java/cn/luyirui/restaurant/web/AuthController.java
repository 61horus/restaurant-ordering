package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.pojo.Staff;
import cn.luyirui.restaurant.service.AuthService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 登录与退出。
 *
 * <p>会话里只放员工编号、姓名、角色这三样，不放密码哈希。
 */
@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String page(@RequestParam(defaultValue = "/tables") String from, Model model) {
        model.addAttribute("from", from);
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        @RequestParam(defaultValue = "/tables") String from,
                        HttpServletRequest request,
                        Model model) {
        Staff staff = authService.login(username, password);
        if (staff == null) {
            // 不区分"用户不存在"和"密码错"，避免泄露账号是否存在
            model.addAttribute("error", "用户名或密码不对。");
            model.addAttribute("from", from);
            model.addAttribute("username", username);
            return "login";
        }

        // 换一个新会话，防止会话固定攻击
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute("staffId", staff.getStaffId());
        session.setAttribute("staffName", staff.getDisplayName());
        session.setAttribute("staffRole", staff.getRoleName());

        return "redirect:" + (from.startsWith("/") ? from : "/tables");
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }
}
