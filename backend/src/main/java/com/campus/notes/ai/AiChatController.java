package com.campus.notes.ai;

import java.util.concurrent.Semaphore;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campus.notes.ai.dto.AiChatRequest;
import com.campus.notes.ai.dto.AiChatResponse;
import com.campus.notes.ai.dto.AiSettingsResponse;
import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.common.RateLimitService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private static final int MAX_CONCURRENT_REQUESTS = 2;

    private final AiChatService aiChatService;
    private final RateLimitService rateLimitService;
    private final Semaphore chatSlots = new Semaphore(MAX_CONCURRENT_REQUESTS);

    public AiChatController(AiChatService aiChatService, RateLimitService rateLimitService) {
        this.aiChatService = aiChatService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/chat")
    public ApiResponse<AiChatResponse> chat(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody AiChatRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        Long userId = currentUserId(authUser);
        if (!rateLimitService.tryAcquire(userId, RateLimitService.Action.AI_CHAT)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS,
                    "AI 问答请求过于频繁，请稍后再试");
        }
        if (!chatSlots.tryAcquire()) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS,
                    "AI 服务当前繁忙，请稍后再试");
        }
        try {
            return ApiResponse.ok(aiChatService.ask(userId, request.question(), request.topK()));
        } finally {
            chatSlots.release();
        }
    }

    @GetMapping("/settings")
    public ApiResponse<AiSettingsResponse> settings(
            @AuthenticationPrincipal AuthUser authUser) {
        currentUserId(authUser);
        return ApiResponse.ok(aiChatService.settings());
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
