package cn.luyirui.restaurant.web;

import cn.luyirui.restaurant.mapper.MenuItemMapper;
import cn.luyirui.restaurant.service.OrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 菜品维护：只做"上架 / 停售"这一个动作，增删改留给以后。
 */
@Controller
public class MenuController {

    private final MenuItemMapper menuItemMapper;
    private final OrderService orderService;

    public MenuController(MenuItemMapper menuItemMapper, OrderService orderService) {
        this.menuItemMapper = menuItemMapper;
        this.orderService = orderService;
    }

    @GetMapping("/menu")
    public String list(Model model) {
        model.addAttribute("menuItems", menuItemMapper.findAll());
        return "menu";
    }

    @PostMapping("/menu/availability")
    public String toggle(@RequestParam int menuItemId,
                         @RequestParam boolean available,
                         RedirectAttributes redirect) {
        orderService.setAvailability(menuItemId, available);
        redirect.addFlashAttribute("message", available ? "已恢复上架。" : "已停售，新订单不能再点这道菜。");
        redirect.addFlashAttribute("messageOk", true);
        return "redirect:/menu";
    }
}
