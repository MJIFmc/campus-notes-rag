/**
 * 文件作用：向 Spring 容器注册密码编码器，为注册与登录流程提供统一的密码哈希与比对能力
 * 所属层次：配置层（@Configuration/@ConfigurationProperties）
 * 代码逻辑：
 * 1. 类上标注 @Configuration，使该类的 @Bean 方法在启动时被容器解析并注册为单例组件。
 * 2. passwordEncoder() 返回 BCryptPasswordEncoder 实例，业务层通过注入 PasswordEncoder 接口使用，不直接依赖具体实现。
 * 3. 选用 BCrypt 自适应慢哈希并自带随机盐，同一明文每次加密结果不同，校验时必须用 matches() 而非字符串相等比较。
 */
package com.campus.notes.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
