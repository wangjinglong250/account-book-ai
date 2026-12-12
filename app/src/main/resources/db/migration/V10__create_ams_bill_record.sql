-- 账单流水表：记录每个用户的每笔收支
CREATE TABLE ams_bill_record
(
    id              BIGINT        NOT NULL,
    user_id         BIGINT        NOT NULL,
    category_id     BIGINT        NOT NULL,
    type            VARCHAR(10)   NOT NULL,
    amount          NUMERIC(18,2) NOT NULL,
    bill_date       DATE          NOT NULL,
    remark          VARCHAR(255),
    source          VARCHAR(20)   NOT NULL DEFAULT 'MANUAL',
    chat_message_id BIGINT,
    is_deleted      BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT pk_ams_bill_record PRIMARY KEY (id),
    CONSTRAINT ck_ams_bill_record_type CHECK (type IN ('EXPENSE', 'INCOME')),
    CONSTRAINT ck_ams_bill_record_amount CHECK (amount > 0),
    CONSTRAINT ck_ams_bill_record_source CHECK (source IN ('MANUAL', 'AI', 'IMPORT'))
);

COMMENT ON TABLE ams_bill_record IS '账单流水表，记录每笔收支';
COMMENT ON COLUMN ams_bill_record.id IS '主键，雪花 ID，由应用生成';
COMMENT ON COLUMN ams_bill_record.user_id IS '所属用户 ID，对应 ams_user.id';
COMMENT ON COLUMN ams_bill_record.category_id IS '分类 ID，只允许叶子分类';
COMMENT ON COLUMN ams_bill_record.type IS '收支方向，冗余自分类，避免统计时关联';
COMMENT ON COLUMN ams_bill_record.amount IS '金额（元），正数，方向由 type 表示';
COMMENT ON COLUMN ams_bill_record.bill_date IS '业务发生日期，报表按此统计';
COMMENT ON COLUMN ams_bill_record.remark IS '备注，如"午餐 28 元"';
COMMENT ON COLUMN ams_bill_record.source IS '来源：MANUAL-手动，AI-助手记账，IMPORT-导入';
COMMENT ON COLUMN ams_bill_record.chat_message_id IS 'AI 记账时关联的聊天消息 ID，便于回溯';
COMMENT ON COLUMN ams_bill_record.is_deleted IS '软删标记，查询默认过滤';
COMMENT ON COLUMN ams_bill_record.created_at IS '创建时间，即录入时间';
COMMENT ON COLUMN ams_bill_record.updated_at IS '更新时间';

CREATE INDEX idx_ams_bill_record_user_date ON ams_bill_record (user_id, bill_date);
CREATE INDEX idx_ams_bill_record_user_category ON ams_bill_record (user_id, category_id);
