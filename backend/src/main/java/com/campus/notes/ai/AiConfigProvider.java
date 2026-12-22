/**
 * 文件作用：提供“当前生效 AI 配置”的抽象，解耦 HTTP 客户端与具体配置存储（数据库覆盖 + 环境变量）。
 * 所属层次：业务层（Service 接口）
 * 代码逻辑：
 * 1. 唯一方法 current() 返回一份完整配置快照，调用方每次请求都读取最新值，因此保存设置后无需重启。
 * 2. 生产实现为 AiRuntimeConfigResolver；测试可传入 lambda 或 mock。
 */
package com.campus.notes.ai;

@FunctionalInterface
public interface AiConfigProvider {

    AiRuntimeConfig current();
}
