package account.ai.controller;

import account.ai.model.UserPrincipal;
import account.ai.model.dto.AuthResponse;
import account.ai.model.dto.AuthUserResponse;
import account.ai.model.dto.CaptchaResponse;
import account.ai.model.dto.LoginRequest;
import account.ai.model.dto.RegisterRequest;
import account.ai.service.AuthService;
import account.ai.service.CaptchaService;
import account.ai.service.TokenService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 认证接口：验证码、注册、登录、当前用户、退出 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final CaptchaService captchaService;
    private final TokenService tokenService;

    public AuthController(AuthService authService, CaptchaService captchaService, TokenService tokenService) {
        this.authService = authService;
        this.captchaService = captchaService;
        this.tokenService = tokenService;
    }

    @GetMapping("/captcha")
    public CaptchaResponse captcha() {
        return captchaService.generate();
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public AuthUserResponse me(Authentication authentication) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return new AuthUserResponse(principal.id(), principal.userName(), principal.mobile());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        // 令牌由认证过滤器放入 credentials，退出时直接从 Redis 删除
        if (authentication.getCredentials() instanceof String token) {
            tokenService.revoke(token);
        }
        log.info("用户退出登录: userId={}, userName={}", principal.id(), principal.userName());
        return ResponseEntity.noContent().build();
    }
}
