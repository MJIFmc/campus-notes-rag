package com.campus.notes.rag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.campus.notes.note.Note;
import com.campus.notes.note.NoteMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NoteIndexServiceTest {

    private static final long USER_ID = 9L;
    private static final long NOTE_ID = 7L;
    private static final int VERSION = 4;

    @Mock
    NoteMapper noteMapper;

    @Mock
    NoteChunkStore noteChunkStore;

    @Mock
    EmbeddingClient embeddingClient;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant =
                new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Note.class);
        TableInfoHelper.initTableInfo(assistant, NoteChunk.class);
    }

    @Test
    void indexesChunksAndTransitionsCurrentVersionToIndexed() {
        when(noteMapper.selectOne(any())).thenReturn(note());
        when(noteMapper.update(any(Note.class), any())).thenReturn(1);
        when(embeddingClient.embed(any())).thenReturn(List.of(new float[] {1, 0, 0}));

        service().indexNote(USER_ID, NOTE_ID, VERSION);

        assertStatuses("PROCESSING", "INDEXED");
        ArgumentCaptor<List<NoteChunk>> chunksCaptor = listCaptor();
        verify(noteChunkStore).replace(eq(USER_ID), eq(NOTE_ID), chunksCaptor.capture());
        assertThat(chunksCaptor.getValue()).hasSize(1);
        NoteChunk chunk = chunksCaptor.getValue().get(0);
        assertThat(chunk.getUserId()).isEqualTo(USER_ID);
        assertThat(chunk.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(chunk.getChunkIndex()).isZero();
        assertThat(chunk.getHeading()).isEqualTo("Topic");
        assertThat(chunk.getContent()).isEqualTo("alpha");
        assertThat(chunk.getEmbeddingModel()).isEqualTo("test-model");
        assertThat(chunk.getEmbeddingDim()).isEqualTo(3);
    }

    @Test
    void embeddingFailureMarksCurrentVersionFailedWithoutReplacingChunks() {
        when(noteMapper.selectOne(any())).thenReturn(note());
        when(noteMapper.update(any(Note.class), any())).thenReturn(1);
        when(embeddingClient.embed(any())).thenThrow(new IllegalStateException("Ollama offline"));

        service().indexNote(USER_ID, NOTE_ID, VERSION);

        assertStatuses("PROCESSING", "FAILED");
        verify(noteChunkStore, never()).replace(any(), any(), any());
    }

    @Test
    void staleJobDoesNotStartProcessingOrTouchChunks() {
        when(noteMapper.selectOne(any())).thenReturn(null);

        service().indexNote(USER_ID, NOTE_ID, VERSION);

        verify(noteMapper, never()).update(any(Note.class), any());
        verifyNoInteractions(embeddingClient, noteChunkStore);
    }

    @Test
    void jobStaleAfterEmbeddingDoesNotReplaceChunksOrFinishStatus() {
        when(noteMapper.selectOne(any())).thenReturn(note(), null);
        when(noteMapper.update(any(Note.class), any())).thenReturn(1);
        when(embeddingClient.embed(any())).thenReturn(List.of(new float[] {1, 0, 0}));

        service().indexNote(USER_ID, NOTE_ID, VERSION);

        assertStatuses("PROCESSING");
        verify(noteChunkStore, never()).replace(any(), any(), any());
    }

    @Test
    void chunkPersistenceFailureMarksCurrentVersionFailed() {
        when(noteMapper.selectOne(any())).thenReturn(note());
        when(noteMapper.update(any(Note.class), any())).thenReturn(1);
        when(embeddingClient.embed(any())).thenReturn(List.of(new float[] {1, 0, 0}));
        doThrow(new IllegalStateException("database unavailable"))
                .when(noteChunkStore).replace(any(), any(), any());

        service().indexNote(USER_ID, NOTE_ID, VERSION);

        assertStatuses("PROCESSING", "FAILED");
    }

    @Test
    void emptyNoteBecomesIndexedWithNoChunksOrEmbeddingCall() {
        Note empty = note();
        empty.setContentMd("");
        when(noteMapper.selectOne(any())).thenReturn(empty);
        when(noteMapper.update(any(Note.class), any())).thenReturn(1);

        service().indexNote(USER_ID, NOTE_ID, VERSION);

        assertStatuses("PROCESSING", "INDEXED");
        verifyNoInteractions(embeddingClient);
        ArgumentCaptor<List<NoteChunk>> chunksCaptor = listCaptor();
        verify(noteChunkStore).replace(eq(USER_ID), eq(NOTE_ID), chunksCaptor.capture());
        assertThat(chunksCaptor.getValue()).isEmpty();
    }

    @Test
    void reindexAllContinuesAfterOneNoteFails() {
        Note first = note();
        first.setNoteId(1L);
        first.setContentVersion(1);
        Note second = note();
        second.setNoteId(2L);
        second.setContentVersion(2);
        when(noteMapper.selectList(any())).thenReturn(List.of(first, second));
        NoteIndexService service = spy(service());
        doThrow(new IllegalStateException("boom"))
                .doNothing()
                .when(service).indexNote(USER_ID, 1L, 1);

        service.reindexAll(USER_ID);

        verify(service).indexNote(USER_ID, 1L, 1);
        verify(service).indexNote(USER_ID, 2L, 2);
    }

    private void assertStatuses(String... statuses) {
        ArgumentCaptor<Note> statusCaptor = ArgumentCaptor.forClass(Note.class);
        @SuppressWarnings({"rawtypes", "unchecked"})
        ArgumentCaptor<LambdaUpdateWrapper<Note>> wrapperCaptor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(noteMapper, times(statuses.length))
                .update(statusCaptor.capture(), wrapperCaptor.capture());
        assertThat(statusCaptor.getAllValues()).extracting(Note::getIndexStatus)
                .containsExactly(statuses);
        assertThat(statusCaptor.getAllValues()).allSatisfy(update -> {
            assertThat(update.getTitle()).isNull();
            assertThat(update.getContentMd()).isNull();
        });
        assertThat(wrapperCaptor.getAllValues()).allSatisfy(wrapper -> {
            assertThat(wrapper.getSqlSegment()).contains("content_version", "is_deleted");
            assertThat(wrapper.getSqlSet()).contains("updated_at = updated_at");
            assertThat(wrapper.getParamNameValuePairs().values()).contains(VERSION);
        });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static ArgumentCaptor<List<NoteChunk>> listCaptor() {
        return ArgumentCaptor.forClass((Class) List.class);
    }

    private NoteIndexService service() {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setModel("test-model");
        properties.setDimension(3);
        return new NoteIndexService(noteMapper, noteChunkStore, new MarkdownChunker(),
                embeddingClient, properties, objectMapper);
    }

    private static Note note() {
        Note note = new Note();
        note.setNoteId(NOTE_ID);
        note.setUserId(USER_ID);
        note.setTitle("Note");
        note.setContentMd("# Topic\n\nalpha");
        note.setContentVersion(VERSION);
        note.setIndexStatus("PENDING");
        note.setIsDeleted(false);
        return note;
    }
}
