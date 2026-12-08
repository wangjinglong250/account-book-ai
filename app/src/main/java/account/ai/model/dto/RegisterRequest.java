package account.ai.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 注册请求：用户名 + 手机号 + 密码 + 确认密码 + 验证码 */
public record RegisterRequest(
        @NotBlank(message = "请输入用户名")
        @Pattern(regexp = "^[A-Za-z0-9_\\u4e00-\\u9fa5]{2,32}$", message = "用户名为 2-32 位字母、数字、下划线或中文")
        String userName,

        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
        String mobile,

        @NotBlank(message = "请输入密码")
        @Size(min = 8, max = 64, message = "密码长度为 8-64 位")
        String password,

        @NotBlank(message = "请再次输入密码")
        String confirmPassword,

        @NotBlank(message = "验证码已失效，请刷新")
        String captchaId,

        @NotBlank(message = "请输入验证码")
        String captchaAnswer
) {
}
