/**
 * 文件作用：基于 Ollama /api/embed 接口实现 EmbeddingClient，把文本批量转成 float 向量。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. 构造时用 EmbeddingProperties 的 baseUrl 建 RestClient，连接超时 10 秒、读超时 180 秒（适配本地大模型冷启动）。
 * 2. embed() 空输入直接返回空列表，否则把输入按 MAX_BATCH_SIZE=8 分批 POST /api/embed，顺序拼接各批结果。
 * 3. 对每批响应校验非空且向量条数与本批文本数一致，否则抛 BusinessException(INTERNAL_ERROR)。
 * 4. toVector() 逐条校验维度必须等于配置 dimension、每个分量必须是有限数值，再转 float[]，异常统一转为业务异常而非静默降级。
 * 5. 捕获 RestClientException 并包装成带服务地址提示的业务异常，便于排查 Ollama 未启动的问题。
 */
package com.campus.notes.rag;

import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class OllamaEmbeddingClient implements EmbeddingClient {

    private static final int MAX_BATCH_SIZE = 8;
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(180);

    private final RestClient restClient;
    private final EmbeddingProperties properties;

    public OllamaEmbeddingClient(RestClient.Builder restClientBuilder,
                                 EmbeddingProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = restClientBuilder
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
        this.properties = properties;
    }

    @Override
    public List<float[]> embed(List<String> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        List<float[]> embeddings = new ArrayList<>(inputs.size());
        for (int start = 0; start < inputs.size(); start += MAX_BATCH_SIZE) {
            int end = Math.min(start + MAX_BATCH_SIZE, inputs.size());
            List<String> batch = inputs.subList(start, end);
            EmbedResponse response;
            try {
                response = restClient.post()
                        .uri("/api/embed")
                        .body(new EmbedRequest(properties.getModel(), batch))
                        .retrieve()
                        .body(EmbedResponse.class);
            } catch (RestClientException ex) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "Ollama embedding 请求失败，请确认服务地址：" + properties.getBaseUrl());
            }
            if (response == null || response.embeddings() == null
                    || response.embeddings().size() != batch.size()) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "Ollama 返回的向量数量不合法");
            }
            for (List<Double> vector : response.embeddings()) {
                embeddings.add(toVector(vector));
            }
        }
        return embeddings;
    }

    private float[] toVector(List<Double> values) {
        if (values == null || values.size() != properties.getDimension()) {
            int actual = values == null ? 0 : values.size();
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "Ollama 向量维度不匹配：期望 " + properties.getDimension()
                            + "，实际 " + actual);
        }
        float[] vector = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            Double value = values.get(i);
            if (value == null || !Double.isFinite(value)) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "Ollama 返回了非数字向量值");
            }
            vector[i] = value.floatValue();
        }
        return vector;
    }

    private record EmbedRequest(String model, List<String> input) {
    }

    private record EmbedResponse(List<List<Double>> embeddings) {
    }
}
