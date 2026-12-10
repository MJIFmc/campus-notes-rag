/**
 * 文件作用：用 @WebMvcTest 切片测试 TagController，验证标签创建与列表接口的状态码、统一响应体结构以及业务异常到 HTTP 状态的映射。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 只加载 TagController，用 @MockitoBean 替换 TagService，@Import(GlobalExceptionHandler.class) 引入全局异常处理器，addFilters = false 关闭安全过滤器链。
 * 2. 关闭过滤器后 SecurityContextHolderFilter 不再加载认证信息，故 @BeforeEach 直接向 TestSecurityContextHolder 写入 AuthUser(9L,"alice","STUDENT") 的 UsernamePasswordAuthenticationToken，使 @AuthenticationPrincipal 能解析当前用户，@AfterEach 清理上下文。
 * 3. createReturns201AndStringTagId 打桩 tagService.create 后 POST /api/tags，断言 201、code=OK、tagId 以字符串返回且 requestId 非空。
 * 4. blankNameReturns400 与 duplicateNameReturns409 分别覆盖参数校验失败（PARAM_INVALID/400）和 BusinessException(NAME_CONFLICT) 被全局异常处理器映射为 409。
 * 5. listReturns200WithItems 覆盖 GET /api/tags 返回 data.items 数组，并 verify 业务方法以当前用户 id 调用一次。
 */
package com.campus.notes.tag;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.common.GlobalExceptionHandler;
import com.campus.notes.tag.dto.TagResponse;

@WebMvcTest(TagController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class TagControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TagService tagService;

    private Authentication authentication;

    @BeforeEach
    void setUpSecurityContext() {
        authentication = new UsernamePasswordAuthenticationToken(
                new AuthUser(9L, "alice", "STUDENT"), null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        // addFilters = false skips SecurityContextHolderFilter, which would normally load
        // the context saved by the authentication(...) post-processor. Populate the holder
        // directly so @AuthenticationPrincipal can resolve the principal.
        TestSecurityContextHolder.setAuthentication(authentication);
    }

    @AfterEach
    void clearSecurityContext() {
        TestSecurityContextHolder.clearContext();
    }

    @Test
    void createReturns201AndStringTagId() throws Exception {
        when(tagService.create(eq(9L), any()))
                .thenReturn(new TagResponse(3L, "java"));

        mockMvc.perform(post("/api/tags")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"java\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.tagId").value("3"))
                .andExpect(jsonPath("$.data.name").value("java"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void blankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/tags")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void duplicateNameReturns409() throws Exception {
        when(tagService.create(eq(9L), any()))
                .thenThrow(new BusinessException(ErrorCode.NAME_CONFLICT));

        mockMvc.perform(post("/api/tags")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"java\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NAME_CONFLICT"));
    }

    @Test
    void listReturns200WithItems() throws Exception {
        when(tagService.list(9L)).thenReturn(List.of(
                new TagResponse(1L, "java"),
                new TagResponse(2L, "rust")));

        mockMvc.perform(get("/api/tags")
                        .with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].tagId").value("1"))
                .andExpect(jsonPath("$.data.items[0].name").value("java"))
                .andExpect(jsonPath("$.data.items[1].tagId").value("2"))
                .andExpect(jsonPath("$.data.items[1].name").value("rust"));

        verify(tagService).list(9L);
    }
}
