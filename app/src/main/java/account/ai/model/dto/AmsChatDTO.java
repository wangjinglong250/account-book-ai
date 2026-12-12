package account.ai.model.dto;

import account.ai.model.AmsChatMessage;
import account.ai.model.AmsChatSession;
import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;
import java.util.List;

public class AmsChatDTO {
    /**
     * 会话基础信息
     */
    public record SessionDTO(
            String id,
            String title
    ) {
        public static SessionDTO from(AmsChatSession session) {
            return new SessionDTO(String.valueOf(session.getId()), session.getTitle());
        }
    }

    /**
     * 聊天消息，role 使用前端约定的小写类型
     */
    public record MessageDTO(
            String id,
            String role,
            String content,
            Integer messageOrder,
            Boolean completed,
            OffsetDateTime createdAt
    ) {
        public static MessageDTO from(AmsChatMessage message) {
            return new MessageDTO(
                    String.valueOf(message.getId()),
                    message.getTypeString(),
                    message.getContent(),
                    message.getMessageOrder(),
                    message.getCompleted(),
                    message.getCreatedAt());
        }
    }

    /**
     * 发送消息请求
     */
    public record SendMessageRequest(
            @NotBlank(message = "问题不能为空")
            String question
    ) {}

    /**
     * 当前用户的唯一会话及最近历史消息
     */
    public record SessionHistoryDTO(
            SessionDTO session,
            List<MessageDTO> messages
    ) {}
}
