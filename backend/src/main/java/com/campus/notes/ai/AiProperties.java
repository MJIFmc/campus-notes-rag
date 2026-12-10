/**
 * 文件作用：绑定 ai.* 前缀的 AI 服务配置（供应商、接口地址、模型、超时、Token 上限与各厂商密钥），并解析实际生效的 API Key
 * 所属层次：配置层（@ConfigurationProperties）
 * 代码逻辑：
 * 1. 字段内置默认值：provider=deepseek、baseUrl=https://api.deepseek.com、model=deepseek-chat、timeoutSeconds=120、maxTokens=1024。
 * 2. 通过标准 getter/setter 让 Spring Boot 按 ai.* 外部配置覆盖默认值。
 * 3. effectiveApiKey 优先返回通用 apiKey；通用 key 为空时按 provider 选择 glmApiKey 或 deepseekApiKey，未知供应商返回空串。
 * 4. nonBlankKey 统一做 null/空白判断并 trim，防止配置了空串被误判为「已配置密钥」。
 */
package com.campus.notes.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private String provider = "deepseek";
    private String baseUrl = "https://api.deepseek.com";
    private String model = "deepseek-chat";
    private String apiKey = "";
    private String deepseekApiKey = "";
    private String glmApiKey = "";
    private int timeoutSeconds = 120;
    private int maxTokens = 1024;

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

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getDeepseekApiKey() {
        return deepseekApiKey;
    }

    public void setDeepseekApiKey(String deepseekApiKey) {
        this.deepseekApiKey = deepseekApiKey;
    }

    public String getGlmApiKey() {
        return glmApiKey;
    }

    public void setGlmApiKey(String glmApiKey) {
        this.glmApiKey = glmApiKey;
    }

    public String effectiveApiKey() {
        String genericKey = nonBlankKey(apiKey);
        if (genericKey != null) {
            return genericKey;
        }
        boolean useGlm = provider != null && "glm".equalsIgnoreCase(provider.trim());
        if (!useGlm && (provider == null || provider.isBlank()
                || !"deepseek".equalsIgnoreCase(provider.trim()))) {
            return "";
        }
        String providerKey = nonBlankKey(useGlm ? glmApiKey : deepseekApiKey);
        return providerKey == null ? "" : providerKey;
    }

    private static String nonBlankKey(String key) {
        return key == null || key.isBlank() ? null : key.trim();
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }
}
