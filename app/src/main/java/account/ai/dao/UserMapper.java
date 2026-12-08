package account.ai.dao;

import account.ai.model.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 用户数据访问接口，由 @MapperScan("account.ai.dao") 统一注册。
 */
public interface UserMapper extends BaseMapper<User> {
}
