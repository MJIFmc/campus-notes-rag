/**
 * 文件作用：绑定 application 配置中 embedding.* 前缀的参数，为向量化客户端与索引逻辑提供统一的模型、地址、维度配置。
 * 所属层次：配置层（@ConfigurationProperties）
 * 代码逻辑：
 * 1. 以 @ConfigurationProperties(prefix = "embedding") 声明，由 RagConfig 的 @EnableConfigurationProperties 注册为 Bean。
 * 2. 默认值：provider=local、baseUrl=http://localhost:11434、model=qwen3-embedding:4b、dimension=2560。
 * 3. 提供四个字段的 getter/setter，供 OllamaEmbeddingClient 拼接请求与设置超时、供 NoteIndexService 校验向量维度并落库 embeddingModel/embeddingDim。
 */
package com.campus.notes.rag;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "embedding")
public class EmbeddingProperties {

    private String provider = "local";
    private String baseUrl = "http://localhost:11434";
    private String model = "qwen3-embedding:4b";
    private int dimension = 2560;

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getDimension() {
        return dimension;
    }

    public void setDimension(int dimension) {
        this.dimension = dimension;
    }
}
