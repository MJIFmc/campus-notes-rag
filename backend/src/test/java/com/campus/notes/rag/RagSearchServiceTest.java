package com.campus.notes.rag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.campus.notes.note.Note;
import com.campus.notes.note.NoteMapper;
import com.campus.notes.rag.dto.RagSearchResponse;
import com.campus.notes.rag.dto.RagSettingsResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class RagSearchServiceTest {

    private static final long USER_ID = 9L;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mock
    NoteMapper noteMapper;

    @Mock
    NoteChunkMapper noteChunkMapper;

    @Mock
    EmbeddingClient embeddingClient;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant =
                new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Note.class);
        TableInfoHelper.initTableInfo(assistant, NoteChunk.class);
    }

    @Test
    void cosineRanksMostSimilarChunksFirstAndAppliesTopK() {
        when(embeddingClient.embed(List.of("semantic"))).thenReturn(List.of(new float[] {1, 0}));
        when(noteMapper.selectList(any())).thenReturn(List.of(
                note(1L, "First"), note(2L, "Second")));
        when(noteChunkMapper.selectList(any())).thenReturn(List.of(
                chunk(USER_ID, 1L, 0, "Root", "exact", new float[] {1, 0}),
                chunk(USER_ID, 2L, 0, "Other", "unrelated", new float[] {0, 1}),
                chunk(USER_ID, 1L, 1, "Root > Child", "close", new float[] {0.8f, 0.2f})));

        RagSearchResponse response = service().search(USER_ID, " semantic ", 2);

        assertThat(response.results()).hasSize(2);
        assertThat(response.results().get(0).noteId()).isEqualTo(1L);
        assertThat(response.results().get(0).title()).isEqualTo("First");
        assertThat(response.results().get(0).heading()).isEqualTo("Root");
        assertThat(response.results().get(0).content()).isEqualTo("exact");
        assertThat(response.results().get(0).score()).isEqualTo(1.0);
        assertThat(response.results().get(1).heading()).isEqualTo("Root > Child");
        assertThat(response.results().get(0).score())
                .isGreaterThan(response.results().get(1).score());
    }

    @Test
    void searchIsScopedToActiveNotesOwnedByTheUser() {
        when(embeddingClient.embed(List.of("query"))).thenReturn(List.of(new float[] {1, 0}));
        when(noteMapper.selectList(any())).thenReturn(List.of(note(1L, "Active")));
        when(noteChunkMapper.selectList(any())).thenReturn(List.of(
                chunk(USER_ID, 1L, 0, "Mine", "mine", new float[] {1, 0}),
                chunk(USER_ID, 2L, 0, "Deleted", "deleted note", new float[] {1, 0}),
                chunk(8L, 1L, 1, "Foreign", "foreign user", new float[] {1, 0})));

        RagSearchResponse response = service().search(USER_ID, "query", 5);

        assertThat(response.results()).hasSize(1);
        assertThat(response.results().get(0).content()).isEqualTo("mine");

        @SuppressWarnings({"rawtypes", "unchecked"})
        ArgumentCaptor<LambdaQueryWrapper<NoteChunk>> chunkQuery =
                ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(noteChunkMapper).selectList(chunkQuery.capture());
        assertThat(chunkQuery.getValue().getSqlSegment()).contains("user_id");
        assertThat(chunkQuery.getValue().getParamNameValuePairs().values()).contains(USER_ID);
    }

    @Test
    void settingsReturnsReadOnlyConfigurationAndStatusCounts() {
        when(noteMapper.selectList(any())).thenReturn(List.of(
                note(1L, "Indexed", "INDEXED"),
                note(2L, "Indexed too", "INDEXED"),
                note(3L, "Pending", "PENDING"),
                note(4L, "Processing", "PROCESSING"),
                note(5L, "Failed", "FAILED")));

        RagSettingsResponse response = service().settings(USER_ID);

        assertThat(response.provider()).isEqualTo("local");
        assertThat(response.baseUrl()).isEqualTo("http://localhost:11434");
        assertThat(response.model()).isEqualTo("test-model");
        assertThat(response.dimension()).isEqualTo(2);
        assertThat(response.totalNotes()).isEqualTo(5);
        assertThat(response.indexedNotes()).isEqualTo(2);
        assertThat(response.pendingNotes()).isEqualTo(1);
        assertThat(response.processingNotes()).isEqualTo(1);
        assertThat(response.failedNotes()).isEqualTo(1);
        verifyNoInteractions(embeddingClient, noteChunkMapper);
    }

    @Test
    void reindexMarksAllNotesPendingAndPublishesOneJob() {
        Note empty = note(1L, "Empty");
        empty.setContentMd("");
        Note body = note(2L, "Body");
        when(noteMapper.selectList(any())).thenReturn(List.of(empty, body));

        var response = service().reindex(USER_ID);

        assertThat(response.queued()).isEqualTo(2);
        ArgumentCaptor<Note> noteCaptor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper).update(noteCaptor.capture(), any());
        assertThat(noteCaptor.getValue().getIndexStatus()).isEqualTo("PENDING");
        verify(eventPublisher).publishEvent(new NoteReindexAllEvent(USER_ID));
        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void cosineHandlesZeroVectorsAndDimensionMismatch() {
        assertThat(RagSearchService.cosine(new float[] {1, 0}, new float[] {0, 1})).isZero();
        assertThat(RagSearchService.cosine(new float[] {0, 0}, new float[] {1, 0})).isZero();
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> RagSearchService.cosine(new float[] {1}, new float[] {1, 2}))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private RagSearchService service() {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setModel("test-model");
        properties.setDimension(2);
        return new RagSearchService(noteMapper, noteChunkMapper, embeddingClient,
                properties, OBJECT_MAPPER, eventPublisher);
    }

    private static Note note(Long noteId, String title) {
        return note(noteId, title, "INDEXED");
    }

    private static Note note(Long noteId, String title, String status) {
        Note note = new Note();
        note.setNoteId(noteId);
        note.setUserId(USER_ID);
        note.setTitle(title);
        note.setContentMd("body");
        note.setContentVersion(noteId.intValue());
        note.setIndexStatus(status);
        note.setIsDeleted(false);
        return note;
    }

    private static NoteChunk chunk(Long userId, Long noteId, int index, String heading,
                                   String content, float[] embedding) {
        NoteChunk chunk = new NoteChunk();
        chunk.setChunkId(noteId * 10 + index);
        chunk.setUserId(userId);
        chunk.setNoteId(noteId);
        chunk.setChunkIndex(index);
        chunk.setHeading(heading);
        chunk.setContent(content);
        chunk.setEmbeddingDim(embedding.length);
        try {
            chunk.setEmbedding(OBJECT_MAPPER.writeValueAsString(embedding));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        return chunk;
    }
}
