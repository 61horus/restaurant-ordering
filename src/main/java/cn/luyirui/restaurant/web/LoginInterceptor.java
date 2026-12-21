package cn.luyirui.restaurant.web;

import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 登录拦截器：没登录就跳登录页，并把原地址带过去，登录后回到原处。
 *
 * <p>拦截器是 Spring MVC 的东西，Servlet 想做到同样效果得写 Filter。
 * 两者区别记住一句：Filter 在 DispatcherServlet 之前，拦截器在它之后、进 Controller 之前。
 */
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("staffId") != null) {
            return true;
        }

        String target = request.getRequestURI();
        String query = request.getQueryString();
        if (query != null && !query.isEmpty()) {
            target = target + "?" + query;
        }
        response.sendRedirect(request.getContextPath() + "/login?from=" + target);
        return false;
    }
}
