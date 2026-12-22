/**
 * 文件作用：以 WebMvcTest 切片验证 AuthController 的注册、登录、当前用户接口的 HTTP 契约与错误码映射。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用 @WebMvcTest(AuthController.class) 只加载 MVC 切片，AuthService 由 @MockitoBean 打桩，并 @Import 全局异常处理器。
 * 2. @AutoConfigureMockMvc(addFilters = false) 关闭安全过滤器链，认证信息改由 authentication() 请求后处理器与 TestSecurityContextHolder 直接注入。
 * 3. 覆盖正常路径：注册返回 201 且 userId 序列化为字符串，登录返回 accessToken 且用户信息不含 username。
 * 4. 覆盖参数校验失败（用户名过短、非法字符、缺字段、畸形 JSON）、用户名重复 409、密码错误 401 等异常映射。
 * 5. me 接口用例手工向 TestSecurityContextHolder 写入认证，使 @AuthenticationPrincipal 能解析出当前用户。
 * 6. 每个用例后清空 TestSecurityContextHolder，防止安全上下文在测试间泄漏。
 */
package com.campus.notes.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.campus.notes.auth.dto.AuthResponse;
import com.campus.notes.auth.dto.CaptchaResponse;
import com.campus.notes.auth.dto.LoginUserResponse;
import com.campus.notes.auth.dto.UserResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.common.GlobalExceptionHandler;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AuthService authService;

    @MockitoBean
    CaptchaService captchaService;

    @AfterEach
    void clearSecurityContext() {
        TestSecurityContextHolder.clearContext();
    }

    @Test
    void registerReturns201AndStringUserId() throws Exception {
        when(authService.register(any()))
                .thenReturn(new UserResponse(9L, "alice", "STUDENT"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"12345678\","
                                + "\"captchaId\":\"captcha-1\",\"captchaCode\":\"9K7A\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.userId").value("9"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void registerWithoutCaptchaFieldsReturns400() throws Exception {
        // 旧客户端不带验证码字段的请求体必须被拒绝，防止绕过人机校验
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"12345678\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void registerInvalidCaptchaReturns400() throws Exception {
        when(authService.register(any()))
                .thenThrow(new BusinessException(ErrorCode.CAPTCHA_INVALID));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"12345678\","
                                + "\"captchaId\":\"captcha-1\",\"captchaCode\":\"ZZZZ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CAPTCHA_INVALID"));
    }

    @Test
    void loginReturnsUserWithoutUsername() throws Exception {
        when(authService.login(any()))
                .thenReturn(new AuthResponse("token", 86400, new LoginUserResponse(9L, "STUDENT")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"12345678\","
                                + "\"captchaId\":\"captcha-1\",\"captchaCode\":\"9K7A\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").value("token"))
                .andExpect(jsonPath("$.data.user.userId").value("9"))
                .andExpect(jsonPath("$.data.user.username").doesNotExist());
    }

    @Test
    void loginWithoutCaptchaFieldsReturns400() throws Exception {
        // 旧客户端不带验证码字段的请求体必须被拒绝，防止绕过人机校验
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"12345678\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void invalidCaptchaReturns400() throws Exception {
        when(authService.login(any()))
                .thenThrow(new BusinessException(ErrorCode.CAPTCHA_INVALID));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"12345678\","
                                + "\"captchaId\":\"captcha-1\",\"captchaCode\":\"ZZZZ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CAPTCHA_INVALID"));
    }

    @Test
    void invalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void invalidUsernameCharactersReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bad name\",\"password\":\"12345678\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void missingFieldsReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void duplicateUsernameReturns409() throws Exception {
        when(authService.register(any()))
                .thenThrow(new BusinessException(ErrorCode.USERNAME_EXISTS));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"12345678\","
                                + "\"captchaId\":\"captcha-1\",\"captchaCode\":\"9K7A\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_EXISTS"));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        when(authService.login(any()))
                .thenThrow(new BusinessException(ErrorCode.AUTH_FAILED));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"wrong-pass\","
                                + "\"captchaId\":\"captcha-1\",\"captchaCode\":\"9K7A\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_FAILED"));
    }

    @Test
    void captchaReturnsImageWithNoStoreHeader() throws Exception {
        when(captchaService.next())
                .thenReturn(new CaptchaResponse("captcha-1", "data:image/png;base64,QUJD"));

        mockMvc.perform(get("/api/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.captchaId").value("captcha-1"))
                .andExpect(jsonPath("$.data.image").value("data:image/png;base64,QUJD"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void meReturnsCurrentUser() throws Exception {
        when(authService.me(any()))
                .thenReturn(new UserResponse(9L, "alice", "STUDENT"));
        var authentication = new UsernamePasswordAuthenticationToken(
                new AuthUser(9L, "alice", "STUDENT"), null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        // addFilters = false skips SecurityContextHolderFilter, which would normally load
        // the context saved by the authentication(...) post-processor. Populate the holder
        // directly so @AuthenticationPrincipal can resolve the principal.
        TestSecurityContextHolder.setAuthentication(authentication);

        mockMvc.perform(get("/api/auth/me").with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value("9"))
                .andExpect(jsonPath("$.data.username").value("alice"));
    }
}
