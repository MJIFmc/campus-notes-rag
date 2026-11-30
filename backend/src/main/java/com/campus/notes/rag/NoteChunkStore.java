package com.campus.notes.rag;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteChunkStore {

    private final NoteChunkMapper noteChunkMapper;

    public NoteChunkStore(NoteChunkMapper noteChunkMapper) {
        this.noteChunkMapper = noteChunkMapper;
    }

    @Transactional
    public void replace(Long userId, Long noteId, List<NoteChunk> chunks) {
        delete(userId, noteId);
        for (NoteChunk chunk : chunks) {
            noteChunkMapper.insert(chunk);
        }
    }

    @Transactional
    public void deleteByNote(Long userId, Long noteId) {
        delete(userId, noteId);
    }

    private void delete(Long userId, Long noteId) {
        noteChunkMapper.delete(Wrappers.<NoteChunk>lambdaQuery()
                .eq(NoteChunk::getNoteId, noteId)
                .eq(NoteChunk::getUserId, userId));
    }
}
