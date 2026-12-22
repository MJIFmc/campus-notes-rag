/**
 * 文件作用：暴露注册、登录与当前用户查询的 REST 接口，是认证模块对外的 HTTP 入口。
 * 所属层次：接口层（Controller）
 * 代码逻辑：
 * 1. 构造器注入 AuthService 与 CaptchaService，控制器只做参数绑定与响应封装，不承载业务逻辑。
 * 2. captcha 是公开接口：透传 CaptchaService.next() 返回 {captchaId, image}，并设置 Cache-Control: no-store 防止浏览器缓存旧验证码。
 * 3. register 用 @Valid 校验 RegisterRequest，成功后返回 201 CREATED 与 ApiResponse.ok 包裹的 UserResponse。
 * 4. login 接收 @Valid LoginRequest，透传 AuthService.login 返回令牌与用户信息的 AuthResponse。
 * 5. me 通过 @AuthenticationPrincipal 取过滤器写入的 AuthUser，为 null 时抛 BusinessException(UNAUTHORIZED) 兜底。
 */
package com.campus.notes.auth;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.auth.dto.AuthResponse;
import com.campus.notes.auth.dto.CaptchaResponse;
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

    private final CaptchaService captchaService;

    public AuthController(AuthService authService, CaptchaService captchaService) {
        this.authService = authService;
        this.captchaService = captchaService;
    }

    // 获取图像验证码（公开接口，no-store 防止缓存旧图）
    @GetMapping("/captcha")
    public ResponseEntity<ApiResponse<CaptchaResponse>> captcha() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(captchaService.next()));
    }

    // 注册
    // @RequestBody反序列化请求体
    // @Valid参数校验，校验规则有对应的参数的注解定义
    // ResponseEntity<T> 是 Spring Framework 提供的一个类（位于 org.springframework.http
    // 包），用来完整地表示一个 HTTP 响应。包含响应头、响应体、状态码等信息。
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        //一版return不用设置响应头，spb会自动设置标准响应头，只有在需要传令牌、文件等特殊情况才需要自己设置
        //设置状态码为201，201 Created：专门表示“请求成功，并且服务器新建了一个持久化资源”。
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(authService.register(request)));
    }

    // 登录
    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    // 查询当前用户信息
    //使用的是apiresponse而不是responseentity，这是因为我们这里不需要设置状态码为201而是使用默认的200即可
    //200 OK：表示“请求成功了”（最通用的成功状态）。适合查询（如 GET /me）或校验/执行动作（如 POST /login 登录换令牌）。
    //apiresponse封装了响应体，返回给前端
    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return ApiResponse.ok(authService.me(authUser));
    }
}
