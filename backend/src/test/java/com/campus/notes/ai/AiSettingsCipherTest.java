/**
 * 文件作用：验证 AI API Key 的 AES-GCM 加解密：往返一致、随机 IV、错误密钥与篡改密文被拒绝。
 * 所属层次：测试层（JUnit 测试）
 */
package com.campus.notes.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AiSettingsCipherTest {

    private final AiSettingsCipher cipher = new AiSettingsCipher("unit-test-secret-value");

    @Test
    void roundTripsPlaintextWithVersionPrefix() {
        String encrypted = cipher.encrypt("sk-test-secret-123456");

        assertThat(encrypted).startsWith("v1:").doesNotContain("sk-test-secret-123456");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("sk-test-secret-123456");
    }

    @Test
    void usesRandomIvSoSamePlaintextProducesDifferentCiphertext() {
        String first = cipher.encrypt("same-key");
        String second = cipher.encrypt("same-key");

        assertThat(first).isNotEqualTo(second);
        assertThat(cipher.decrypt(first)).isEqualTo("same-key");
        assertThat(cipher.decrypt(second)).isEqualTo("same-key");
    }

    @Test
    void blankValuesMapToNullOrPassThrough() {
        assertThat(cipher.encrypt(null)).isNull();
        assertThat(cipher.encrypt("   ")).isNull();
        assertThat(cipher.decrypt(null)).isNull();
        assertThat(cipher.decrypt(" ")).isNull();
    }

    @Test
    void wrongSecretCannotDecrypt() {
        String encrypted = cipher.encrypt("sk-test-secret");
        AiSettingsCipher other = new AiSettingsCipher("another-secret-value");

        assertThatThrownBy(() -> other.decrypt(encrypted))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tamperedOrMalformedCiphertextIsRejected() {
        String encrypted = cipher.encrypt("sk-test-secret");
        String tampered = encrypted.substring(0, encrypted.length() - 2)
                + (encrypted.endsWith("AA") ? "BB" : "AA");

        assertThatThrownBy(() -> cipher.decrypt(tampered))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cipher.decrypt("v2:abc"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cipher.decrypt("v1:not-base64!!"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new AiSettingsCipher(" ")).isInstanceOf(IllegalArgumentException.class);
    }
}
