package account.ai.model.dto;

import account.ai.model.Menu;

import java.util.List;

/** 前端导航菜单，支持两级结构；id 以字符串返回避免前端精度丢失 */
public record MenuResponse(String id,
                           String parentId,
                           String code,
                           String name,
                           String path,
                           String icon,
                           int sortOrder,
                           List<MenuResponse> children) {

    /** 叶子菜单，children 为空列表 */
    public static MenuResponse leaf(Menu menu) {
        return new MenuResponse(
                String.valueOf(menu.getId()),
                String.valueOf(menu.getParentId() == null ? 0L : menu.getParentId()),
                menu.getMenuCode(),
                menu.getMenuName(),
                menu.getMenuPath(),
                menu.getMenuIcon(),
                menu.getSortOrder() == null ? 0 : menu.getSortOrder(),
                List.of());
    }
}
