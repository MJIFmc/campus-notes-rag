/**
 * 文件作用：标签模块的 REST 接口入口，对外提供当前用户标签列表查询与标签创建能力
 * 所属层次：接口层（Controller）
 * 代码逻辑：
 * 1. 类上 @RestController + @RequestMapping("/api/tags") 注册为标签接口，构造器注入 TagService。
 * 2. GET /api/tags 从 @AuthenticationPrincipal 取登录用户，调用 tagService.list 查询后包装成 TagListResponse 返回。
 * 3. POST /api/tags 用 @Valid 校验 CreateTagRequest，调用 tagService.create 创建标签，成功时以 201 CREATED 状态码返回 TagResponse。
 * 4. 私有方法 currentUserId 统一做登录校验，authUser 为 null 时抛 BusinessException(UNAUTHORIZED)，保证所有接口都基于当前用户做数据隔离。
 */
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
