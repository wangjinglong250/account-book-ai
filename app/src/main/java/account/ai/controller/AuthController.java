package account.ai.controller;

import account.ai.model.UserPrincipal;
import account.ai.model.dto.AuthUserResponse;
import account.ai.model.dto.CaptchaResponse;
import account.ai.model.dto.CsrfTokenResponse;
import account.ai.model.dto.LoginRequest;
import account.ai.model.dto.RegisterRequest;
import account.ai.service.AuthService;
import account.ai.service.CaptchaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 认证接口：验证码、CSRF、注册、登录、当前用户、退出 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final CaptchaService captchaService;

    public AuthController(AuthService authService, CaptchaService captchaService) {
        this.authService = authService;
        this.captchaService = captchaService;
    }

    @GetMapping("/captcha")
    public CaptchaResponse captcha() {
        return captchaService.generate();
    }

    @GetMapping("/csrf")
    public CsrfTokenResponse csrf(CsrfToken csrfToken) {
        return new CsrfTokenResponse(csrfToken.getHeaderName(), csrfToken.getToken());
    }

    @PostMapping("/register")
    public AuthUserResponse register(@Valid @RequestBody RegisterRequest request,
                                     HttpServletRequest servletRequest,
                                     HttpServletResponse servletResponse) {
        return authService.register(request, servletRequest, servletResponse);
    }

    @PostMapping("/login")
    public AuthUserResponse login(@Valid @RequestBody LoginRequest request,
                                  HttpServletRequest servletRequest,
                                  HttpServletResponse servletResponse) {
        return authService.login(request, servletRequest, servletResponse);
    }

    @GetMapping("/me")
    public AuthUserResponse me(Authentication authentication) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return new AuthUserResponse(principal.id(), principal.userName(), principal.mobile());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication, HttpServletRequest servletRequest) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        HttpSession session = servletRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        log.info("用户退出登录: userId={}, userName={}", principal.id(), principal.userName());
        return ResponseEntity.noContent().build();
    }
}
