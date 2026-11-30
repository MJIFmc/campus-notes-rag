package com.campus.notes.file;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.file.dto.FileDeleteResponse;
import com.campus.notes.file.dto.FileDownload;
import com.campus.notes.file.dto.FileListResponse;
import com.campus.notes.file.dto.FileResponse;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    public ApiResponse<FileListResponse> list(@AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.ok(new FileListResponse(
                fileStorageService.list(currentUserId(authUser))));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<FileResponse>> upload(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestParam(name = "file", required = false) MultipartFile file) {
        FileResponse response = fileStorageService.upload(currentUserId(authUser), file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping("/{fileId}/download")
    public ResponseEntity<Resource> download(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable("fileId") Long fileId) {
        FileDownload download = fileStorageService.download(currentUserId(authUser), fileId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.originalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(parseMediaType(download.contentType()))
                .contentLength(download.contentLength())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.resource());
    }

    @DeleteMapping("/{fileId}")
    public ApiResponse<FileDeleteResponse> delete(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable("fileId") Long fileId) {
        return ApiResponse.ok(fileStorageService.delete(currentUserId(authUser), fileId));
    }

    private static MediaType parseMediaType(String value) {
        try {
            return MediaType.parseMediaType(value);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
