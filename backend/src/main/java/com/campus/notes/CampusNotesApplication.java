/**
 * 文件作用：CampusNotes 后端服务的 Spring Boot 启动入口，负责引导应用容器启动。
 * 所属层次：启动类
 * 代码逻辑：
 * 1. main 方法调用 SpringApplication.run 加载 CampusNotesApplication，完成自动配置、组件扫描与内嵌容器启动。
 * 2. @SpringBootApplication 开启自动配置并扫描 com.campus.notes 包下的 Controller、Service、Mapper、配置类等 Bean。
 * 3. exclude = UserDetailsServiceAutoConfiguration.class 关闭 Spring Security 默认的内存用户自动配置，避免与本项目基于 JWT 的自定义认证冲突。
 * 4. 启动时按需加载各配置类（SecurityConfig、MybatisPlusConfig、FileConfig、AiConfig、RagConfig 等）装配安全过滤链、分页插件、文件存储与 AI/RAG 相关 Bean。
 */
package com.campus.notes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class CampusNotesApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusNotesApplication.class, args);
    }
}