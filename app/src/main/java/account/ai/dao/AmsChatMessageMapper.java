package account.ai.dao;

import account.ai.model.AmsChatMessage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * RAG 聊天消息数据访问接口，由 @MapperScan("account.ai.dao") 统一注册。
 */
public interface AmsChatMessageMapper extends BaseMapper<AmsChatMessage> {
}
