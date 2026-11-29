package com.campus.notes.graph;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.graph.dto.GraphEdgeResponse;
import com.campus.notes.graph.dto.GraphNodeResponse;
import com.campus.notes.graph.dto.GraphResponse;
import com.campus.notes.note.Note;
import com.campus.notes.note.NoteLink;
import com.campus.notes.note.NoteLinkMapper;
import com.campus.notes.note.NoteMapper;

@Service
public class GraphService {

    private final NoteMapper noteMapper;
    private final NoteLinkMapper noteLinkMapper;

    public GraphService(NoteMapper noteMapper, NoteLinkMapper noteLinkMapper) {
        this.noteMapper = noteMapper;
        this.noteLinkMapper = noteLinkMapper;
    }

    public GraphResponse getGraph(Long userId) {
        List<Note> notes = noteMapper.selectList(Wrappers.<Note>lambdaQuery()
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false)
                .orderByAsc(Note::getNoteId));

        List<GraphNodeResponse> nodes = notes.stream()
                .map(note -> new GraphNodeResponse(
                        note.getNoteId(), note.getTitle(), note.getFolderId()))
                .toList();
        if (nodes.isEmpty()) {
            return new GraphResponse(List.of(), List.of());
        }

        Set<Long> activeNoteIds = nodes.stream()
                .map(GraphNodeResponse::noteId)
                .collect(Collectors.toSet());
        List<NoteLink> links = noteLinkMapper.selectList(Wrappers.<NoteLink>lambdaQuery()
                .eq(NoteLink::getUserId, userId)
                .orderByAsc(NoteLink::getLinkId));
        List<GraphEdgeResponse> edges = links.stream()
                .filter(link -> activeNoteIds.contains(link.getSourceNoteId())
                        && activeNoteIds.contains(link.getTargetNoteId()))
                .map(link -> new GraphEdgeResponse(
                        link.getSourceNoteId(), link.getTargetNoteId()))
                .toList();

        return new GraphResponse(nodes, edges);
    }
}
