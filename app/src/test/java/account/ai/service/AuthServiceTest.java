package account.ai.service;

import account.ai.dao.UserMapper;
import account.ai.exception.BizException;
import account.ai.model.User;
import account.ai.model.dto.LoginRequest;
import account.ai.model.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private UserMapper userMapper;
    private CaptchaService captchaService;
    private TokenService tokenService;
    private AuthService authService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        captchaService = mock(CaptchaService.class);
        tokenService = mock(TokenService.class);
        authService = new AuthService(userMapper, passwordEncoder, captchaService, tokenService);
    }

    @Test
    void 注册成功应保存BCrypt密码并签发令牌() {
        when(captchaService.validate("cid", "3")).thenReturn(true);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(123456789L);
            return 1;
        });
        when(tokenService.issue(any())).thenReturn("token-abc");

        var response = authService.register(
                new RegisterRequest("tester", "13800138000", "password123", "password123", "cid", "3"));

        assertEquals("token-abc", response.token());
        assertEquals("123456789", response.user().id());
        assertEquals("tester", response.user().userName());
        assertTrue(passwordEncoder.matches("password123", capturedPassword()));
        verify(tokenService).issue(any());
    }

    @Test
    void 注册时两次密码不一致应校验失败() {
        when(captchaService.validate("cid", "3")).thenReturn(true);

        BizException exception = assertThrows(BizException.class, () -> authService.register(
                new RegisterRequest("tester", "13800138000", "password123", "password456", "cid", "3")));

        assertEquals(400, exception.getCode());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void 用户名已存在时注册失败() {
        when(captchaService.validate("cid", "3")).thenReturn(true);
        when(userMapper.selectCount(any())).thenReturn(1L);

        BizException exception = assertThrows(BizException.class, () -> authService.register(
                new RegisterRequest("tester", "13800138000", "password123", "password123", "cid", "3")));

        assertEquals(409, exception.getCode());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void 验证码错误时注册失败() {
        when(captchaService.validate("cid", "wrong")).thenReturn(false);

        BizException exception = assertThrows(BizException.class, () -> authService.register(
                new RegisterRequest("tester", "13800138000", "password123", "password123", "cid", "wrong")));

        assertEquals(400, exception.getCode());
    }

    @Test
    void 手机号不存在或密码错误时返回统一错误码() {
        when(captchaService.validate("cid", "3")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(null);

        BizException exception = assertThrows(BizException.class, () -> authService.login(
                new LoginRequest("13800138000", "password123", "cid", "3")));

        assertEquals(401, exception.getCode());
    }

    @Test
    void 密码不匹配时登录失败() {
        User user = new User();
        user.setId(1L);
        user.setUserName("tester");
        user.setMobile("13800138000");
        user.setPassword(passwordEncoder.encode("other-password"));

        when(captchaService.validate("cid", "3")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(user);

        BizException exception = assertThrows(BizException.class, () -> authService.login(
                new LoginRequest("13800138000", "password123", "cid", "3")));

        assertEquals(401, exception.getCode());
    }

    @Test
    void 登录成功应签发令牌() {
        User user = new User();
        user.setId(1L);
        user.setUserName("tester");
        user.setMobile("13800138000");
        user.setPassword(passwordEncoder.encode("password123"));

        when(captchaService.validate("cid", "3")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(tokenService.issue(any())).thenReturn("token-xyz");

        var response = authService.login(
                new LoginRequest("13800138000", "password123", "cid", "3"));

        assertEquals("token-xyz", response.token());
        assertEquals("1", response.user().id());
        verify(tokenService).issue(any());
    }

    /** 从注册调用中捕获真正落库的密码哈希 */
    private String capturedPassword() {
        org.mockito.ArgumentCaptor<User> captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        return captor.getValue().getPassword();
    }
}
