-- 菜单表：扁平结构，暂不与用户关联
CREATE TABLE ams_menu
(
    id          BIGINT       NOT NULL,
    menu_code   VARCHAR(64)  NOT NULL,
    menu_name   VARCHAR(32)  NOT NULL,
    menu_path   VARCHAR(128) NOT NULL,
    menu_icon   VARCHAR(64)  NOT NULL DEFAULT '',
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    visible     BOOLEAN      NOT NULL DEFAULT TRUE,
    description VARCHAR(255) NOT NULL DEFAULT '',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_ams_menu PRIMARY KEY (id),
    CONSTRAINT uk_ams_menu_menu_code UNIQUE (menu_code)
);

COMMENT ON TABLE ams_menu IS '菜单表';
COMMENT ON COLUMN ams_menu.id IS '业务主键，应用侧雪花算法生成';
COMMENT ON COLUMN ams_menu.menu_code IS '菜单编码，全局唯一';
COMMENT ON COLUMN ams_menu.menu_name IS '菜单名称';
COMMENT ON COLUMN ams_menu.menu_path IS '前端路由路径';
COMMENT ON COLUMN ams_menu.menu_icon IS '图标名称，前端图标库标识';
COMMENT ON COLUMN ams_menu.sort_order IS '排序值，升序排列';
COMMENT ON COLUMN ams_menu.visible IS '是否显示';
COMMENT ON COLUMN ams_menu.description IS '菜单说明';
COMMENT ON COLUMN ams_menu.created_at IS '创建时间';
COMMENT ON COLUMN ams_menu.updated_at IS '更新时间';

INSERT INTO ams_menu (id, menu_code, menu_name, menu_path, menu_icon, sort_order, visible, description)
VALUES (1001, 'ai_assistant', 'AI助手', '/', 'chat-o', 1, TRUE, '与 AI 对话记录收支'),
       (1002, 'profile', '我的', '/profile', 'user-o', 2, TRUE, '个人中心'),
       (1003, 'settings', '系统设置', '/settings', 'setting-o', 3, TRUE, '系统设置');
