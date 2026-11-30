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
