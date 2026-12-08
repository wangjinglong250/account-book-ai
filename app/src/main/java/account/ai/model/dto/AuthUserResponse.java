package account.ai.model.dto;

import account.ai.model.User;

/** 当前登录用户信息，id 以字符串返回避免前端精度丢失 */
public record AuthUserResponse(String id, String userName, String mobile) {

    public static AuthUserResponse from(User user) {
        return new AuthUserResponse(String.valueOf(user.getId()), user.getUserName(), user.getMobile());
    }
}
