/**
 * 文件作用：启用 AI 模块的配置属性绑定，并创建在线配置加密组件 AiSettingsCipher。
 * 所属层次：配置层（@Configuration）
 * 代码逻辑：
 * 1. 以 @Configuration 声明为 Spring 配置类，交由容器加载管理。
 * 2. 通过 @EnableConfigurationProperties(AiProperties.class) 注册 AiProperties，使其按 ai 前缀绑定外部配置。
 * 3. aiSettingsCipher() 优先使用 AI_SETTINGS_ENCRYPTION_KEY，未配置时回退 JWT_SECRET；两者都为空则启动失败。
 */
package com.campus.notes.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {

    @Bean
    AiSettingsCipher aiSettingsCipher(AiProperties properties,
                                      @Value("${jwt.secret:}") String jwtSecret) {
        String configured = properties.getSettingsEncryptionKey();
        String material = configured == null || configured.isBlank()
                ? jwtSecret
                : configured.trim();
        if (material == null || material.isBlank()) {
            throw new IllegalStateException(
                    "AI 设置加密密钥未配置：请设置 AI_SETTINGS_ENCRYPTION_KEY 或 JWT_SECRET");
        }
        return new AiSettingsCipher(material);
    }
}
