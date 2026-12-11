package account.ai.model.dto;

/** 登录/注册成功后的响应：访问令牌与当前用户信息 */
public record AuthResponse(String token, AuthUserResponse user) {
}
