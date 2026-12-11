package account.ai.model.dto;

import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDateTime;
import java.util.List;

public class AmsChatDTO {
    /**
     * 会话基础信息
     */
    public record SessionDTO(
            String id,
            String title
    ) {}

    /**
     * 创建会话请求
     */
    public record CreateSessionRequest(
            Long userId,
            String title  // 可选，为空则自动生成
    ) {}
}
