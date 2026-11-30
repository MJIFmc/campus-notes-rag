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
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteIndexService {

    private static final Logger log = LoggerFactory.getLogger(NoteIndexService.class);
    private static final String PROCESSING = "PROCESSING";
    private static final String INDEXED = "INDEXED";
    private static final String FAILED = "FAILED";

    private final NoteMapper noteMapper;
    private final NoteChunkMapper noteChunkMapper;
    private final MarkdownChunker markdownChunker;
    private final EmbeddingClient embeddingClient;
    private final EmbeddingProperties properties;
    private final ObjectMapper objectMapper;

    public NoteIndexService(NoteMapper noteMapper, NoteChunkMapper noteChunkMapper,
                            MarkdownChunker markdownChunker, EmbeddingClient embeddingClient,
                            EmbeddingProperties properties, ObjectMapper objectMapper) {
        this.noteMapper = noteMapper;
        this.noteChunkMapper = noteChunkMapper;
        this.markdownChunker = markdownChunker;
        this.embeddingClient = embeddingClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public void indexNote(Long userId, Long noteId) {
        Note note = noteMapper.selectOne(Wrappers.<Note>lambdaQuery()
                .eq(Note::getNoteId, noteId)
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false));
        if (note == null || updateStatus(userId, noteId, PROCESSING) == 0) {
            return;
        }

        List<MarkdownChunker.Chunk> chunks = markdownChunker.chunk(note.getContentMd());
        if (chunks.isEmpty()) {
            noteChunkMapper.delete(Wrappers.<NoteChunk>lambdaQuery()
                    .eq(NoteChunk::getNoteId, noteId)
                    .eq(NoteChunk::getUserId, userId));
            updateStatus(userId, noteId, INDEXED);
            return;
        }

        List<float[]> embeddings;
        List<String> serializedEmbeddings = new ArrayList<>(chunks.size());
        try {
            embeddings = embeddingClient.embed(chunks.stream()
                    .map(chunk -> chunk.heading() == null || chunk.heading().isBlank()
                            ? chunk.content()
                            : chunk.heading() + "\n" + chunk.content())
                    .toList());
            validateEmbeddings(embeddings, chunks.size());
            for (float[] embedding : embeddings) {
                serializedEmbeddings.add(objectMapper.writeValueAsString(embedding));
            }
        } catch (Exception ex) {
            updateStatus(userId, noteId, FAILED);
            log.error("Embedding/index preparation failed for note {} (user {})", noteId, userId, ex);
            return;
        }

        noteChunkMapper.delete(Wrappers.<NoteChunk>lambdaQuery()
                .eq(NoteChunk::getNoteId, noteId)
                .eq(NoteChunk::getUserId, userId));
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
            noteChunkMapper.insert(chunk);
        }
        updateStatus(userId, noteId, INDEXED);
    }

    @Transactional
    public void deleteChunks(Long userId, Long noteId) {
        noteChunkMapper.delete(Wrappers.<NoteChunk>lambdaQuery()
                .eq(NoteChunk::getNoteId, noteId)
                .eq(NoteChunk::getUserId, userId));
    }

    private int updateStatus(Long userId, Long noteId, String status) {
        Note update = new Note();
        update.setIndexStatus(status);
        return noteMapper.update(update, Wrappers.<Note>lambdaUpdate()
                .eq(Note::getNoteId, noteId)
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false));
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
