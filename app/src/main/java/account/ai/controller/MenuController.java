package account.ai.controller;

import account.ai.model.dto.MenuResponse;
import account.ai.service.MenuService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 菜单接口 */
@RestController
@RequestMapping("/api/menus")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /** 当前可见菜单，需登录后访问 */
    @GetMapping
    public List<MenuResponse> list() {
        return menuService.listVisibleMenus();
    }
}
