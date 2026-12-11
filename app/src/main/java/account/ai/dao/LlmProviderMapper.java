package account.ai.dao;

import account.ai.model.LlmProviderEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * LLM 供应商配置数据访问接口，由 @MapperScan("account.ai.dao") 统一注册。
 */
public interface LlmProviderMapper extends BaseMapper<LlmProviderEntity> {
}
