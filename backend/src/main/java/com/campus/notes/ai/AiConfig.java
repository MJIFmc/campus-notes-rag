/**
 * 文件作用：启用 AI 模块的配置属性绑定，使 AiProperties 中的 ai.* 配置项可被容器注入使用
 * 所属层次：配置层（@Configuration）
 * 代码逻辑：
 * 1. 以 @Configuration 声明为 Spring 配置类，交由容器加载管理。
 * 2. 通过 @EnableConfigurationProperties(AiProperties.class) 注册 AiProperties，使其按 ai 前缀绑定外部配置。
 * 3. 类内无业务方法，仅承担配置装配与注册职责。
 */
package com.campus.notes.ai;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {
}
