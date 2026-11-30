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
