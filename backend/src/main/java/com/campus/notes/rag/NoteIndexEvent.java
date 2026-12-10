/**
 * 文件作用：携带一次“单篇笔记需要建索引”的上下文，作为事务提交后异步建索引的事件载荷。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. record 只有三个不可变分量：userId、noteId、contentVersion。
 * 2. contentVersion 是笔记内容版本号，消费方据此做乐观并发校验，版本已变更则直接丢弃本次索引任务。
 * 3. 由笔记保存流程发布，NoteIndexListener.onNoteIndex 接收后交给 NoteIndexService.indexNote 处理。
 */
package com.campus.notes.rag;

public record NoteIndexEvent(Long userId, Long noteId, Integer contentVersion) {
}
