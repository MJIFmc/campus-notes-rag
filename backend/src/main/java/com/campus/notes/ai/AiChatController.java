package com.campus.notes.ai;

import com.campus.notes.ai.dto.AiChatRequest;
import com.campus.notes.ai.dto.AiChatResponse;
import com.campus.notes.ai.dto.AiSettingsResponse;
import com.campus.notes.auth.AuthUser;
import com.campus.notes.common.ApiResponse;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private final AiChatService aiChatService;

    public AiChatController(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    @PostMapping("/chat")
    public ApiResponse<AiChatResponse> chat(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody AiChatRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        return ApiResponse.ok(aiChatService.ask(
                currentUserId(authUser), request.question(), request.topK()));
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
