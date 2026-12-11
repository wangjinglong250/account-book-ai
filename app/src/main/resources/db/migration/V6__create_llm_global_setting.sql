-- LLM 全局设置表：单例表，固定只有 id = 1 一行
CREATE TABLE llm_global_setting
(
    id                            BIGINT      NOT NULL,
    default_chat_provider_id      VARCHAR(64) NOT NULL,
    default_embedding_provider_id VARCHAR(64) NOT NULL,
    created_at                    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_llm_global_setting PRIMARY KEY (id),
    CONSTRAINT ck_llm_global_setting_singleton CHECK (id = 1)
);

COMMENT ON TABLE llm_global_setting IS 'LLM 全局设置表，单例';
COMMENT ON COLUMN llm_global_setting.id IS '固定为 1，保证单例';
COMMENT ON COLUMN llm_global_setting.default_chat_provider_id IS '默认对话供应商 ID';
COMMENT ON COLUMN llm_global_setting.default_embedding_provider_id IS '默认向量供应商 ID';
COMMENT ON COLUMN llm_global_setting.created_at IS '创建时间';
COMMENT ON COLUMN llm_global_setting.updated_at IS '更新时间';
