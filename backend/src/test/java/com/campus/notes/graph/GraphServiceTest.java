package com.campus.notes.graph;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.campus.notes.graph.dto.GraphEdgeResponse;
import com.campus.notes.graph.dto.GraphNodeResponse;
import com.campus.notes.graph.dto.GraphResponse;
import com.campus.notes.note.Note;
import com.campus.notes.note.NoteLink;
import com.campus.notes.note.NoteLinkMapper;
import com.campus.notes.note.NoteMapper;

@ExtendWith(MockitoExtension.class)
class GraphServiceTest {

    private static final long USER_ID = 9L;

    @Mock
    NoteMapper noteMapper;

    @Mock
    NoteLinkMapper noteLinkMapper;

    @InjectMocks
    GraphService graphService;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant =
                new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Note.class);
        TableInfoHelper.initTableInfo(assistant, NoteLink.class);
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void returnsActiveNodesAndOnlyEdgesBetweenActiveNotes() {
        when(noteMapper.selectList(any())).thenReturn(List.of(
                note(10L, "Alpha", 2L),
                note(11L, "Beta", null),
                note(12L, "Gamma", 3L)));
        when(noteLinkMapper.selectList(any())).thenReturn(List.of(
                link(10L, 11L),
                link(11L, 12L),
                link(10L, 99L),
                link(98L, 12L)));

        GraphResponse response = graphService.getGraph(USER_ID);

        assertThat(response.nodes()).containsExactly(
                new GraphNodeResponse(10L, "Alpha", 2L),
                new GraphNodeResponse(11L, "Beta", null),
                new GraphNodeResponse(12L, "Gamma", 3L));
        assertThat(response.edges()).containsExactly(
                new GraphEdgeResponse(10L, 11L),
                new GraphEdgeResponse(11L, 12L));

        ArgumentCaptor<LambdaQueryWrapper<Note>> noteQuery =
                ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(noteMapper).selectList(noteQuery.capture());
        assertThat(noteQuery.getValue().getSqlSegment())
                .contains("user_id")
                .contains("is_deleted");
        assertThat(noteQuery.getValue().getParamNameValuePairs().values())
                .contains(USER_ID, false);

        ArgumentCaptor<LambdaQueryWrapper<NoteLink>> linkQuery =
                ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(noteLinkMapper).selectList(linkQuery.capture());
        assertThat(linkQuery.getValue().getSqlSegment()).contains("user_id");
        assertThat(linkQuery.getValue().getParamNameValuePairs().values())
                .containsExactly(USER_ID);
    }

    @Test
    void returnsEmptyListsWhenUserHasNoActiveNotes() {
        when(noteMapper.selectList(any())).thenReturn(List.of());

        GraphResponse response = graphService.getGraph(USER_ID);

        assertThat(response.nodes()).isNotNull().isEmpty();
        assertThat(response.edges()).isNotNull().isEmpty();
        verifyNoInteractions(noteLinkMapper);
    }

    private static Note note(Long noteId, String title, Long folderId) {
        Note note = new Note();
        note.setNoteId(noteId);
        note.setUserId(USER_ID);
        note.setFolderId(folderId);
        note.setTitle(title);
        note.setIsDeleted(false);
        return note;
    }

    private static NoteLink link(Long sourceNoteId, Long targetNoteId) {
        NoteLink link = new NoteLink();
        link.setUserId(USER_ID);
        link.setSourceNoteId(sourceNoteId);
        link.setTargetNoteId(targetNoteId);
        return link;
    }
}
