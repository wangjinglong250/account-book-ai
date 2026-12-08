package account.ai.model.dto;

/** 算术验证码响应 */
public record CaptchaResponse(String captchaId, String question, int expiresInSeconds) {
}
