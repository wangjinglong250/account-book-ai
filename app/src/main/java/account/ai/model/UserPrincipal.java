package account.ai.model;

/**
 * 登录用户信息，随访问令牌一起存放在 Redis 中。
 */
public record UserPrincipal(String id, String userName, String mobile) {
}
