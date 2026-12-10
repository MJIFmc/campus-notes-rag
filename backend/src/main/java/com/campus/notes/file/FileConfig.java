/**
 * 文件作用：文件模块的配置装配类，负责把 FileStorageProperties 注册为可注入的配置 Bean。
 * 所属层次：配置层（@Configuration/@ConfigurationProperties）
 * 代码逻辑：
 * 1. 使用 @Configuration 声明为配置类，由 Spring 容器在启动时加载。
 * 2. 通过 @EnableConfigurationProperties(FileStorageProperties.class) 显式启用属性绑定，使 file.* 配置项落到该类型实例。
 * 3. 该 Bean 随后被 FileStorageService 构造函数注入，用于读取上传目录、单文件大小、文件数量与总容量等限额。
 */
package com.campus.notes.file;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(FileStorageProperties.class)
public class FileConfig {
}
