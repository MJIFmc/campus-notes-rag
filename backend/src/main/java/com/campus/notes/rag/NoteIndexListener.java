/**
 * 文件作用：监听索引相关事件，把建索引动作从业务事务中解耦到独立线程池异步执行。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. onNoteIndex 监听 NoteIndexEvent，用 @Async("indexExecutor") 与 @TransactionalEventListener(AFTER_COMMIT, fallbackExecution = true) 保证事务提交后（无事务时也执行）异步处理。
 * 2. onReindexAll 监听 NoteReindexAllEvent，改用单线程的 reindexExecutor，避免全量重建任务彼此并发抢占。
 * 3. 两个方法都只做转发，具体分块、向量化、落库逻辑全部委托给 NoteIndexService，异常由 Service 内部记录日志并写 FAILED 状态。
 */
package com.campus.notes.rag;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class NoteIndexListener {

    private final NoteIndexService noteIndexService;

    public NoteIndexListener(NoteIndexService noteIndexService) {
        this.noteIndexService = noteIndexService;
    }

    @Async("indexExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNoteIndex(NoteIndexEvent event) {
        noteIndexService.indexNote(event.userId(), event.noteId(), event.contentVersion());
    }

    @Async("reindexExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onReindexAll(NoteReindexAllEvent event) {
        noteIndexService.reindexAll(event.userId());
    }
}
