package account.ai.service;

import account.ai.dao.MenuMapper;
import account.ai.model.Menu;
import account.ai.model.dto.MenuResponse;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 菜单查询 */
@Service
public class MenuService {

    private final MenuMapper menuMapper;

    public MenuService(MenuMapper menuMapper) {
        this.menuMapper = menuMapper;
    }

    /** 查询所有可见菜单并组装为两级树，按排序值升序返回 */
    public List<MenuResponse> listVisibleMenus() {
        List<Menu> all = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .eq(Menu::getVisible, true)
                .orderByAsc(Menu::getSortOrder)
                .orderByAsc(Menu::getId));

        Map<Long, List<Menu>> childrenByParent = all.stream()
                .filter(menu -> menu.getParentId() != null && menu.getParentId() != 0L)
                .collect(Collectors.groupingBy(Menu::getParentId, LinkedHashMap::new, Collectors.toList()));

        return all.stream()
                .filter(menu -> menu.getParentId() == null || menu.getParentId() == 0L)
                .map(menu -> toResponse(menu, childrenByParent.getOrDefault(menu.getId(), List.of())))
                .toList();
    }

    private MenuResponse toResponse(Menu menu, List<Menu> children) {
        return new MenuResponse(
                String.valueOf(menu.getId()),
                String.valueOf(menu.getParentId() == null ? 0L : menu.getParentId()),
                menu.getMenuCode(),
                menu.getMenuName(),
                menu.getMenuPath(),
                menu.getMenuIcon(),
                menu.getSortOrder() == null ? 0 : menu.getSortOrder(),
                children.stream().map(MenuResponse::leaf).toList());
    }
}
