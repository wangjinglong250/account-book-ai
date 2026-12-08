-- 用户表：id 由应用侧雪花算法生成
CREATE TABLE ams_user
(
    id         BIGINT       NOT NULL,
    user_name  VARCHAR(32)  NOT NULL,
    password   VARCHAR(100) NOT NULL,
    mobile     VARCHAR(11)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_ams_user PRIMARY KEY (id),
    CONSTRAINT uk_ams_user_user_name UNIQUE (user_name),
    CONSTRAINT uk_ams_user_mobile UNIQUE (mobile)
);

COMMENT ON TABLE ams_user IS '用户表';
COMMENT ON COLUMN ams_user.id IS '业务主键，应用侧雪花算法生成';
COMMENT ON COLUMN ams_user.user_name IS '用户名，全局唯一';
COMMENT ON COLUMN ams_user.password IS '密码，BCrypt 哈希';
COMMENT ON COLUMN ams_user.mobile IS '手机号，全局唯一，登录标识';
COMMENT ON COLUMN ams_user.created_at IS '创建时间';
COMMENT ON COLUMN ams_user.updated_at IS '更新时间';
