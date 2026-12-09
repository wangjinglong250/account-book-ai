package account.ai.model.dto;

import account.ai.model.Menu;

/** 前端导航菜单，id 以字符串返回避免前端精度丢失 */
public record MenuResponse(String id, String code, String name, String path, String icon, int sortOrder) {

    public static MenuResponse from(Menu menu) {
        return new MenuResponse(
                String.valueOf(menu.getId()),
                menu.getMenuCode(),
                menu.getMenuName(),
                menu.getMenuPath(),
                menu.getMenuIcon(),
                menu.getSortOrder() == null ? 0 : menu.getSortOrder());
    }
}
