package account.ai.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * RAG 聊天消息，对应表 ams_chat_messages。
 * 存储用户问题与 AI 回答；主键为 MyBatis-Plus 雪花 ID，由应用生成。
 * created_at / updated_at 由数据库默认值维护，插入时留空即可。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("ams_chat_messages")
public class AmsChatMessage implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属用户 ID */
    private Long userId;

    /** 所属会话 ID */
    private Long sessionId;

    /** 消息类型，按枚举名写入 VARCHAR */
    private MessageType type;

    /** 消息内容 */
    private String content;

    /** 消息顺序，用于会话内排序 */
    private Integer messageOrder;

    /** 是否已完成，流式响应时用于标记生成中 */
    private Boolean completed = true;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public enum MessageType {
        /** 用户消息 */
        USER,
        /** AI 回答 */
        ASSISTANT
    }

    /** 获取类型字符串（小写，用于前端） */
    public String getTypeString() {
        return type.name().toLowerCase();
    }
}
