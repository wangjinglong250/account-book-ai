-- RAG 聊天会话表
CREATE TABLE ams_chat_sessions
(
    id            BIGINT       NOT NULL,
    user_id       BIGINT       NOT NULL,
    title         VARCHAR(255) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    message_count INTEGER      NOT NULL DEFAULT 0,
    is_pinned     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_ams_chat_sessions PRIMARY KEY (id),
    CONSTRAINT ck_ams_chat_sessions_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT uk_ams_chat_sessions_user_id UNIQUE (user_id)
);

COMMENT ON TABLE ams_chat_sessions IS 'RAG 聊天会话表';
COMMENT ON COLUMN ams_chat_sessions.id IS '主键，雪花 ID，由应用生成';
COMMENT ON COLUMN ams_chat_sessions.user_id IS '所属用户 ID，对应 ams_user.id';
COMMENT ON COLUMN ams_chat_sessions.title IS '会话标题，可自动生成或用户自定义';
COMMENT ON COLUMN ams_chat_sessions.status IS '会话状态：ACTIVE-活跃，ARCHIVED-已归档';
COMMENT ON COLUMN ams_chat_sessions.message_count IS '消息数量，冗余字段便于列表展示';
COMMENT ON COLUMN ams_chat_sessions.is_pinned IS '是否置顶';
COMMENT ON COLUMN ams_chat_sessions.created_at IS '创建时间';
COMMENT ON COLUMN ams_chat_sessions.updated_at IS '更新时间，即最后一次消息时间';

CREATE INDEX idx_ams_session_updated ON ams_chat_sessions (updated_at);
