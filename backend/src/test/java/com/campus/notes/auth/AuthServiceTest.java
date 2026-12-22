/**
 * 文件作用：用 Mockito 单元测试覆盖 AuthService 的注册、登录、当前用户查询三条主流程及其边界与异常分支。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用 @Mock 隔离 UserMapper、PasswordEncoder、JwtService，@InjectMocks 注入待测 AuthService。
 * 2. 注册用例先统一打桩验证码通过，验证用户名首尾空格被裁剪、密码经 BCrypt 编码后落库、角色固定为 STUDENT，并用 ArgumentCaptor 断写入参；另有验证码不过时先于用户名检查失败的用例。
 * 3. 参数化用例覆盖保留用户名、非法用户名（空格、连字符、中文、脚本标签、过短）以及超 BCrypt 72 字节和全空白密码的拒绝。
 * 4. 注册用例还验证并发下 insert 抛 DuplicateKeyException 时被映射为 USERNAME_EXISTS，且查重命中后不再执行插入。
 * 5. 登录用例先打桩验证码通过，验证密码匹配后由 JwtService 生成令牌、返回 expiresIn 与不带用户名的 LoginUserResponse，用户不存在或密码错误统一抛 AUTH_FAILED，验证码不过抛 CAPTCHA_INVALID。
 * 6. me 用例验证按主键查询用户，用户已删除时抛 UNAUTHORIZED 而不是返回空对象。
 */
package com.campus.notes.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.campus.notes.auth.dto.AuthResponse;
import com.campus.notes.auth.dto.LoginRequest;
import com.campus.notes.auth.dto.LoginUserResponse;
import com.campus.notes.auth.dto.RegisterRequest;
import com.campus.notes.auth.dto.UserResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.user.User;
import com.campus.notes.user.UserMapper;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UserMapper userMapper;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    JwtService jwtService;

    @Mock
    CaptchaService captchaService;

    @InjectMocks
    AuthService authService;

    @Test
    void registerCreatesStudent() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setUserId(9L);
            return 1;
        });

        UserResponse response = authService.register(new RegisterRequest("  alice  ", "password123", "captcha-1", "9K7A"));

        assertThat(response.userId()).isEqualTo(9L);
        assertThat(response.username()).isEqualTo("alice");
        assertThat(response.role()).isEqualTo("STUDENT");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("alice");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed-password");
    }

    @Test
    void registerRejectsExistingUsername() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "password123", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USERNAME_EXISTS));

        verify(userMapper, never()).insert(any(User.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin", "Admin", "ROOT", "administrator", "system", "support", "moderator", "superadmin"})
    void registerRejectsReservedUsername(String username) {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(new RegisterRequest(username, "password123", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verify(userMapper, never()).insert(any(User.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"bad name", "bad-name", "名字abc", "<script>", "ab"})
    void registerRejectsInvalidUsername(String username) {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(new RegisterRequest(username, "password123", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void registerAcceptsUnderscoreUsername() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setUserId(10L);
            return 1;
        });

        UserResponse response = authService.register(new RegisterRequest("alice_01", "password123", "captcha-1", "9K7A"));

        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.username()).isEqualTo("alice_01");
        assertThat(response.role()).isEqualTo("STUDENT");
    }

    @Test
    void registerMapsDuplicateKeyException() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");
        when(userMapper.insert(any(User.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "password123", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USERNAME_EXISTS));
    }

    @Test
    void registerRejectsPasswordOverBcryptByteLimit() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        String password = "密".repeat(25);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", password, "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }

    @Test
    void registerRejectsBlankPassword() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "        ", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }

    @Test
    void loginReturnsToken() {
        User user = existingUser();
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("password123", "hashed-password")).thenReturn(true);
        when(jwtService.generate(user)).thenReturn(new JwtToken("jwt-token", 86400));

        AuthResponse response = authService.login(new LoginRequest(" alice ", "password123", "captcha-1", "9K7A"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.expiresIn()).isEqualTo(86400);
        assertThat(response.user()).isEqualTo(new LoginUserResponse(9L, "STUDENT"));
    }

    @Test
    void loginRejectsInvalidCaptchaBeforePasswordCheck() {
        when(captchaService.verify("captcha-1", "ZZZZ")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("alice", "password123", "captcha-1", "ZZZZ")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CAPTCHA_INVALID));

        // 验证码不过就不查库、不比对密码，便宜的检查在前
        verify(userMapper, never()).selectOne(any());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void loginRejectsWrongPassword() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(existingUser());
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("alice", "wrongpass", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_FAILED));

        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void loginRejectsMissingUser() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("alice", "password123", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_FAILED));
    }

    @Test
    void loginRejectsPasswordOverBcryptByteLimit() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(existingUser());

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("alice", "密".repeat(25), "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_FAILED));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void loginMapsEncoderIllegalArgumentExceptionToAuthFailed() {
        when(captchaService.verify("captcha-1", "9K7A")).thenReturn(true);
        when(userMapper.selectOne(any())).thenReturn(existingUser());
        when(passwordEncoder.matches(anyString(), anyString()))
                .thenThrow(new IllegalArgumentException("password exceeds 72 bytes"));

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("alice", "password123", "captcha-1", "9K7A")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_FAILED));

        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void meReturnsUser() {
        when(userMapper.selectById(9L)).thenReturn(existingUser());

        UserResponse response = authService.me(new AuthUser(9L, "alice", "STUDENT"));

        assertThat(response.userId()).isEqualTo(9L);
        assertThat(response.username()).isEqualTo("alice");
        assertThat(response.role()).isEqualTo("STUDENT");
    }

    @Test
    void meRejectsMissingUser() {
        when(userMapper.selectById(9L)).thenReturn(null);

        assertThatThrownBy(() -> authService.me(new AuthUser(9L, "alice", "STUDENT")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED));
    }

    @Test
    void registerRejectsInvalidCaptchaBeforeUsernameCheck() {
        when(captchaService.verify("captcha-1", "ZZZZ")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("alice", "password123", "captcha-1", "ZZZZ")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CAPTCHA_INVALID));

        // 验证码不过就不查重、不落库，便宜的检查在前
        verify(userMapper, never()).selectCount(any());
        verify(userMapper, never()).insert(any(User.class));
    }

    private static User existingUser() {
        User user = new User();
        user.setUserId(9L);
        user.setUsername("alice");
        user.setPasswordHash("hashed-password");
        user.setRole("STUDENT");
        return user;
    }
}
