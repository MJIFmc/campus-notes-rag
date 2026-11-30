package com.campus.notes.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AiPropertiesTest {

    @Test
    void nonBlankGenericKeyHasHighestPrecedence() {
        AiProperties properties = new AiProperties();
        properties.setProvider("glm");
        properties.setApiKey("  generic-test-key  ");
        properties.setDeepseekApiKey("deepseek-test-key");
        properties.setGlmApiKey("glm-test-key");

        assertThat(properties.effectiveApiKey()).isEqualTo("generic-test-key");
    }

    @Test
    void selectedProviderKeyIsUsed() {
        AiProperties properties = new AiProperties();
        properties.setApiKey(null);
        properties.setDeepseekApiKey("deepseek-test-key");
        properties.setGlmApiKey("glm-test-key");

        properties.setProvider(" GLM ");
        assertThat(properties.effectiveApiKey()).isEqualTo("glm-test-key");

        properties.setProvider("deepseek");
        assertThat(properties.effectiveApiKey()).isEqualTo("deepseek-test-key");
    }

    @Test
    void neverFallsBackToTheOtherProvidersKey() {
        AiProperties properties = new AiProperties();
        properties.setApiKey(" ");
        properties.setGlmApiKey("glm-test-key");
        properties.setDeepseekApiKey("");

        properties.setProvider("deepseek");
        assertThat(properties.effectiveApiKey()).isEmpty();

        properties.setProvider("glm");
        properties.setDeepseekApiKey("deepseek-test-key");
        properties.setGlmApiKey(null);
        assertThat(properties.effectiveApiKey()).isEmpty();
    }

    @Test
    void allBlankKeysMeanUnconfigured() {
        AiProperties properties = new AiProperties();
        properties.setApiKey(" ");
        properties.setDeepseekApiKey(null);
        properties.setGlmApiKey(" ");

        assertThat(properties.effectiveApiKey()).isEmpty();
        assertThat(properties.getMaxTokens()).isEqualTo(1024);
    }
}
