package account.ai.service;

import account.ai.dao.MenuMapper;
import account.ai.model.Menu;
import account.ai.model.dto.MenuResponse;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.util.List;

/** 菜单查询 */
@Service
public class MenuService {

    private final MenuMapper menuMapper;

    public MenuService(MenuMapper menuMapper) {
        this.menuMapper = menuMapper;
    }

    /** 查询所有可见菜单，按排序值升序返回 */
    public List<MenuResponse> listVisibleMenus() {
        return menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                        .eq(Menu::getVisible, true)
                        .orderByAsc(Menu::getSortOrder)
                        .orderByAsc(Menu::getId))
                .stream()
                .map(MenuResponse::from)
                .toList();
    }
}
