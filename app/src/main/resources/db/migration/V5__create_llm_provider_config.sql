-- LLM 供应商配置表：id 为业务标识（如 dashscope、lmstudio），由调用方指定，不使用雪花 ID
CREATE TABLE llm_provider_config
(
    id                   VARCHAR(64)      NOT NULL,
    base_url             VARCHAR(512)     NOT NULL,
    api_key_ciphertext   VARCHAR(4096)    NOT NULL,
    api_key_nonce        VARCHAR(64)      NOT NULL,
    model                VARCHAR(128)     NOT NULL,
    embedding_model      VARCHAR(128),
    embedding_dimensions INTEGER,
    supports_embedding   BOOLEAN          NOT NULL DEFAULT FALSE,
    temperature          DOUBLE PRECISION,
    enabled              BOOLEAN          NOT NULL DEFAULT TRUE,
    builtin              BOOLEAN          NOT NULL DEFAULT FALSE,
    created_at           TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT pk_llm_provider_config PRIMARY KEY (id)
);

COMMENT ON TABLE llm_provider_config IS 'LLM 供应商配置表';
COMMENT ON COLUMN llm_provider_config.id IS '业务主键，如 dashscope、lmstudio，由调用方指定';
COMMENT ON COLUMN llm_provider_config.base_url IS 'OpenAI 兼容接口地址';
COMMENT ON COLUMN llm_provider_config.api_key_ciphertext IS '加密后的 API Key 密文';
COMMENT ON COLUMN llm_provider_config.api_key_nonce IS 'API Key 加密使用的随机向量';
COMMENT ON COLUMN llm_provider_config.model IS '对话模型名称';
COMMENT ON COLUMN llm_provider_config.embedding_model IS '向量模型名称，为空表示不支持向量化';
COMMENT ON COLUMN llm_provider_config.embedding_dimensions IS '向量维度，为空时使用全局默认值';
COMMENT ON COLUMN llm_provider_config.supports_embedding IS '是否支持向量化';
COMMENT ON COLUMN llm_provider_config.temperature IS '采样温度，为空时使用默认值';
COMMENT ON COLUMN llm_provider_config.enabled IS '是否启用';
COMMENT ON COLUMN llm_provider_config.builtin IS '是否内置供应商，内置项不允许删除';
COMMENT ON COLUMN llm_provider_config.created_at IS '创建时间';
COMMENT ON COLUMN llm_provider_config.updated_at IS '更新时间';
