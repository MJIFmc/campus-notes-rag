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
    void blankDeepSeekKeyDoesNotShadowGlmFallback() {
        AiProperties properties = new AiProperties();
        properties.setProvider("deepseek");
        properties.setApiKey(" ");
        properties.setDeepseekApiKey("");
        properties.setGlmApiKey("  glm-test-key  ");

        assertThat(properties.effectiveApiKey()).isEqualTo("glm-test-key");
    }

    @Test
    void selectedProviderKeyWinsAndRealDeepSeekPathStillWorks() {
        AiProperties properties = new AiProperties();
        properties.setProvider(" GLM ");
        properties.setApiKey(null);
        properties.setDeepseekApiKey("deepseek-test-key");
        properties.setGlmApiKey("glm-test-key");
        assertThat(properties.effectiveApiKey()).isEqualTo("glm-test-key");

        properties.setProvider("deepseek");
        assertThat(properties.effectiveApiKey()).isEqualTo("deepseek-test-key");

        properties.setDeepseekApiKey(" ");
        assertThat(properties.effectiveApiKey()).isEqualTo("glm-test-key");
    }

    @Test
    void allBlankKeysMeanUnconfigured() {
        AiProperties properties = new AiProperties();
        properties.setApiKey(" ");
        properties.setDeepseekApiKey(null);
        properties.setGlmApiKey(" ");

        assertThat(properties.effectiveApiKey()).isEmpty();
    }
}
