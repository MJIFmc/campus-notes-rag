package com.campus.notes.file;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.common.GlobalExceptionHandler;
import com.campus.notes.file.dto.FileDeleteResponse;
import com.campus.notes.file.dto.FileDownload;
import com.campus.notes.file.dto.FileResponse;

@WebMvcTest(FileController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class FileControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    FileStorageService fileStorageService;

    private Authentication authentication;

    @BeforeEach
    void setUpSecurityContext() {
        authentication = new UsernamePasswordAuthenticationToken(
                new AuthUser(9L, "alice", "STUDENT"), null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        TestSecurityContextHolder.setAuthentication(authentication);
    }

    @AfterEach
    void clearSecurityContext() {
        TestSecurityContextHolder.clearContext();
    }

    @Test
    void listReturnsItemsWithStringFileId() throws Exception {
        when(fileStorageService.list(9L)).thenReturn(List.of(new FileResponse(
                12L, "notes.txt", "text/plain", 7L, LocalDateTime.of(2026, 11, 30, 10, 0))));

        mockMvc.perform(get("/api/files").with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.items[0].fileId").value("12"))
                .andExpect(jsonPath("$.data.items[0].name").value("notes.txt"))
                .andExpect(jsonPath("$.data.items[0].size").value(7));
    }

    @Test
    void uploadReturnsCreatedMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "content".getBytes(StandardCharsets.UTF_8));
        when(fileStorageService.upload(eq(9L), any(MultipartFile.class)))
                .thenReturn(new FileResponse(12L, "notes.txt", "text/plain", 7L, LocalDateTime.now()));

        mockMvc.perform(multipart("/api/files").file(file).with(authentication(authentication)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fileId").value("12"))
                .andExpect(jsonPath("$.data.name").value("notes.txt"));
    }

    @Test
    void downloadReturnsAttachmentWithUtf8Filename() throws Exception {
        ByteArrayResource resource = new ByteArrayResource("content".getBytes(StandardCharsets.UTF_8));
        when(fileStorageService.download(9L, 12L)).thenReturn(new FileDownload(
                resource, "课程 笔记.txt", "text/plain", 7L));

        mockMvc.perform(get("/api/files/12/download").with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/plain"))
                .andExpect(header().longValue(HttpHeaders.CONTENT_LENGTH, 7L))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("filename*=UTF-8''")))
                .andExpect(content().bytes(resource.getByteArray()));
    }

    @Test
    void deleteReturnsDeletedFlag() throws Exception {
        when(fileStorageService.delete(9L, 12L)).thenReturn(new FileDeleteResponse(true));

        mockMvc.perform(delete("/api/files/12").with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(true));
    }

    @Test
    void foreignFileReturns404() throws Exception {
        when(fileStorageService.download(9L, 99L))
                .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));

        mockMvc.perform(get("/api/files/99/download").with(authentication(authentication)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }
}
