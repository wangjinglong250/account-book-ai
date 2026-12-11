package account.ai.dao;

import account.ai.model.LlmGlobalSettingEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * LLM 全局设置数据访问接口，由 @MapperScan("account.ai.dao") 统一注册。
 */
public interface LlmGlobalSettingMapper extends BaseMapper<LlmGlobalSettingEntity> {
}
