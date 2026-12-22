/**
 * 文件作用：对在线保存的 AI API Key 做 AES-256-GCM 加解密，数据库只存密文。
 * 所属层次：安全组件（AI 配置）
 * 代码逻辑：
 * 1. 构造时把外部密钥材料（AI_SETTINGS_ENCRYPTION_KEY，未配置时回退 JWT_SECRET）经 SHA-256 派生为 256 位密钥。
 * 2. encrypt 生成随机 12 字节 IV，输出 "v1:" + Base64(IV || ciphertext || GCM tag)；空值返回 null。
 * 3. decrypt 校验前缀并拆出 IV，认证标签校验失败或密文损坏时抛异常（不携带任何密文内容）。
 * 4. 每次加密使用新 IV，同一明文产生不同密文；密钥更换后旧密文无法解密，由上层回退到环境变量配置。
 */
package com.campus.notes.ai;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class AiSettingsCipher {

    static final String PREFIX = "v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public AiSettingsCipher(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("AI settings encryption secret must not be blank");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] derived = digest.digest(("campus-notes-ai-settings-v1:" + secret.trim())
                    .getBytes(StandardCharsets.UTF_8));
            this.key = new SecretKeySpec(derived, "AES");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isBlank()) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[IV_BYTES + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, IV_BYTES);
            System.arraycopy(encrypted, 0, combined, IV_BYTES, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AI settings key encryption failed", e);
        }
    }

    public String decrypt(String stored) {
        if (stored == null || stored.isBlank()) {
            return null;
        }
        if (!stored.startsWith(PREFIX)) {
            throw new IllegalStateException("AI settings ciphertext has an unsupported format");
        }
        byte[] combined;
        try {
            combined = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("AI settings ciphertext is not valid Base64", e);
        }
        if (combined.length <= IV_BYTES) {
            throw new IllegalStateException("AI settings ciphertext is truncated");
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key,
                    new GCMParameterSpec(TAG_BITS, Arrays.copyOfRange(combined, 0, IV_BYTES)));
            byte[] plain = cipher.doFinal(Arrays.copyOfRange(combined, IV_BYTES, combined.length));
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AI settings key decryption failed", e);
        }
    }
}
