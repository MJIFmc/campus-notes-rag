/**
 * 文件作用：用 Spring RestClient 实现 OpenAI 兼容协议的大模型对话调用，作为 AiChatClient 的具体实现
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. 构造时用 SimpleClientHttpRequestFactory 设置 10 秒连接超时与 properties.timeoutSeconds 读超时，并以 baseUrl 构建 RestClient。
 * 2. chat 先解析 effectiveApiKey，缺失时抛 INTERNAL_ERROR 提示配置 AI_API_KEY，然后组装 system/user 两条消息、temperature=0.2 与 max_tokens 请求体。
 * 3. 以 Bearer 认证 POST /chat/completions；401/403、429 与其它 HTTP 状态分别转换为可读中文错误，网络异常统一降级为「AI 服务请求失败」。
 * 4. 对响应做 null 与 choices/message 分层校验，非法响应抛 INTERNAL_ERROR，正常则返回首条 choice 的 content。
 * 5. 内部用 ChatRequest/ChatMessage/ChatResponse/Choice 等私有 record 映射请求与响应 JSON。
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

    private final RestClient restClient;
    private final AiProperties properties;

    public OpenAiCompatibleChatClient(RestClient.Builder restClientBuilder,
                                      AiProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(Duration.ofSeconds(Math.max(1, properties.getTimeoutSeconds())));
        this.restClient = restClientBuilder
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
        this.properties = properties;
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        String apiKey = properties.effectiveApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "AI 服务未配置，请在服务端环境变量中配置 AI_API_KEY");
        }

        ChatRequest request = new ChatRequest(
                properties.getModel(),
                List.of(new ChatMessage("system", systemPrompt),
                        new ChatMessage("user", userPrompt)),
                TEMPERATURE,
                properties.getMaxTokens());
        ChatResponse response;
        try {
            response = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim())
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
