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

    @InjectMocks
    AuthService authService;

    @Test
    void registerCreatesStudent() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setUserId(9L);
            return 1;
        });

        UserResponse response = authService.register(new RegisterRequest("  alice  ", "password123"));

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
        when(userMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "password123")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USERNAME_EXISTS));

        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void registerMapsDuplicateKeyException() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");
        when(userMapper.insert(any(User.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "password123")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USERNAME_EXISTS));
    }

    @Test
    void registerRejectsPasswordOverBcryptByteLimit() {
        String password = "密".repeat(25);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", password)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }

    @Test
    void registerRejectsBlankPassword() {
        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "        ")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));
    }

    @Test
    void loginReturnsToken() {
        User user = existingUser();
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("password123", "hashed-password")).thenReturn(true);
        when(jwtService.generate(user)).thenReturn(new JwtToken("jwt-token", 86400));

        AuthResponse response = authService.login(new LoginRequest(" alice ", "password123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.expiresIn()).isEqualTo(86400);
        assertThat(response.user()).isEqualTo(new LoginUserResponse(9L, "STUDENT"));
    }

    @Test
    void loginRejectsWrongPassword() {
        when(userMapper.selectOne(any())).thenReturn(existingUser());
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "wrongpass")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_FAILED));

        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void loginRejectsMissingUser() {
        when(userMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "password123")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_FAILED));
    }

    @Test
    void loginRejectsPasswordOverBcryptByteLimit() {
        when(userMapper.selectOne(any())).thenReturn(existingUser());

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "密".repeat(25))))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_FAILED));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generate(any(User.class));
    }

    @Test
    void loginMapsEncoderIllegalArgumentExceptionToAuthFailed() {
        when(userMapper.selectOne(any())).thenReturn(existingUser());
        when(passwordEncoder.matches(anyString(), anyString()))
                .thenThrow(new IllegalArgumentException("password exceeds 72 bytes"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "password123")))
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

    private static User existingUser() {
        User user = new User();
        user.setUserId(9L);
        user.setUsername("alice");
        user.setPasswordHash("hashed-password");
        user.setRole("STUDENT");
        return user;
    }
}
