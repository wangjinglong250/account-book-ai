package account.ai.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** 登录请求：手机号 + 密码 + 验证码 */
public record LoginRequest(
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
        String mobile,

        @NotBlank(message = "请输入密码")
        String password,

        @NotBlank(message = "验证码已失效，请刷新")
        String captchaId,

        @NotBlank(message = "请输入验证码")
        String captchaAnswer
) {
}
