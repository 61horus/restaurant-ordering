package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.DiningTableMapper;
import cn.luyirui.restaurant.mapper.MenuItemMapper;
import cn.luyirui.restaurant.mapper.OrderMapper;
import cn.luyirui.restaurant.pojo.DiningTable;
import cn.luyirui.restaurant.pojo.Order;
import cn.luyirui.restaurant.pojo.OrderDetail;
import cn.luyirui.restaurant.service.CheckoutResult;
import cn.luyirui.restaurant.service.OrderResult;
import cn.luyirui.restaurant.service.OrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 开单、点菜、结账。
 *
 * <p>URL 设计：
 * GET  /order?orderId=3     看这一单
 * GET  /order?tableId=5     看这张桌的进行中订单（没有就提示开单）
 * POST /order/open          开单
 * POST /order/add           加菜
 * POST /order/checkout      结账
 *
 * <p>所有写操作都走 POST + 重定向，避免刷新重复提交。
 */
@Controller
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final MenuItemMapper menuItemMapper;
    private final DiningTableMapper tableMapper;

    public OrderController(OrderService orderService,
                           OrderMapper orderMapper,
                           MenuItemMapper menuItemMapper,
                           DiningTableMapper tableMapper) {
        this.orderService = orderService;
        this.orderMapper = orderMapper;
        this.menuItemMapper = menuItemMapper;
        this.tableMapper = tableMapper;
    }

    @GetMapping("/order")
    public String view(@RequestParam(required = false) Integer orderId,
                       @RequestParam(required = false) Integer tableId,
                       Model model) {

        if (orderId != null) {
            OrderDetail detail = orderService.detail(orderId);
            if (detail == null) {
                model.addAttribute("error", "订单不存在：" + orderId);
                return "order";
            }
            model.addAttribute("detail", detail);
        } else if (tableId != null) {
            Order open = orderMapper.findOpenByTable(tableId);
            if (open != null) {
                return "redirect:/order?orderId=" + open.getOrderId();
            }
            DiningTable table = tableMapper.findById(tableId);
            model.addAttribute("table", table);
            model.addAttribute("error", "这张桌还没有进行中的订单，点下面的按钮开单。");
        }

        model.addAttribute("tables", tableMapper.findAll());
        model.addAttribute("menuItems", menuItemMapper.findAll());
        return "order";
    }

    @PostMapping("/order/open")
    public String open(@RequestParam int tableId, RedirectAttributes redirect) {
        OrderResult result = orderService.open(tableId);
        if (result.isSuccess() && result.getOrderId() != null) {
            redirect.addFlashAttribute("message", result.getMessage());
            redirect.addFlashAttribute("messageOk", true);
            return "redirect:/order?orderId=" + result.getOrderId();
        }
        redirect.addFlashAttribute("message", result.getMessage());
        redirect.addFlashAttribute("messageOk", false);
        return "redirect:/order?tableId=" + tableId;
    }

    @PostMapping("/order/add")
    public String add(@RequestParam int orderId,
                      @RequestParam int menuItemId,
                      @RequestParam(defaultValue = "1") int quantity,
                      RedirectAttributes redirect) {
        OrderResult result = orderService.addItem(orderId, menuItemId, quantity);
        redirect.addFlashAttribute("message", result.getMessage());
        redirect.addFlashAttribute("messageOk", result.isSuccess());
        return "redirect:/order?orderId=" + orderId;
    }

    @PostMapping("/order/checkout")
    public String checkout(@RequestParam int orderId, RedirectAttributes redirect) {
        CheckoutResult result = orderService.checkout(orderId);
        redirect.addFlashAttribute("message", result.getMessage());
        redirect.addFlashAttribute("messageOk", result.isSuccess());
        return "redirect:/order?orderId=" + orderId;
    }
}
