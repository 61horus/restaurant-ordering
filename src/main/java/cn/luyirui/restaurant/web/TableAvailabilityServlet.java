package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.DiningTableMapper;
import cn.luyirui.restaurant.mapper.ReservationMapper;
import cn.luyirui.restaurant.util.MyBatisUtils;
import org.apache.ibatis.session.SqlSession;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * 查空桌页面：/tables
 *
 * <p>参数：date=yyyy-MM-dd、start=HH:mm、end=HH:mm、partySize=整数。
 * 缺省值：今天、18:00—20:00、2 人。
 *
 * <p>这个页面是 F1 的前半段：先看清哪些桌空着，下一步才是下单预约。
 */
@WebServlet("/tables")
public class TableAvailabilityServlet extends HttpServlet {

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

        LocalDate day;
        try {
            day = LocalDate.parse(dateText);
        } catch (DateTimeParseException e) {
            req.setAttribute("error", "日期格式不对，应为 yyyy-MM-dd。");
            loadStaticLists(req);
            req.getRequestDispatcher("/WEB-INF/views/tables.jsp").forward(req, resp);
            return;
        }

        String error = validate(startText, endText, partyText);
        if (error != null) {
            req.setAttribute("error", error);
        } else {
            LocalDateTime start = LocalDateTime.of(day, LocalTime.parse(startText));
            LocalDateTime end = LocalDateTime.of(day, LocalTime.parse(endText));
            int partySize = Integer.parseInt(partyText);
            req.setAttribute("queryText",
                    dateText + " " + startText + "—" + endText + "，" + partySize + " 人");
        }

        try (SqlSession session = MyBatisUtils.openSession()) {
            DiningTableMapper tableMapper = session.getMapper(DiningTableMapper.class);

            req.setAttribute("tables", tableMapper.findAll());
            req.setAttribute("reservations", session.getMapper(ReservationMapper.class)
                    .findActiveBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay()));

            if (error == null) {
                LocalDateTime start = LocalDateTime.of(day, LocalTime.parse(startText));
                LocalDateTime end = LocalDateTime.of(day, LocalTime.parse(endText));
                int partySize = Integer.parseInt(partyText);
                req.setAttribute("available", tableMapper.findAvailable(start, end, partySize));
            }
        } catch (RuntimeException e) {
            req.setAttribute("error", "查询失败：" + e.getMessage());
        }

        req.getRequestDispatcher("/WEB-INF/views/tables.jsp").forward(req, resp);
    }

    private void loadStaticLists(HttpServletRequest req) {
        try (SqlSession session = MyBatisUtils.openSession()) {
            DiningTableMapper mapper = session.getMapper(DiningTableMapper.class);
            req.setAttribute("tables", mapper.findAll());
        }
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
