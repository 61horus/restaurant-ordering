package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.CustomerMapper;
import cn.luyirui.restaurant.mapper.DiningTableMapper;
import cn.luyirui.restaurant.mapper.ReservationMapper;
import cn.luyirui.restaurant.pojo.Customer;
import cn.luyirui.restaurant.pojo.DiningTable;
import cn.luyirui.restaurant.pojo.Reservation;
import cn.luyirui.restaurant.service.BookingResult;
import cn.luyirui.restaurant.service.ReservationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 查空桌与下单预约。
 *
 * <p>Controller 只做三件事：接参数、调 Service、选视图。
 * 业务规则（粒度、座位、冲突）全在 {@link ReservationService} 里，
 * 页面换个入口也不用重写。
 */
@Controller
public class TablesController {

    private final DiningTableMapper tableMapper;
    private final ReservationMapper reservationMapper;
    private final CustomerMapper customerMapper;
    private final ReservationService reservationService;

    public TablesController(DiningTableMapper tableMapper,
                            ReservationMapper reservationMapper,
                            CustomerMapper customerMapper,
                            ReservationService reservationService) {
        this.tableMapper = tableMapper;
        this.reservationMapper = reservationMapper;
        this.customerMapper = customerMapper;
        this.reservationService = reservationService;
    }

    @GetMapping("/tables")
    public String tables(@RequestParam(defaultValue = "") String date,
                         @RequestParam(defaultValue = "") String start,
                         @RequestParam(defaultValue = "") String end,
                         @RequestParam(defaultValue = "") String partySize,
                         Model model) {

        String dateText = blankTo(date, LocalDate.now().toString());
        String startText = blankTo(start, "18:00");
        String endText = blankTo(end, "20:00");
        String partyText = blankTo(partySize, "2");

        model.addAttribute("dateText", dateText);
        model.addAttribute("startText", startText);
        model.addAttribute("endText", endText);
        model.addAttribute("partyText", partyText);

        List<DiningTable> tables = tableMapper.findAll();
        model.addAttribute("tables", tables);
        model.addAttribute("customers", customerMapper.findAll());

        LocalDate day;
        try {
            day = LocalDate.parse(dateText);
        } catch (DateTimeParseException e) {
            model.addAttribute("error", "日期格式不对，应为 yyyy-MM-dd。");
            return "tables";
        }

        String error = validate(startText, endText, partyText);
        if (error != null) {
            model.addAttribute("error", error);
        } else {
            model.addAttribute("queryText",
                    dateText + " " + startText + "—" + endText + "，" + partyText + " 人");
        }

        List<Reservation> reservations = reservationMapper
                .findActiveBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay());
        model.addAttribute("reservations", reservations);

        if (error == null) {
            LocalDateTime from = LocalDateTime.of(day, LocalTime.parse(startText));
            LocalDateTime to = LocalDateTime.of(day, LocalTime.parse(endText));
            model.addAttribute("available", tableMapper.findAvailable(from, to, Integer.parseInt(partyText)));
        }
        return "tables";
    }

    @PostMapping("/book")
    public String book(@RequestParam String date,
                       @RequestParam String start,
                       @RequestParam int tableId,
                       @RequestParam int customerId,
                       @RequestParam int partySize,
                       RedirectAttributes redirect) {

        BookingResult result = reservationService.book(tableId, customerId,
                LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(start)), partySize);

        redirect.addFlashAttribute("message", result.getMessage());
        redirect.addFlashAttribute("messageOk", result.isSuccess());
        // PRG：提交完重定向，刷新页面不会重复提交
        return "redirect:/tables?date=" + date + "&start=" + start + "&partySize=" + partySize;
    }

    private String validate(String startText, String endText, String partyText) {
        LocalTime start;
        LocalTime end;
        int party;
        try {
            start = LocalTime.parse(startText);
            end = LocalTime.parse(endText);
            party = Integer.parseInt(partyText);
        } catch (RuntimeException e) {
            return "时间或人数格式不对：时间用 HH:mm，人数用整数。";
        }
        if (!end.isAfter(start)) {
            return "结束时间必须晚于开始时间。";
        }
        if (party < 1) {
            return "用餐人数至少 1 人。";
        }
        return null;
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
