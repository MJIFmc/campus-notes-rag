package com.campus.notes.rag;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.common.RateLimitService;
import com.campus.notes.rag.dto.RagReindexResponse;
import com.campus.notes.rag.dto.RagSearchResponse;
import com.campus.notes.rag.dto.RagSettingsResponse;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagSearchService ragSearchService;
    private final RateLimitService rateLimitService;

    public RagController(RagSearchService ragSearchService, RateLimitService rateLimitService) {
        this.ragSearchService = ragSearchService;
        this.rateLimitService = rateLimitService;
    }

    @GetMapping("/search")
    public ApiResponse<RagSearchResponse> search(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestParam("query") String query,
            @RequestParam(name = "topK", defaultValue = "5") int topK) {
        Long userId = currentUserId(authUser);
        if (!rateLimitService.tryAcquire(userId, RateLimitService.Action.RAG_SEARCH)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS,
                    "检索请求过于频繁，请稍后再试");
        }
        return ApiResponse.ok(ragSearchService.search(userId, query, topK));
    }

    @GetMapping("/settings")
    public ApiResponse<RagSettingsResponse> settings(
            @AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.ok(ragSearchService.settings(currentUserId(authUser)));
    }

    @PostMapping("/reindex")
    public ApiResponse<RagReindexResponse> reindex(
            @AuthenticationPrincipal AuthUser authUser) {
        Long userId = currentUserId(authUser);
        if (!rateLimitService.tryAcquire(userId, RateLimitService.Action.RAG_REINDEX)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS,
                    "重建索引过于频繁，请 5 分钟后再试");
        }
        return ApiResponse.ok(ragSearchService.reindex(userId));
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
