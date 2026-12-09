package account.ai.service;

import account.ai.dao.UserMapper;
import account.ai.exception.BizException;
import account.ai.model.User;
import account.ai.model.UserPrincipal;
import account.ai.model.dto.AuthUserResponse;
import account.ai.model.dto.LoginRequest;
import account.ai.model.dto.RegisterRequest;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** 注册、登录与会话建立 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final CaptchaService captchaService;
    private final SecurityContextRepository securityContextRepository;

    public AuthService(UserMapper userMapper,
                       PasswordEncoder passwordEncoder,
                       CaptchaService captchaService,
                       SecurityContextRepository securityContextRepository) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.captchaService = captchaService;
        this.securityContextRepository = securityContextRepository;
    }

    public AuthUserResponse register(RegisterRequest request,
                                     HttpServletRequest servletRequest,
                                     HttpServletResponse servletResponse) {
        requireValidCaptcha(request.captchaId(), request.captchaAnswer());

        if (!request.password().equals(request.confirmPassword())) {
            throw new BizException("VALIDATION_ERROR", "两次输入的密码不一致", HttpStatus.BAD_REQUEST);
        }

        String userName = request.userName().trim();
        String mobile = request.mobile().trim();

        if (userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUserName, userName)) > 0) {
            throw new BizException("USER_EXISTS", "用户名已被注册", HttpStatus.CONFLICT);
        }
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getMobile, mobile)) > 0) {
            throw new BizException("USER_EXISTS", "手机号已被注册", HttpStatus.CONFLICT);
        }

        User user = new User();
        user.setUserName(userName);
        user.setMobile(mobile);
        user.setPassword(passwordEncoder.encode(request.password()));
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册时由数据库唯一约束兜底
            throw new BizException("USER_EXISTS", "用户名或手机号已被注册", HttpStatus.CONFLICT);
        }

        startSession(user, servletRequest, servletResponse);
        log.info("用户注册成功: userId={}, userName={}, mobile={}",
                user.getId(), userName, maskMobile(mobile));
        return AuthUserResponse.from(user);
    }

    public AuthUserResponse login(LoginRequest request,
                                  HttpServletRequest servletRequest,
                                  HttpServletResponse servletResponse) {
        requireValidCaptcha(request.captchaId(), request.captchaAnswer());

        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getMobile, request.mobile().trim()));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            // 不区分手机号不存在与密码错误，避免账号枚举
            throw new BizException("BAD_CREDENTIALS", "手机号或密码错误", HttpStatus.UNAUTHORIZED);
        }

        startSession(user, servletRequest, servletResponse);
        log.info("用户登录成功: userId={}, userName={}, mobile={}",
                user.getId(), user.getUserName(), maskMobile(user.getMobile()));
        return AuthUserResponse.from(user);
    }

    private void requireValidCaptcha(String captchaId, String captchaAnswer) {
        if (!captchaService.validate(captchaId, captchaAnswer)) {
            throw new BizException("CAPTCHA_INVALID", "验证码错误或已失效，请刷新后重试", HttpStatus.BAD_REQUEST);
        }
    }

    /** 日志中的手机号仅保留前三位和后四位 */
    private static String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return "***";
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    /** 写入 SecurityContext 并持久化到会话，同时防止会话固定攻击 */
    private void startSession(User user, HttpServletRequest request, HttpServletResponse response) {
        UserPrincipal principal = new UserPrincipal(
                String.valueOf(user.getId()), user.getUserName(), user.getMobile());
        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        securityContextRepository.saveContext(context, request, response);
    }
}
