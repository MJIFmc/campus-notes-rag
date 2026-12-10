/**
 * 文件作用：标记“某个用户需要全量重建索引”的事件载荷，用于把耗时的批量重建移出请求线程。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. record 仅持有 userId，重建范围即该用户自己的全部未删除笔记，天然带用户隔离语义。
 * 2. RagSearchService.reindex 在事务内把该用户笔记状态统一置为 PENDING 后发布本事件。
 * 3. NoteIndexListener.onReindexAll 以 @Async 在 reindexExecutor 单线程池中消费，最终调用 NoteIndexService.reindexAll。
 */
package com.campus.notes.rag;

public record NoteReindexAllEvent(Long userId) {
}
