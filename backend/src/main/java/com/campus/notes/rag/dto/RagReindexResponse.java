/**
 * 文件作用：RAG 重建索引接口的响应体，只携带本次进入待索引队列的笔记数量。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 仅有一个 int 字段 queued，表示 RagSearchService.reindex 中被置为 PENDING 的笔记条数。
 * 2. 由 RagController 的 reindex 接口包进 ApiResponse 返回前端，记录实际任务规模。
 * 3. 当前用户没有可用笔记时不发事件，直接以 queued = 0 返回，跳过无意义的排队。
 */
package com.campus.notes.rag.dto;

public record RagReindexResponse(int queued) {
}
