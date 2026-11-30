package com.campus.notes.rag;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.note.Note;
import com.campus.notes.note.NoteMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NoteIndexService {

    private static final Logger log = LoggerFactory.getLogger(NoteIndexService.class);
    private static final String PROCESSING = "PROCESSING";
    private static final String INDEXED = "INDEXED";
    private static final String FAILED = "FAILED";

    private final NoteMapper noteMapper;
    private final NoteChunkStore noteChunkStore;
    private final MarkdownChunker markdownChunker;
    private final EmbeddingClient embeddingClient;
    private final EmbeddingProperties properties;
    private final ObjectMapper objectMapper;

    public NoteIndexService(NoteMapper noteMapper, NoteChunkStore noteChunkStore,
                            MarkdownChunker markdownChunker, EmbeddingClient embeddingClient,
                            EmbeddingProperties properties, ObjectMapper objectMapper) {
        this.noteMapper = noteMapper;
        this.noteChunkStore = noteChunkStore;
        this.markdownChunker = markdownChunker;
        this.embeddingClient = embeddingClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public void indexNote(Long userId, Long noteId, Integer expectedVersion) {
        Note note = findCurrentNote(userId, noteId, expectedVersion);
        if (note == null || updateStatus(userId, noteId, expectedVersion, PROCESSING) == 0) {
            return;
        }

        List<MarkdownChunker.Chunk> chunks = markdownChunker.chunk(note.getContentMd());
        List<String> serializedEmbeddings = new ArrayList<>(chunks.size());
        if (!chunks.isEmpty()) {
            try {
                List<float[]> embeddings = embeddingClient.embed(chunks.stream()
                        .map(chunk -> chunk.heading() == null || chunk.heading().isBlank()
                                ? chunk.content()
                                : chunk.heading() + "\n" + chunk.content())
                        .toList());
                validateEmbeddings(embeddings, chunks.size());
                for (float[] embedding : embeddings) {
                    serializedEmbeddings.add(objectMapper.writeValueAsString(embedding));
                }
            } catch (Exception ex) {
                updateStatus(userId, noteId, expectedVersion, FAILED);
                log.error("Embedding/index preparation failed for note {} version {} (user {})",
                        noteId, expectedVersion, userId, ex);
                return;
            }
        }

        List<NoteChunk> replacements = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            MarkdownChunker.Chunk source = chunks.get(i);
            NoteChunk chunk = new NoteChunk();
            chunk.setUserId(userId);
            chunk.setNoteId(noteId);
            chunk.setChunkIndex(i);
            chunk.setHeading(source.heading());
            chunk.setContent(source.content());
            chunk.setEmbedding(serializedEmbeddings.get(i));
            chunk.setEmbeddingModel(properties.getModel());
            chunk.setEmbeddingDim(properties.getDimension());
            replacements.add(chunk);
        }

        try {
            if (findCurrentNote(userId, noteId, expectedVersion) == null) {
                return;
            }
            noteChunkStore.replace(userId, noteId, replacements);
        } catch (Exception ex) {
            updateStatus(userId, noteId, expectedVersion, FAILED);
            log.error("Chunk persistence failed for note {} version {} (user {})",
                    noteId, expectedVersion, userId, ex);
            return;
        }
        updateStatus(userId, noteId, expectedVersion, INDEXED);
    }

    public void reindexAll(Long userId) {
        List<Note> notes = noteMapper.selectList(Wrappers.<Note>lambdaQuery()
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false)
                .orderByAsc(Note::getNoteId));
        if (notes == null) {
            return;
        }
        for (Note note : notes) {
            try {
                indexNote(userId, note.getNoteId(), note.getContentVersion());
            } catch (RuntimeException ex) {
                log.error("Reindex failed for note {} (user {})",
                        note.getNoteId(), userId, ex);
            }
        }
    }

    public void deleteChunks(Long userId, Long noteId) {
        noteChunkStore.deleteByNote(userId, noteId);
    }

    private Note findCurrentNote(Long userId, Long noteId, Integer expectedVersion) {
        return noteMapper.selectOne(Wrappers.<Note>lambdaQuery()
                .eq(Note::getNoteId, noteId)
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false)
                .eq(Note::getContentVersion, expectedVersion));
    }

    private int updateStatus(Long userId, Long noteId, Integer expectedVersion, String status) {
        Note update = new Note();
        update.setIndexStatus(status);
        return noteMapper.update(update, Wrappers.<Note>lambdaUpdate()
                .eq(Note::getNoteId, noteId)
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false)
                .eq(Note::getContentVersion, expectedVersion)
                .setSql("updated_at = updated_at"));
    }

    private void validateEmbeddings(List<float[]> embeddings, int expectedCount) {
        if (embeddings == null || embeddings.size() != expectedCount) {
            throw new IllegalStateException("Embedding count does not match chunk count");
        }
        for (float[] embedding : embeddings) {
            if (embedding == null || embedding.length != properties.getDimension()) {
                int actual = embedding == null ? 0 : embedding.length;
                throw new IllegalStateException("Embedding dimension mismatch: expected "
                        + properties.getDimension() + ", got " + actual);
            }
            for (float value : embedding) {
                if (!Float.isFinite(value)) {
                    throw new IllegalStateException("Embedding contains a non-finite value");
                }
            }
        }
    }
}
