/**
 * 文件作用：AI 问答接口的响应体，返回模型回答正文与本次回答引用的笔记来源列表
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. answer 为模型生成的回答文本，由业务层保证非空白并截断到最大长度。
 * 2. sources 为 AiSourceResponse 列表，与回答中 [1][2] 等引用编号顺序一一对应。
 * 3. 无检索结果时 answer 为固定提示语且 sources 为空列表。
 */
package com.campus.notes.ai.dto;

import java.util.List;

public record AiChatResponse(String answer, List<AiSourceResponse> sources) {
}
