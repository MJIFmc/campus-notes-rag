package com.campus.notes.rag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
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

    @Mock
    NoteMapper noteMapper;

    @Mock
    NoteChunkMapper noteChunkMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant =
                new MapperBuilderAssistant(new MybatisConfiguration(), "");
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, Note.class);
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                assistant, NoteChunk.class);
    }

    @Test
    void indexesChunksAndTransitionsPendingNoteToIndexed() {
        when(noteMapper.selectOne(any())).thenReturn(note());
        when(noteMapper.update(any(Note.class), any())).thenReturn(1);
        EmbeddingClient embeddingClient = inputs -> inputs.stream()
                .map(input -> new float[] {1, 0, 0})
                .toList();
        NoteIndexService service = service(embeddingClient);

        service.indexNote(USER_ID, NOTE_ID);

        ArgumentCaptor<Note> statusCaptor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper, org.mockito.Mockito.times(2))
                .update(statusCaptor.capture(), any());
        assertThat(statusCaptor.getAllValues()).extracting(Note::getIndexStatus)
                .containsExactly("PROCESSING", "INDEXED");

        verify(noteChunkMapper).delete(any());
        ArgumentCaptor<NoteChunk> chunkCaptor = ArgumentCaptor.forClass(NoteChunk.class);
        verify(noteChunkMapper).insert(chunkCaptor.capture());
        NoteChunk chunk = chunkCaptor.getValue();
        assertThat(chunk.getUserId()).isEqualTo(USER_ID);
        assertThat(chunk.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(chunk.getChunkIndex()).isZero();
        assertThat(chunk.getHeading()).isEqualTo("Topic");
        assertThat(chunk.getContent()).isEqualTo("alpha");
        assertThat(chunk.getEmbeddingModel()).isEqualTo("test-model");
        assertThat(chunk.getEmbeddingDim()).isEqualTo(3);
    }

    @Test
    void embeddingFailureMarksNoteFailedWithoutChangingNoteContent() {
        Note note = note();
        when(noteMapper.selectOne(any())).thenReturn(note);
        when(noteMapper.update(any(Note.class), any())).thenReturn(1);
        EmbeddingClient embeddingClient = inputs -> {
            throw new IllegalStateException("Ollama offline");
        };
        NoteIndexService service = service(embeddingClient);

        service.indexNote(USER_ID, NOTE_ID);

        ArgumentCaptor<Note> statusCaptor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper, org.mockito.Mockito.times(2))
                .update(statusCaptor.capture(), any());
        assertThat(statusCaptor.getAllValues()).extracting(Note::getIndexStatus)
                .containsExactly("PROCESSING", "FAILED");
        assertThat(statusCaptor.getAllValues()).allSatisfy(update -> {
            assertThat(update.getTitle()).isNull();
            assertThat(update.getContentMd()).isNull();
        });
        assertThat(note.getTitle()).isEqualTo("Note");
        assertThat(note.getContentMd()).contains("alpha");
        assertThat(note.getIndexStatus()).isEqualTo("PENDING");
        verify(noteChunkMapper, never()).delete(any());
        verify(noteChunkMapper, never()).insert(any(NoteChunk.class));
    }

    private NoteIndexService service(EmbeddingClient embeddingClient) {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setModel("test-model");
        properties.setDimension(3);
        return new NoteIndexService(noteMapper, noteChunkMapper, new MarkdownChunker(),
                embeddingClient, properties, objectMapper);
    }

    private static Note note() {
        Note note = new Note();
        note.setNoteId(NOTE_ID);
        note.setUserId(USER_ID);
        note.setTitle("Note");
        note.setContentMd("# Topic\n\nalpha");
        note.setIndexStatus("PENDING");
        note.setIsDeleted(false);
        return note;
    }
}
