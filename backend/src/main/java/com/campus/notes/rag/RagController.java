package com.campus.notes.rag;

import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.rag.dto.RagReindexResponse;
import com.campus.notes.rag.dto.RagSearchResponse;
import com.campus.notes.rag.dto.RagSettingsResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagSearchService ragSearchService;

    public RagController(RagSearchService ragSearchService) {
        this.ragSearchService = ragSearchService;
    }

    @GetMapping("/search")
    public ApiResponse<RagSearchResponse> search(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestParam("query") String query,
            @RequestParam(name = "topK", defaultValue = "5") int topK) {
        return ApiResponse.ok(ragSearchService.search(currentUserId(authUser), query, topK));
    }

    @GetMapping("/settings")
    public ApiResponse<RagSettingsResponse> settings(
            @AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.ok(ragSearchService.settings(currentUserId(authUser)));
    }

    @PostMapping("/reindex")
    public ApiResponse<RagReindexResponse> reindex(
            @AuthenticationPrincipal AuthUser authUser) {
        return ApiResponse.ok(ragSearchService.reindex(currentUserId(authUser)));
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
