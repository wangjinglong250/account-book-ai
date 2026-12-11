-- RAG 聊天消息表：存储用户问题与 AI 回答
CREATE TABLE ams_chat_messages
(
    id            BIGINT      NOT NULL,
    user_id       BIGINT      NOT NULL,
    session_id    BIGINT      NOT NULL,
    type          VARCHAR(20) NOT NULL,
    content       TEXT        NOT NULL,
    message_order INTEGER     NOT NULL,
    completed     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_ams_chat_messages PRIMARY KEY (id),
    CONSTRAINT ck_ams_chat_messages_type CHECK (type IN ('USER', 'ASSISTANT'))
);

COMMENT ON TABLE ams_chat_messages IS 'RAG 聊天消息表，存储用户问题与 AI 回答';
COMMENT ON COLUMN ams_chat_messages.id IS '主键，雪花 ID，由应用生成';
COMMENT ON COLUMN ams_chat_messages.user_id IS '所属用户 ID';
COMMENT ON COLUMN ams_chat_messages.session_id IS '所属会话 ID';
COMMENT ON COLUMN ams_chat_messages.type IS '消息类型：USER-用户提问，ASSISTANT-AI 回答';
COMMENT ON COLUMN ams_chat_messages.content IS '消息内容';
COMMENT ON COLUMN ams_chat_messages.message_order IS '消息顺序，用于会话内排序';
COMMENT ON COLUMN ams_chat_messages.completed IS '是否已完成，流式响应时用于标记生成中';
COMMENT ON COLUMN ams_chat_messages.created_at IS '创建时间';
COMMENT ON COLUMN ams_chat_messages.updated_at IS '更新时间，流式响应时随之刷新';

CREATE INDEX idx_ams_message_session ON ams_chat_messages (session_id);
CREATE INDEX idx_ams_message_order ON ams_chat_messages (session_id, message_order);
