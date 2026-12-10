-- 菜单升级为两级结构：新增 parent_id，0 表示一级菜单
ALTER TABLE ams_menu
    ADD COLUMN parent_id BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN ams_menu.parent_id IS '父菜单 ID，0 表示一级菜单';

CREATE INDEX idx_ams_menu_parent_id ON ams_menu (parent_id);

-- 一级菜单：业务组件、我的
INSERT INTO ams_menu (id, parent_id, menu_code, menu_name, menu_path, menu_icon, sort_order, visible, description)
VALUES (1101, 0, 'business', '业务组件', '', 'apps-o', 1, TRUE, '业务功能入口'),
       (1102, 0, 'mine', '我的', '', 'user-o', 2, TRUE, '个人相关入口');

-- 调整原菜单为二级菜单
UPDATE ams_menu
SET parent_id  = 1101,
    menu_name  = 'AI助手',
    menu_icon  = 'chat-o',
    sort_order = 1
WHERE id = 1001;

UPDATE ams_menu
SET parent_id   = 1102,
    menu_code   = 'profile_basic',
    menu_name   = '基本信息',
    menu_path   = '/profile',
    menu_icon   = 'idcard',
    sort_order  = 1,
    description = '查看账号基本信息'
WHERE id = 1002;

-- 系统设置保持一级菜单
UPDATE ams_menu
SET parent_id  = 0,
    sort_order = 3
WHERE id = 1003;
