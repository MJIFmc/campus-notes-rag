package com.campus.notes.tag;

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
import com.campus.notes.tag.dto.CreateTagRequest;
import com.campus.notes.tag.dto.TagListResponse;
import com.campus.notes.tag.dto.TagResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public ApiResponse<TagListResponse> list(@AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.ok(new TagListResponse(tagService.list(currentUserId(authUser))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TagResponse>> create(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody CreateTagRequest request) {
        TagResponse tag = tagService.create(currentUserId(authUser), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(tag));
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
