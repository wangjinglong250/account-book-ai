package account.ai.model;

import java.io.Serializable;

/**
 * 会话中保存的登录用户信息，实现 Serializable 以兼容会话序列化。
 */
public record UserPrincipal(String id, String userName, String mobile) implements Serializable {
}
