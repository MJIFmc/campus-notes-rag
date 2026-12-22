/**
 * 文件作用：用 Spring RestClient 实现 OpenAI 兼容协议的大模型对话调用，每次调用按当前生效配置构造请求。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. chat(system, user) 从 AiConfigProvider 读取当前生效配置（环境变量 + 在线覆盖），Key 缺失时报错提示在环境变量或设置页配置。
 * 2. 每次请求按配置的 baseUrl 与超时构建 RestClient，支持在线修改设置后无需重启；请求体包含 model、system/user 消息、temperature 与 max_tokens。
 * 3. 以 Bearer 认证 POST /chat/completions；401/403、429 与其它 HTTP 状态分别转换为可读中文错误，网络异常统一降级，不回显上游响应体或 Key。
 * 4. 对响应做 null 与 choices/message 分层校验，非法响应抛 INTERNAL_ERROR，正常则返回首条 choice 的 content。
 * 5. chat(config, ..., maxTokens, timeoutSeconds) 供连接测试使用草稿配置；不写日志、不缓存请求内容。
 */
package com.campus.notes.ai;

import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class OpenAiCompatibleChatClient implements AiChatClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final double TEMPERATURE = 0.2;

    private final AiConfigProvider configProvider;
    private final AiProperties properties;

    public OpenAiCompatibleChatClient(AiConfigProvider configProvider, AiProperties properties) {
        this.configProvider = configProvider;
        this.properties = properties;
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        AiRuntimeConfig config = configProvider.current();
        if (config.apiKey() == null || config.apiKey().isBlank()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "AI 服务未配置，请在服务端环境变量或设置页中配置 API Key");
        }
        return chat(config, systemPrompt, userPrompt, properties.getMaxTokens(),
                properties.getTimeoutSeconds());
    }

    /**
     * 使用显式配置发起一次对话；连接测试会传入草稿配置，避免改动已保存的配置。
     */
    public String chat(AiRuntimeConfig config, String systemPrompt, String userPrompt,
                       int maxTokens, int timeoutSeconds) {
        if (config.apiKey() == null || config.apiKey().isBlank()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "AI 服务未配置，请在服务端环境变量或设置页中配置 API Key");
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(Duration.ofSeconds(Math.max(1, timeoutSeconds)));
        RestClient restClient = RestClient.builder()
                .baseUrl(config.baseUrl())
                .requestFactory(requestFactory)
                .build();

        ChatRequest request = new ChatRequest(
                config.model(),
                List.of(new ChatMessage("system", systemPrompt),
                        new ChatMessage("user", userPrompt)),
                TEMPERATURE,
                maxTokens);
        ChatResponse response;
        try {
            response = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + config.apiKey().trim())
                    .body(request)
                    .retrieve()
                    .body(ChatResponse.class);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 401 || status == 403) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "AI 服务认证失败，请检查 API Key");
            }
            if (status == 429) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "AI 服务请求过于频繁，请稍后重试");
            }
            if (status == 404) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "AI 服务地址或模型不存在（HTTP 404）");
            }
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "AI 服务请求失败（HTTP " + status + "）");
        } catch (RestClientException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "AI 服务请求失败，请稍后重试");
        }

        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().get(0) == null
                || response.choices().get(0).message() == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "AI 服务返回了无效响应，请稍后重试");
        }
        return response.choices().get(0).message().content();
    }

    private record ChatRequest(String model, List<ChatMessage> messages, double temperature,
                               @JsonProperty("max_tokens") int maxTokens) {
    }

    private record ChatMessage(String role, String content) {
    }

    private record ChatResponse(List<Choice> choices) {
    }

    private record Choice(ChatMessage message) {
    }
}
