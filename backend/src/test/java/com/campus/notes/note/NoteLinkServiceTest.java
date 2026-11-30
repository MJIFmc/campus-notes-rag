package com.campus.notes.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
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
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.campus.notes.folder.Folder;
import com.campus.notes.folder.FolderMapper;

@ExtendWith(MockitoExtension.class)
class NoteLinkServiceTest {

    private static final long USER_ID = 9L;
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 11, 29, 10, 0);

    @Mock
    NoteLinkMapper noteLinkMapper;

    @Mock
    NoteMapper noteMapper;

    @Mock
    FolderMapper folderMapper;

    NoteLinkService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant =
                new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Note.class);
        TableInfoHelper.initTableInfo(assistant, Folder.class);
        TableInfoHelper.initTableInfo(assistant, NoteLink.class);
    }

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        service = new NoteLinkService(noteLinkMapper, noteMapper, folderMapper,
                new WikiLinkParser());
    }

    @Test
    void rebuildsUniqueLinksAndReportsMissingTargets() {
        when(folderMapper.selectList(any())).thenReturn(List.of(folder(1L, null, "课程")));
        when(noteMapper.selectList(any()))
                .thenReturn(List.of(note(20L, "目标", 1L)))
                .thenReturn(List.of());

        List<String> warnings = service.rebuild(USER_ID, 10L, 1L, "[[目标]] [[缺失]]");

        assertThat(warnings).containsExactly("未找到笔记：缺失");
        ArgumentCaptor<NoteLink> captor = ArgumentCaptor.forClass(NoteLink.class);
        verify(noteLinkMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getSourceNoteId()).isEqualTo(10L);
        assertThat(captor.getValue().getTargetNoteId()).isEqualTo(20L);
    }

    @Test
    void duplicateTitlePrefersTheSourceFolder() {
        when(folderMapper.selectList(any())).thenReturn(List.of(
                folder(1L, null, "课程"),
                folder(2L, null, "其他")));
        when(noteMapper.selectList(any())).thenReturn(List.of(
                note(20L, "重名", 2L),
                note(21L, "重名", 1L)));

        List<String> warnings = service.rebuild(USER_ID, 10L, 1L, "[[重名]]");

        assertThat(warnings).isEmpty();
        ArgumentCaptor<NoteLink> captor = ArgumentCaptor.forClass(NoteLink.class);
        verify(noteLinkMapper).insert(captor.capture());
        assertThat(captor.getValue().getTargetNoteId()).isEqualTo(21L);
    }

    @Test
    void ambiguousDuplicateTitleIsNotLinkedAndWarns() {
        when(folderMapper.selectList(any())).thenReturn(List.of(
                folder(1L, null, "课程"),
                folder(2L, null, "甲"),
                folder(3L, null, "乙")));
        when(noteMapper.selectList(any())).thenReturn(List.of(
                note(20L, "重名", 2L),
                note(21L, "重名", 3L)));

        List<String> warnings = service.rebuild(USER_ID, 10L, 1L, "[[重名]]");

        assertThat(warnings).containsExactly("标题「重名」对应多篇笔记，请使用 [[文件夹/重名]]");
        verify(noteLinkMapper, never()).insert(any(NoteLink.class));
    }

    @Test
    void folderPathDisambiguatesDuplicateTitles() {
        when(folderMapper.selectList(any())).thenReturn(List.of(
                folder(2L, null, "甲"),
                folder(3L, null, "乙")));
        when(noteMapper.selectList(any())).thenReturn(List.of(
                note(20L, "重名", 2L),
                note(21L, "重名", 3L)));

        List<String> warnings = service.rebuild(USER_ID, 10L, 1L, "[[乙/重名]]");

        assertThat(warnings).isEmpty();
        ArgumentCaptor<NoteLink> captor = ArgumentCaptor.forClass(NoteLink.class);
        verify(noteLinkMapper).insert(captor.capture());
        assertThat(captor.getValue().getTargetNoteId()).isEqualTo(21L);
    }

    @Test
    void selfLinkIsSkippedWithoutWarning() {
        when(folderMapper.selectList(any())).thenReturn(List.of());
        when(noteMapper.selectList(any()))
                .thenReturn(List.of(note(10L, "自己", null)));

        List<String> warnings = service.rebuild(USER_ID, 10L, null, "[[自己]]");

        assertThat(warnings).isEmpty();
        verify(noteLinkMapper, never()).insert(any(NoteLink.class));
    }

    @Test
    void getLinksReturnsOutgoingAndBacklinks() {
        NoteLink outgoing = link(10L, 20L);
        NoteLink incoming = link(21L, 10L);
        when(noteLinkMapper.selectList(any())).thenReturn(List.of(outgoing)).thenReturn(List.of(incoming));
        when(noteMapper.selectList(any())).thenReturn(List.of(
                note(20L, "目标", 1L),
                note(21L, "来源", 2L)));

        NoteLinkService.NoteLinks links = service.getLinks(USER_ID, 10L);

        assertThat(links.outgoingLinks()).extracting("noteId").containsExactly(20L);
        assertThat(links.outgoingLinks()).extracting("title").containsExactly("目标");
        assertThat(links.backlinks()).extracting("noteId").containsExactly(21L);
        assertThat(links.backlinks()).extracting("title").containsExactly("来源");
    }

    private static Folder folder(Long id, Long parentId, String name) {
        Folder folder = new Folder();
        folder.setFolderId(id);
        folder.setUserId(USER_ID);
        folder.setParentId(parentId);
        folder.setName(name);
        return folder;
    }

    private static Note note(Long id, String title, Long folderId) {
        Note note = new Note();
        note.setNoteId(id);
        note.setUserId(USER_ID);
        note.setFolderId(folderId);
        note.setTitle(title);
        note.setUpdatedAt(UPDATED_AT);
        note.setIsDeleted(false);
        return note;
    }

    private static NoteLink link(Long sourceId, Long targetId) {
        NoteLink link = new NoteLink();
        link.setUserId(USER_ID);
        link.setSourceNoteId(sourceId);
        link.setTargetNoteId(targetId);
        return link;
    }
}
