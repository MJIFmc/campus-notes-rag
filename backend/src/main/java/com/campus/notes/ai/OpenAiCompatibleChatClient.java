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
