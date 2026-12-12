-- 账单分类表：系统预置 + 用户自定义，最多三级
CREATE TABLE ams_bill_category
(
    id         BIGINT      NOT NULL,
    user_id    BIGINT      NOT NULL DEFAULT 0,
    parent_id  BIGINT      NOT NULL DEFAULT 0,
    level      SMALLINT    NOT NULL DEFAULT 1,
    type       VARCHAR(10) NOT NULL,
    name       VARCHAR(50) NOT NULL,
    icon       VARCHAR(50),
    sort_order INTEGER     NOT NULL DEFAULT 0,
    is_enabled BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_ams_bill_category PRIMARY KEY (id),
    CONSTRAINT ck_ams_bill_category_type CHECK (type IN ('EXPENSE', 'INCOME')),
    CONSTRAINT ck_ams_bill_category_level CHECK (level BETWEEN 1 AND 3),
    CONSTRAINT uk_ams_bill_category_name UNIQUE (user_id, parent_id, type, name)
);

COMMENT ON TABLE ams_bill_category IS '账单分类表，最多三级';
COMMENT ON COLUMN ams_bill_category.id IS '主键，雪花 ID，由应用生成';
COMMENT ON COLUMN ams_bill_category.user_id IS '所属用户 ID，0 表示系统预置分类';
COMMENT ON COLUMN ams_bill_category.parent_id IS '父分类 ID，0 表示一级分类';
COMMENT ON COLUMN ams_bill_category.level IS '层级：1-一级，2-二级，3-三级';
COMMENT ON COLUMN ams_bill_category.type IS '收支方向：EXPENSE-支出，INCOME-收入';
COMMENT ON COLUMN ams_bill_category.name IS '分类名称，同一用户同一父级下唯一';
COMMENT ON COLUMN ams_bill_category.icon IS '图标标识，供前端展示';
COMMENT ON COLUMN ams_bill_category.sort_order IS '同级排序，越小越靠前';
COMMENT ON COLUMN ams_bill_category.is_enabled IS '是否启用，停用后不可再记账但保留历史';
COMMENT ON COLUMN ams_bill_category.created_at IS '创建时间';
COMMENT ON COLUMN ams_bill_category.updated_at IS '更新时间';

CREATE INDEX idx_ams_bill_category_user_parent ON ams_bill_category (user_id, type, parent_id);
