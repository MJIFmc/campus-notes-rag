/**
 * 文件作用：实现用户注册、登录与当前用户查询的认证业务流程，负责密码校验、落库与令牌签发。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. register 先用 UsernamePolicy.normalize 归一化用户名并校验密码长度与 UTF-8 字节数，再查询重名，存在则抛 USERNAME_EXISTS。
 * 2. register 先校验图像验证码（一次性消费，失败抛 CAPTCHA_INVALID），再把密码经 BCrypt 编码后写入 User，角色固定为 STUDENT；并发插入冲突由 DuplicateKeyException 兜底转为 USERNAME_EXISTS。
 * 3. login 先用 CaptchaService 校验图像验证码（一次性消费，失败抛 CAPTCHA_INVALID），再按用户名查询用户，用户不存在或密码不匹配统一抛 AUTH_FAILED，避免暴露用户名是否注册。
 * 4. passwordMatches 对超过 72 字节的密码直接判失败，并捕获 IllegalArgumentException 把异常哈希降级为认证失败而非 500。
 * 5. me 依据 AuthUser 的 userId 回查数据库，用户已被删除时抛 UNAUTHORIZED。
 */
package com.campus.notes.auth;

import java.nio.charset.StandardCharsets;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.auth.dto.AuthResponse;
import com.campus.notes.auth.dto.LoginRequest;
import com.campus.notes.auth.dto.LoginUserResponse;
import com.campus.notes.auth.dto.RegisterRequest;
import com.campus.notes.auth.dto.UserResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.user.Role;
import com.campus.notes.user.User;
import com.campus.notes.user.UserMapper;
import com.campus.notes.user.UsernamePolicy;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CaptchaService captchaService;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder,
                        JwtService jwtService, CaptchaService captchaService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.captchaService = captchaService;
    }

    // 用户注册
    public UserResponse register(RegisterRequest request) {
        // 先校验验证码（一次性：无论对错都会作废），再执行用户名/密码注册逻辑
        if (!captchaService.verify(request.captchaId(), request.captchaCode())) {
            throw new BusinessException(ErrorCode.CAPTCHA_INVALID);
        }
        // 获取用户名并且交给usernamepolicy进行用户名格式校验
        String username = UsernamePolicy.normalize(request.username());
        // 密码格式校验
        validatePassword(request.password());

        // 检查用户名是否已存在
        //MyBatis-Plus 的条件构造器语法，Wrappers：MyBatis-Plus 提供的工具类
        Long existing = userMapper.selectCount(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (existing != null && existing > 0) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT.name());
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }
        return new UserResponse(user.getUserId(), user.getUsername(), user.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        // 先校验验证码（一次性：无论对错都会作废），再校验账号密码，防止绕过人机校验
        if (!captchaService.verify(request.captchaId(), request.captchaCode())) {
            throw new BusinessException(ErrorCode.CAPTCHA_INVALID);
        }
        String username = trimUsername(request.username());
        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        if (user == null || !passwordMatches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_FAILED);
        }
        JwtToken token = jwtService.generate(user);
        return new AuthResponse(token.accessToken(), token.expiresIn(),
                new LoginUserResponse(user.getUserId(), user.getRole()));
    }

    public UserResponse me(AuthUser authUser) {
        User user = userMapper.selectById(authUser.userId());
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return new UserResponse(user.getUserId(), user.getUsername(), user.getRole());
    }

    private boolean passwordMatches(String rawPassword, String passwordHash) {
        if (rawPassword == null
                || rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }
        try {
            return passwordEncoder.matches(rawPassword, passwordHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String trimUsername(String username) {
        if (username == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }
        return username.trim();
    }

    private static void validatePassword(String password) {
        // 密码长度8-64位，且不超过72字节，为什么限制72字节，这是因为Spring Security 默认常用的密码加密
        // 算法 BCrypt最多只处理 72 字节的输入。
        if (password == null || password.isBlank()
                || password.length() < 8 || password.length() > 64
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }
    }
}
