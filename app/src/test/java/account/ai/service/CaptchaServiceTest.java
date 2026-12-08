package account.ai.service;

import account.ai.model.dto.CaptchaResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptchaServiceTest {

    private final CaptchaService captchaService = new CaptchaService();

    @Test
    void 生成的题目应可被正确计算并通过校验() {
        CaptchaResponse captcha = captchaService.generate();

        assertTrue(captcha.captchaId() != null && !captcha.captchaId().isBlank());
        assertTrue(captcha.expiresInSeconds() > 0);

        int answer = solve(captcha.question());
        assertTrue(captchaService.validate(captcha.captchaId(), String.valueOf(answer)));
    }

    @Test
    void 验证码一次性使用_校验成功后不能重放() {
        CaptchaResponse captcha = captchaService.generate();
        String answer = String.valueOf(solve(captcha.question()));

        assertTrue(captchaService.validate(captcha.captchaId(), answer));
        assertFalse(captchaService.validate(captcha.captchaId(), answer));
    }

    @Test
    void 答案错误时校验失败且验证码被消费() {
        CaptchaResponse captcha = captchaService.generate();
        int answer = solve(captcha.question());

        assertFalse(captchaService.validate(captcha.captchaId(), String.valueOf(answer + 1)));
        assertFalse(captchaService.validate(captcha.captchaId(), String.valueOf(answer)));
    }

    @Test
    void 未知或空的验证码ID校验失败() {
        assertFalse(captchaService.validate(null, "1"));
        assertFalse(captchaService.validate("", "1"));
        assertFalse(captchaService.validate("not-exists", "1"));
    }

    /** 解析题目并计算正确答案 */
    private static int solve(String question) {
        String[] parts = question.replace(" = ?", "").split(" ");
        assertEquals(3, parts.length);
        int left = Integer.parseInt(parts[0]);
        int right = Integer.parseInt(parts[2]);
        return parts[1].equals("+") ? left + right : left - right;
    }
}
