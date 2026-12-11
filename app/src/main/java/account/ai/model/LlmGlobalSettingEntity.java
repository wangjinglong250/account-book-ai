package account.ai.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * LLM 全局设置，对应表 llm_global_setting。
 * 单例表：主键固定为 {@link #SINGLETON_ID}，因此使用 INPUT 策略而非雪花 ID。
 * created_at / updated_at 由数据库默认值维护，插入时留空即可。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("llm_global_setting")
public class LlmGlobalSettingEntity implements Serializable {

    /** 单例主键，数据库同时用 CHECK 约束保证只有这一行 */
    public static final Long SINGLETON_ID = 1L;

    @TableId(type = IdType.INPUT)
    private Long id;

    /** 默认对话供应商 ID */
    private String defaultChatProviderId;

    /** 默认向量供应商 ID */
    private String defaultEmbeddingProviderId;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;
}
