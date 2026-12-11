package account.ai.dao;

import account.ai.model.AmsChatSession;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * RAG 聊天会话数据访问接口，由 @MapperScan("account.ai.dao") 统一注册。
 */
public interface AmsChatSessionMapper extends BaseMapper<AmsChatSession> {
}
