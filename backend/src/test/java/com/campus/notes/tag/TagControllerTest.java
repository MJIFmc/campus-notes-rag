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
