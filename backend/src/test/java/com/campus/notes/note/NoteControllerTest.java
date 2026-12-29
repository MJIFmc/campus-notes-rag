/**
 * 文件作用：以 MockMvc 切片测试 NoteController 的 HTTP 契约（状态码、统一响应结构、鉴权入口与异常映射），Service 层全部用 Mock 隔离。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 用 @WebMvcTest(NoteController.class) 只装配 Web 层，@AutoConfigureMockMvc(addFilters = false) 关闭安全过滤器链，@MockitoBean 替换 NoteService，并用 @Import(GlobalExceptionHandler.class) 让业务异常映射为 HTTP 错误码。
 * 2. @BeforeEach 直接向 TestSecurityContextHolder 写入携带 AuthUser(9L, "alice", "STUDENT") 的 UsernamePasswordAuthenticationToken，以绕过被关闭的 SecurityContextHolderFilter；@AfterEach 清理上下文，避免用例之间相互污染。
 * 3. 覆盖创建返回 201 且 indexStatus 为 PENDING、创建触发 NOTE_CREATE 限流超限返回 429 且不触达 Service、更新成功返回递增 version、陈旧版本返回 409、详情返回 tags/outgoingLinks/backlinks、删除缺少 version 或 version 小于 1 时返回 400 且不触达 Service。
 * 4. 覆盖列表的分页与默认值（page=1、pageSize=20）、tagId 透传给 Service，以及 principal 缺失时返回 401 UNAUTHORIZED。
 * 5. 断言 data 中 noteId、folderId 等以字符串形式序列化以避免前端长整型精度丢失，并用 verify/verifyNoInteractions 校验 Service 方法入参及是否被调用。
 */
package com.campus.notes.note;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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
import com.campus.notes.common.RateLimitService;
import com.campus.notes.common.RateLimitService.Action;
import com.campus.notes.note.dto.NoteDeleteResponse;
import com.campus.notes.note.dto.NoteDetailResponse;
import com.campus.notes.note.dto.NoteLinkResponse;
import com.campus.notes.note.dto.NoteListResponse;
import com.campus.notes.note.dto.NoteSaveResponse;
import com.campus.notes.note.dto.NoteSummaryResponse;
import com.campus.notes.note.dto.NoteTagResponse;

