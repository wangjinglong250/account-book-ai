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
 * RAG 聊天会话，对应表 ams_chat_sessions。
 * 一个会话包含多条 {@link AmsChatMessage}，通过 sessionId 关联，不使用 ORM 关系映射。
 * 主键为 MyBatis-Plus 雪花 ID，由应用生成；created_at / updated_at 由数据库默认值维护。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("ams_chat_sessions")
public class AmsChatSession implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属用户 ID，对应 ams_user.id */
    private Long userId;

    /** 会话标题，可自动生成或用户自定义 */
    private String title;

    /** 会话状态，按枚举名写入 VARCHAR */
    private SessionStatus status = SessionStatus.ACTIVE;

    /** 消息数量，冗余字段便于列表展示 */
    private Integer messageCount = 0;

    /** 是否置顶，数据库保证非空 */
    private Boolean isPinned = false;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public enum SessionStatus {
        /** 活跃会话 */
        ACTIVE,
        /** 已归档 */
        ARCHIVED
    }
}
