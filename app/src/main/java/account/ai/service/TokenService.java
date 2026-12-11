package account.ai.service;

import account.ai.model.UserPrincipal;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;

/**
 * 不透明访问令牌服务。
 * 令牌与用户信息以 Redis 为唯一存储，服务端不保存会话，多实例部署时共享同一份登录态。
 */
@Service
public class TokenService {

    /** 令牌在 Redis 中的键前缀，值为序列化后的用户信息 */
    private static final String KEY_PREFIX = "auth:token:";
    private static final int TOKEN_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RedissonClient redissonClient;
    private final ObjectMapper objectMapper;
    private final Duration tokenTtl;

    public TokenService(RedissonClient redissonClient,
                        ObjectMapper objectMapper,
                        @Value("${auth.token.ttl:7d}") Duration tokenTtl) {
        this.redissonClient = redissonClient;
        this.objectMapper = objectMapper;
        this.tokenTtl = tokenTtl;
    }

    /** 签发令牌：随机串作为键，用户信息作为值写入 Redis */
    public String issue(UserPrincipal principal) {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        try {
            bucket(token).set(objectMapper.writeValueAsString(principal), tokenTtl);
        } catch (JacksonException e) {
            throw new IllegalStateException("登录令牌序列化失败", e);
        }
        return token;
    }

    /** 解析令牌，成功时顺延有效期；令牌不存在或内容损坏时返回 null */
    public UserPrincipal resolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        RBucket<String> bucket = bucket(token);
        String value = bucket.get();
        if (value == null) {
            return null;
        }
        try {
            UserPrincipal principal = objectMapper.readValue(value, UserPrincipal.class);
            bucket.expire(tokenTtl);
            return principal;
        } catch (JacksonException e) {
            bucket.delete();
            return null;
        }
    }

    /** 退出登录时删除令牌，立即失效 */
    public void revoke(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        bucket(token).delete();
    }

    private RBucket<String> bucket(String token) {
        return redissonClient.getBucket(KEY_PREFIX + token);
    }
}