@WebMvcTest(NoteController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class NoteControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    NoteService noteService;

    @MockitoBean
    RateLimitService rateLimitService;

    private Authentication authentication;

    @BeforeEach
    void setUpSecurityContext() {
        when(rateLimitService.tryAcquire(any(Long.class), any(Action.class))).thenReturn(true);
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
    void createReturns201WithPendingIndexStatus() throws Exception {
        when(noteService.create(eq(9L), any()))
                .thenReturn(new NoteSaveResponse(7L, 1, "PENDING", List.of()));

        mockMvc.perform(post("/api/notes")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"hello\",\"contentMd\":\"# hi\",\"tagIds\":[3,4]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.noteId").value("7"))
                .andExpect(jsonPath("$.data.version").value(1))
                .andExpect(jsonPath("$.data.indexStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.linkWarnings").isArray())
                .andExpect(jsonPath("$.data.linkWarnings").isEmpty())
                .andExpect(jsonPath("$.requestId").isNotEmpty());

        verify(rateLimitService).tryAcquire(9L, Action.NOTE_CREATE);
        verify(noteService).create(eq(9L), any());
    }

    @Test
    void createRateLimitedReturns429WithoutCallingService() throws Exception {
        when(rateLimitService.tryAcquire(9L, Action.NOTE_CREATE)).thenReturn(false);

        mockMvc.perform(post("/api/notes")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"hello\",\"contentMd\":\"# hi\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.message").value("创建笔记过于频繁，请稍后再试"));

        verify(rateLimitService).tryAcquire(9L, Action.NOTE_CREATE);
        verifyNoInteractions(noteService);
    }

    @Test
    void createBlankTitleReturns400() throws Exception {
        mockMvc.perform(post("/api/notes")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        verifyNoInteractions(noteService);
    }

    @Test
    void updateStaleVersionReturns409() throws Exception {
        when(noteService.update(eq(9L), eq(7L), any()))
                .thenThrow(new BusinessException(ErrorCode.VERSION_CONFLICT));

        mockMvc.perform(put("/api/notes/7")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"hello\",\"version\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
    }

    @Test
    void updateReturns200WithNextVersion() throws Exception {
        when(noteService.update(eq(9L), eq(7L), any()))
                .thenReturn(new NoteSaveResponse(7L, 2, "PENDING", List.of()));

        mockMvc.perform(put("/api/notes/7")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"hello\",\"version\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.noteId").value("7"))
                .andExpect(jsonPath("$.data.version").value(2));

        verify(noteService).update(eq(9L), eq(7L), any());
    }

    @Test
    void getReturns200WithStringIdAndTags() throws Exception {
        when(noteService.get(9L, 7L)).thenReturn(new NoteDetailResponse(
                7L, "hello", "# hi", 3L, 2, "PENDING",
                List.of(new NoteTagResponse(3L, "java"), new NoteTagResponse(4L, "rust")),
                List.of(new NoteLinkResponse(11L, "outgoing")),
                List.of(new NoteLinkResponse(12L, "backlink"))));

        mockMvc.perform(get("/api/notes/7")
                        .with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.noteId").value("7"))
                .andExpect(jsonPath("$.data.title").value("hello"))
                .andExpect(jsonPath("$.data.contentMd").value("# hi"))
                .andExpect(jsonPath("$.data.folderId").value("3"))
                .andExpect(jsonPath("$.data.version").value(2))
                .andExpect(jsonPath("$.data.indexStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.tags.length()").value(2))
                .andExpect(jsonPath("$.data.tags[0].tagId").value("3"))
                .andExpect(jsonPath("$.data.tags[0].name").value("java"))
                .andExpect(jsonPath("$.data.tags[1].tagId").value("4"))
                .andExpect(jsonPath("$.data.outgoingLinks[0].noteId").value("11"))
                .andExpect(jsonPath("$.data.outgoingLinks[0].title").value("outgoing"))
                .andExpect(jsonPath("$.data.backlinks[0].noteId").value("12"))
                .andExpect(jsonPath("$.data.backlinks[0].title").value("backlink"));

        verify(noteService).get(9L, 7L);
    }

    @Test
    void deleteWithoutVersionReturns400() throws Exception {
        mockMvc.perform(delete("/api/notes/7")
                        .with(authentication(authentication)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        verifyNoInteractions(noteService);
    }

    @Test
    void deleteWithVersionBelowOneReturns400WithoutCallingService() throws Exception {
        mockMvc.perform(delete("/api/notes/7")
                        .with(authentication(authentication))
                        .param("version", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        mockMvc.perform(delete("/api/notes/7")
                        .with(authentication(authentication))
                        .param("version", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));

        verifyNoInteractions(noteService);
    }

    @Test
    void deleteReturns200WithDeletedTrue() throws Exception {
        when(noteService.delete(9L, 7L, 2)).thenReturn(new NoteDeleteResponse(true));

        mockMvc.perform(delete("/api/notes/7")
                        .with(authentication(authentication))
                        .param("version", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.deleted").value(true));

        verify(noteService).delete(9L, 7L, 2);
    }

    @Test
    void listReturns200WithStringIdAndPaging() throws Exception {
        LocalDateTime updatedAt = LocalDateTime.of(2026, 11, 26, 10, 0);
        when(noteService.list(9L, "java", 3L, null, 2, 5)).thenReturn(new NoteListResponse(
                List.of(new NoteSummaryResponse(7L, "hello", 3L, updatedAt, 2)), 11L, 2));

        mockMvc.perform(get("/api/notes")
                        .with(authentication(authentication))
                        .param("keyword", "java")
                        .param("folderId", "3")
                        .param("page", "2")
                        .param("pageSize", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].noteId").value("7"))
                .andExpect(jsonPath("$.data.items[0].title").value("hello"))
                .andExpect(jsonPath("$.data.items[0].folderId").value("3"))
                .andExpect(jsonPath("$.data.items[0].version").value(2))
                .andExpect(jsonPath("$.data.total").value(11))
                .andExpect(jsonPath("$.data.page").value(2));

        verify(noteService).list(9L, "java", 3L, null, 2, 5);
    }

    @Test
    void listDefaultsPageAndPageSize() throws Exception {
        when(noteService.list(9L, null, null, null, 1, 20))
                .thenReturn(new NoteListResponse(List.of(), 0L, 1));

        mockMvc.perform(get("/api/notes")
                        .with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items").isEmpty())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.page").value(1));

        verify(noteService).list(9L, null, null, null, 1, 20);
    }

    @Test
    void listPassesTagIdToService() throws Exception {
        when(noteService.list(9L, null, null, 5L, 1, 20))
                .thenReturn(new NoteListResponse(List.of(), 0L, 1));

        mockMvc.perform(get("/api/notes")
                        .with(authentication(authentication))
                        .param("tagId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.total").value(0));

        verify(noteService).list(9L, null, null, 5L, 1, 20);
    }

    @Test
    void missingPrincipalReturns401() throws Exception {
        TestSecurityContextHolder.clearContext();

        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(noteService);
    }
}
