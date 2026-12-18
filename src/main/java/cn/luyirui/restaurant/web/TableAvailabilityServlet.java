package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.CustomerMapper;
import cn.luyirui.restaurant.mapper.DiningTableMapper;
import cn.luyirui.restaurant.mapper.ReservationMapper;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * 查空桌与下单预约页面：/tables
 *
 * <p>GET 参数：date=yyyy-MM-dd、start=HH:mm、end=HH:mm、partySize=整数。
 * 缺省值：今天、18:00—20:00、2 人。
 *
 * <p>Bean 从 Spring 容器取，不再自己 new SqlSession。
 */
@WebServlet("/tables")
public class TableAvailabilityServlet extends HttpServlet {

    private DiningTableMapper tableMapper;
    private ReservationMapper reservationMapper;
    private CustomerMapper customerMapper;

    @Override
    public void init() {
        WebApplicationContext context =
                WebApplicationContextUtils.getRequiredWebApplicationContext(getServletContext());
        tableMapper = context.getBean(DiningTableMapper.class);
        reservationMapper = context.getBean(ReservationMapper.class);
        customerMapper = context.getBean(CustomerMapper.class);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("text/html;charset=UTF-8");

        String dateText = blankTo(req.getParameter("date"), LocalDate.now().toString());
        String startText = blankTo(req.getParameter("start"), "18:00");
        String endText = blankTo(req.getParameter("end"), "20:00");
        String partyText = blankTo(req.getParameter("partySize"), "2");

        // 回填表单用
        req.setAttribute("dateText", dateText);
        req.setAttribute("startText", startText);
        req.setAttribute("endText", endText);
        req.setAttribute("partyText", partyText);

        // 预约结果只显示一次：取出来就从 session 里删掉，刷新页面不会重复弹
        HttpSession session = req.getSession();
        Object flash = session.getAttribute("flashMessage");
        if (flash != null) {
            req.setAttribute("message", flash);
            req.setAttribute("messageOk", session.getAttribute("flashOk"));
            session.removeAttribute("flashMessage");
            session.removeAttribute("flashOk");
        }

        req.setAttribute("tables", tableMapper.findAll());
        req.setAttribute("customers", customerMapper.findAll());

        LocalDate day;
        try {
            day = LocalDate.parse(dateText);
        } catch (DateTimeParseException e) {
            req.setAttribute("error", "日期格式不对，应为 yyyy-MM-dd。");
            req.getRequestDispatcher("/WEB-INF/views/tables.jsp").forward(req, resp);
            return;
        }

        String error = validate(startText, endText, partyText);
        if (error == null) {
            req.setAttribute("queryText",
                    dateText + " " + startText + "—" + endText + "，" + partyText + " 人");
        } else {
            req.setAttribute("error", error);
        }

        try {
            req.setAttribute("reservations", reservationMapper
                    .findActiveBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay()));

            if (error == null) {
                LocalDateTime start = LocalDateTime.of(day, LocalTime.parse(startText));
                LocalDateTime end = LocalDateTime.of(day, LocalTime.parse(endText));
                req.setAttribute("available",
                        tableMapper.findAvailable(start, end, Integer.parseInt(partyText)));
            }
        } catch (RuntimeException e) {
            req.setAttribute("error", "查询失败：" + e.getMessage());
        }

        req.getRequestDispatcher("/WEB-INF/views/tables.jsp").forward(req, resp);
    }

    /** 返回错误提示；没有错误返回 null。 */
    private String validate(String startText, String endText, String partyText) {
        LocalTime start;
        LocalTime end;
        int partySize;
        try {
            start = LocalTime.parse(startText);
            end = LocalTime.parse(endText);
            partySize = Integer.parseInt(partyText);
        } catch (RuntimeException e) {
            return "时间或人数格式不对：时间用 HH:mm，人数用整数。";
        }
        if (!end.isAfter(start)) {
            return "结束时间必须晚于开始时间。";
        }
        if (partySize < 1) {
            return "用餐人数至少 1 人。";
        }
        return null;
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
