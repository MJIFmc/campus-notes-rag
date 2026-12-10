/**
 * 文件作用：语义检索接口的响应体，聚合一次查询命中的全部片段结果。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 持有 List<RagSearchResultResponse>，由 RagSearchService.search 按余弦相似度降序、截取 topK 后填充。
 * 2. 用户无已索引笔记、无分块或向量为空时统一返回空列表，不抛异常，前端按无结果处理。
 * 3. 被 AiChatService 消费：直接读取 results 拼装 RAG 提示词上下文。
 */
package com.campus.notes.rag.dto;

import java.util.List;

public record RagSearchResponse(List<RagSearchResultResponse> results) {
}
