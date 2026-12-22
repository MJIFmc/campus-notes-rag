/**
 * 文件作用：以真实 Spring 上下文做端到端安全集成测试，验证安全过滤链、异常处理器与 CORS 的整体行为。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 使用 @SpringBootTest + @AutoConfigureMockMvc 启动完整上下文，通过 @Transactional 让写库用例在测试后回滚。
 * 2. 断言 /api/auth/me 与 /api/notes 在无令牌时返回 401 UNAUTHORIZED，并携带 requestId。
 * 3. 断言注册接口对外开放并返回 201，用户名用 UUID 随机串生成，避免与库中已有数据冲突。
 * 4. 断言未映射的非 API 路径无认证时同样被拒绝，而 /error 端点保持可访问并返回统一 INTERNAL_ERROR 结构。
 * 5. 断言 /api/auth/login 的 CORS 预检请求放行 http://localhost:5173，Access-Control-Allow-Origin 回写正确。
 */
package com.campus.notes.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthSecurityIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void meWithoutTokenReturns401Unauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void notesWithoutTokenReturns401Unauthorized() throws Exception {
        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void registerIsPublicAndReturns201() throws Exception {
        String username = "it_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"12345678\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.userId").isString());
    }

    @Test
    void captchaIsPublicAndReturnsPngChallenge() throws Exception {
        mockMvc.perform(get("/api/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.captchaId").isNotEmpty())
                .andExpect(jsonPath("$.data.image").value(org.hamcrest.Matchers.startsWith("data:image/png;base64,")));
    }

    @Test
    void unmappedNonApiPathIsDeniedWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/unlisted-public-path"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void errorEndpointStaysReachableWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    @Test
    void corsPreflightForLoginIsAllowed() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
