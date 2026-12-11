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
 * LLM 供应商配置，对应表 llm_provider_config。
 * id 为业务标识（如 dashscope），由调用方指定，因此使用 INPUT 策略而非雪花 ID。
 * created_at / updated_at 由数据库默认值维护，插入时留空即可。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("llm_provider_config")
public class LlmProviderEntity implements Serializable {

    @TableId(type = IdType.INPUT)
    private String id;

    /** OpenAI 兼容接口地址 */
    private String baseUrl;

    /** 加密后的 API Key 密文 */
    private String apiKeyCiphertext;

    /** API Key 加密使用的随机向量 */
    private String apiKeyNonce;

    /** 对话模型名称 */
    private String model;

    /** 向量模型名称，为空表示不支持向量化 */
    private String embeddingModel;

    /** 向量维度，为空时使用全局默认值 */
    private Integer embeddingDimensions;

    /** 是否支持向量化 */
    private boolean supportsEmbedding;

    /** 采样温度，为空时使用默认值 */
    private Double temperature;

    /** 是否启用 */
    private boolean enabled;

    /** 是否内置供应商，内置项不允许删除 */
    private boolean builtin;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;
}
