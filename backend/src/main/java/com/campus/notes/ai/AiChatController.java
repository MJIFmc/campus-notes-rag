/**
 * 文件作用：暴露 AI 问答与服务配置查询的 HTTP 接口，并负责登录校验、用户级限流与并发控制
 * 所属层次：接口层（Controller）
 * 代码逻辑：
 * 1. POST /api/ai/chat：先校验请求体非空并取出登录用户，再按 userId 调用 RateLimitService 做 AI_CHAT 维度限流，超限返回 TOO_MANY_REQUESTS。
 * 2. 用容量为 2 的 Semaphore（chatSlots）限制并发请求，tryAcquire 失败立即返回「服务繁忙」，成功后在 finally 中必定 release 归还许可。
 * 3. 通过后调用 AiChatService.ask(userId, question, topK)，结果用 ApiResponse.ok 包装返回。
 * 4. GET /api/ai/settings 先做 currentUserId 登录校验，再返回模型配置与「是否已配置密钥」，不回传密钥本身。
 * 5. currentUserId 对未认证用户抛 UNAUTHORIZED，统一作为用户隔离与鉴权入口。
 */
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

    // 并发请求控制
    private static final int MAX_CONCURRENT_REQUESTS = 2;

    // 创建给构造器使用的空位
    private final AiChatService aiChatService;
    private final RateLimitService rateLimitService;

    // 进行构造器注入
    public AiChatController(AiChatService aiChatService, RateLimitService rateLimitService) {
        this.aiChatService = aiChatService;
        this.rateLimitService = rateLimitService;
    }

    //计数器+获取释放协议。并且包装了原子操作
    //semaphore是一个Java提供的类，作用是限制同一时刻最多有多少个线程能进入某段代码
    private final Semaphore chatSlots = new Semaphore(MAX_CONCURRENT_REQUESTS);

    //入场校验
    @PostMapping("/chat")
    public ApiResponse<AiChatResponse> chat(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @RequestBody AiChatRequest request) {
        // 请求体不能为空
        if (request == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        // 登录校验
        Long userId = currentUserId(authUser);
        // 限流
        if (!rateLimitService.tryAcquire(userId, RateLimitService.Action.AI_CHAT)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS,
                    "AI 问答请求过于频繁，请稍后再试");
        }
        if (!chatSlots.tryAcquire()) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS,
                    "AI 服务当前繁忙，请稍后再试");
        }

        //调用业务层处理问题并归还许可
        try {
            return ApiResponse.ok(aiChatService.ask(userId, request.question(), request.topK()));
        } finally {
            // 线程释放
            chatSlots.release();
        }
    }

    //配置查询入口
    @GetMapping("/settings")
    public ApiResponse<AiSettingsResponse> settings(
            //Spring Security 提供的注解，用来从当前安全上下文（SecurityContext）中提取已认证登录的用户对象 AuthUser
            @AuthenticationPrincipal AuthUser authUser) {
        
        currentUserId(authUser);//底部定义的登录校验
        return ApiResponse.ok(aiChatService.settings());
    }

    private static Long currentUserId(AuthUser authUser) {
        if (authUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return authUser.userId();
    }
}
