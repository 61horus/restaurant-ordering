package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.service.BookingResult;
import cn.luyirui.restaurant.service.ReservationService;
import org.springframework.web.context.support.WebApplicationContextUtils;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 提交预约：/book
 *
 * <p>只接受 POST。提交完重定向回 /tables（Post/Redirect/Get），
 * 这样用户按 F5 刷新不会把同一单再提交一遍。
 *
 * <p>结果通过 session 里的 flash 属性带回页面，取一次就删。
 */
@WebServlet("/book")
public class BookingServlet extends HttpServlet {

    private ReservationService reservationService;

    @Override
    public void init() {
        reservationService = WebApplicationContextUtils
                .getRequiredWebApplicationContext(getServletContext())
                .getBean(ReservationService.class);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");

        String dateText = req.getParameter("date");
        String startText = req.getParameter("start");
        String tableText = req.getParameter("tableId");
        String customerText = req.getParameter("customerId");
        String partyText = req.getParameter("partySize");

        BookingResult result;
        try {
            LocalDate day = LocalDate.parse(dateText);
            LocalTime time = LocalTime.parse(startText);
            int tableId = Integer.parseInt(tableText);
            int customerId = Integer.parseInt(customerText);
            int partySize = Integer.parseInt(partyText);

            result = reservationService.book(tableId, customerId,
                    LocalDateTime.of(day, time), partySize);
        } catch (RuntimeException e) {
            result = BookingResult.fail("提交的数据不完整或格式不对：" + e.getMessage());
        }

        HttpSession session = req.getSession();
        session.setAttribute("flashMessage", result.getMessage());
        session.setAttribute("flashOk", result.isSuccess());

        resp.sendRedirect(req.getContextPath() + "/tables?date=" + dateText
                + "&start=" + startText + "&partySize=" + partyText);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/tables");
    }
}
