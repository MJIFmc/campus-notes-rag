/**
 * 文件作用：笔记 REST 接口，对外提供笔记的增删改查与分页检索端点
 * 所属层次：接口层（Controller）
 * 代码逻辑：
 * 1. 类级 @RequestMapping("/api/notes") 定义统一前缀，各方法用 @AuthenticationPrincipal 注入 AuthUser。
 * 2. currentUserId 统一做登录校验，AuthUser 为空时抛 BusinessException(UNAUTHORIZED)，实现用户隔离。
 * 3. create 用 @Valid 校验请求体，先按用户做 NOTE_CREATE 限流（每分钟 60 次，超限 429），再以 201 Created 返回；update 携带 version 交给 Service 做乐观锁校验。
 * 4. delete 在入口处先校验 version >= 1，非法时直接返回 PARAM_INVALID，避免无效的下游查询。
 * 5. list 把 keyword、folderId、tagId、page、pageSize 原样透传给 NoteService.list 完成过滤与分页。
 */
package com.campus.notes.note;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.common.RateLimitService;
import com.campus.notes.common.RateLimitService.Action;
import com.campus.notes.note.dto.CreateNoteRequest;
import com.campus.notes.note.dto.NoteDeleteResponse;
import com.campus.notes.note.dto.NoteDetailResponse;
import com.campus.notes.note.dto.NoteListResponse;
import com.campus.notes.note.dto.NoteSaveResponse;
import com.campus.notes.note.dto.UpdateNoteRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;
    private final RateLimitService rateLimitService;

    public NoteController(NoteService noteService, RateLimitService rateLimitService) {
        this.noteService = noteService;
        this.rateLimitService = rateLimitService;
    }

    @GetMapping
    public ApiResponse<NoteListResponse> list(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "folderId", required = false) Long folderId,
            @RequestParam(name = "tagId", required = false) Long tagId,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "pageSize", defaultValue = "20") int pageSize) {
        return ApiResponse.ok(noteService.list(
                currentUserId(authUser), keyword, folderId, tagId, page, pageSize));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<NoteSaveResponse>> create(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody CreateNoteRequest request) {
        Long userId = currentUserId(authUser);
        if (!rateLimitService.tryAcquire(userId, Action.NOTE_CREATE)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "创建笔记过于频繁，请稍后再试");
        }
        NoteSaveResponse note = noteService.create(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(note));
    }

    @PutMapping("/{noteId}")
    public ApiResponse<NoteSaveResponse> update(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable("noteId") Long noteId,
            @Valid @RequestBody UpdateNoteRequest request) {
        return ApiResponse.ok(noteService.update(currentUserId(authUser), noteId, request));
    }

    @GetMapping("/{noteId}")
    public ApiResponse<NoteDetailResponse> get(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable("noteId") Long noteId) {
        return ApiResponse.ok(noteService.get(currentUserId(authUser), noteId));
    }

    @DeleteMapping("/{noteId}")
    public ApiResponse<NoteDeleteResponse> delete(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable("noteId") Long noteId,
            @RequestParam(name = "version") int version) {
        Long userId = currentUserId(authUser);
        if (version < 1) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }
        return ApiResponse.ok(noteService.delete(userId, noteId, version));
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
