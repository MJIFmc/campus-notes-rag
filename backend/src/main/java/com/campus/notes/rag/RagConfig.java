/**
 * 文件作用：RAG 模块的配置类，开启异步执行并注册索引专用的线程池与配置属性 Bean。
 * 所属层次：配置层（@Configuration/@ConfigurationProperties）
 * 代码逻辑：
 * 1. @EnableAsync 使 @Async 生效，@EnableConfigurationProperties(EmbeddingProperties.class) 把 embedding.* 配置注册为可注入 Bean。
 * 2. indexExecutor：核心 2、最大 4、队列 100、线程名前缀 note-index-，承载单篇笔记的常规索引任务。
 * 3. reindexExecutor：核心与最大均为 1、队列 1000、线程名前缀 note-reindex-，用单线程串行化全量重建，防止多用户同时重建打爆向量服务。
 * 4. 两个 Bean 都显式 initialize() 后返回，供 NoteIndexListener 的 @Async 按名称选用。
 */
package com.campus.notes.rag;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
@EnableConfigurationProperties(EmbeddingProperties.class)
public class RagConfig {

    @Bean(name = "indexExecutor")
    ThreadPoolTaskExecutor indexExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("note-index-");
        executor.initialize();
        return executor;
    }

    @Bean(name = "reindexExecutor")
    ThreadPoolTaskExecutor reindexExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("note-reindex-");
        executor.initialize();
        return executor;
    }
}
