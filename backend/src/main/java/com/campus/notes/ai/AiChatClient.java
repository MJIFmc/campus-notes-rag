/**
 * 文件作用：定义 AI 对话能力的统一接口，屏蔽具体大模型厂商的调用细节
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. 声明唯一方法 chat(systemPrompt, userPrompt)，由调用方传入系统提示词与用户提示词，返回模型生成的回答文本。
 * 2. 作为 AiChatService 的依赖抽象，具体实现由 OpenAiCompatibleChatClient 提供，便于替换或扩展不同模型供应商。
 */
package com.campus.notes.ai;

public interface AiChatClient {

    String chat(String systemPrompt, String userPrompt);
}
