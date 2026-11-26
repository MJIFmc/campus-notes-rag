package com.campus.notes.folder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.folder.dto.CreateFolderRequest;
import com.campus.notes.folder.dto.FolderListResponse;
import com.campus.notes.folder.dto.FolderResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/folders")
public class FolderController {

    private final FolderService folderService;

    public FolderController(FolderService folderService) {
        this.folderService = folderService;
    }

    @GetMapping
    public ApiResponse<FolderListResponse> list(@AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.ok(new FolderListResponse(folderService.list(currentUserId(authUser))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FolderResponse>> create(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody CreateFolderRequest request) {
        FolderResponse folder = folderService.create(currentUserId(authUser), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(folder));
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
