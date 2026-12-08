package account.ai.service;

import account.ai.model.dto.CaptchaResponse;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 算术验证码服务。
 * 答案仅保存在服务端内存中，一次性使用；多实例部署时应替换为 Redis 等共享存储。
 */
@Service
public class CaptchaService {

    private static final int EXPIRE_SECONDS = 120;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Challenge> challenges = new ConcurrentHashMap<>();

    public CaptchaResponse generate() {
        purgeExpired();

        int first = random.nextInt(9) + 1;
        int second = random.nextInt(9) + 1;
        int left = Math.max(first, second);
        int right = Math.min(first, second);

        boolean addition = random.nextBoolean();
        int answer;
        String question;
        if (addition) {
            answer = left + right;
            question = left + " + " + right + " = ?";
        } else {
            answer = left - right;
            question = left + " - " + right + " = ?";
        }

        String captchaId = UUID.randomUUID().toString();
        challenges.put(captchaId, new Challenge(answer, Instant.now().plusSeconds(EXPIRE_SECONDS)));
        return new CaptchaResponse(captchaId, question, EXPIRE_SECONDS);
    }

    /** 校验并消费验证码，无论成功与否都不能重复使用 */
    public boolean validate(String captchaId, String answer) {
        if (captchaId == null || captchaId.isBlank() || answer == null || answer.isBlank()) {
            return false;
        }
        Challenge challenge = challenges.remove(captchaId);
        if (challenge == null || challenge.expiresAt().isBefore(Instant.now())) {
            return false;
        }
        try {
            return challenge.answer() == Integer.parseInt(answer.trim());
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        challenges.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
    }

    private record Challenge(int answer, Instant expiresAt) {
    }
}
