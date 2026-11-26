package com.campus.notes.folder;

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
import com.campus.notes.folder.dto.FolderResponse;

@WebMvcTest(FolderController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class FolderControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    FolderService folderService;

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
    void createReturns201AndStringFolderId() throws Exception {
        when(folderService.create(eq(9L), any()))
                .thenReturn(new FolderResponse(3L, null, "root"));

        mockMvc.perform(post("/api/folders")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"root\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.folderId").value("3"))
                .andExpect(jsonPath("$.data.parentId").doesNotExist())
                .andExpect(jsonPath("$.data.name").value("root"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void createChildReturnsStringParentId() throws Exception {
        when(folderService.create(eq(9L), any()))
                .thenReturn(new FolderResponse(3L, 1L, "child"));

        mockMvc.perform(post("/api/folders")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"child\",\"parentId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.folderId").value("3"))
                .andExpect(jsonPath("$.data.parentId").value("1"));
    }

    @Test
    void blankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/folders")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PARAM_INVALID"));
    }

    @Test
    void foreignParentReturns404() throws Exception {
        when(folderService.create(eq(9L), any()))
                .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        mockMvc.perform(post("/api/folders")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"child\",\"parentId\":99}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void duplicateNameReturns409() throws Exception {
        when(folderService.create(eq(9L), any()))
                .thenThrow(new BusinessException(ErrorCode.NAME_CONFLICT));

        mockMvc.perform(post("/api/folders")
                        .with(authentication(authentication))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"root\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NAME_CONFLICT"));
    }

    @Test
    void listReturns200WithItems() throws Exception {
        when(folderService.list(9L)).thenReturn(List.of(
                new FolderResponse(3L, null, "root"),
                new FolderResponse(4L, 3L, "child")));

        mockMvc.perform(get("/api/folders")
                        .with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].folderId").value("3"))
                .andExpect(jsonPath("$.data.items[0].parentId").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].name").value("root"))
                .andExpect(jsonPath("$.data.items[1].folderId").value("4"))
                .andExpect(jsonPath("$.data.items[1].parentId").value("3"));

        verify(folderService).list(9L);
    }
}
