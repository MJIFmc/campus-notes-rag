/**
 * 文件作用：暴露注册、登录与当前用户查询的 REST 接口，是认证模块对外的 HTTP 入口。
 * 所属层次：接口层（Controller）
 * 代码逻辑：
 * 1. 构造器注入 AuthService，控制器只做参数绑定与响应封装，不承载业务逻辑。
 * 2. register 用 @Valid 校验 RegisterRequest，成功后返回 201 CREATED 与 ApiResponse.ok 包裹的 UserResponse。
 * 3. login 接收 @Valid LoginRequest，透传 AuthService.login 返回令牌与用户信息的 AuthResponse。
 * 4. me 通过 @AuthenticationPrincipal 取过滤器写入的 AuthUser，为 null 时抛 BusinessException(UNAUTHORIZED) 兜底。
 */
package com.campus.notes.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.auth.dto.AuthResponse;
import com.campus.notes.auth.dto.LoginRequest;
import com.campus.notes.auth.dto.RegisterRequest;
import com.campus.notes.auth.dto.UserResponse;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // 注册
    // @RequestBody反序列化请求体
    // @Valid参数校验，校验规则有对应的参数的注解定义
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(authService.register(request)));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return ApiResponse.ok(authService.me(authUser));
    }
}
