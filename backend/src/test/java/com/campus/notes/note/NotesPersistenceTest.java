package com.campus.notes.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.notes.folder.Folder;
import com.campus.notes.folder.FolderMapper;
import com.campus.notes.note.dto.NoteListResponse;
import com.campus.notes.note.dto.NoteSummaryResponse;
import com.campus.notes.tag.Tag;
import com.campus.notes.tag.TagMapper;
import com.campus.notes.user.User;
import com.campus.notes.user.UserMapper;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class NotesPersistenceTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

    @Autowired UserMapper userMapper;
    @Autowired FolderMapper folderMapper;
    @Autowired TagMapper tagMapper;
    @Autowired NoteMapper noteMapper;
    @Autowired NoteTagMapper noteTagMapper;
    @Autowired NoteService noteService;

    @Test
    void schemaAndMappersWork() {
        User user = createUser();
        Folder folder = createFolder(user, "root");
        Tag tag = createTag(user, "java");
        Note note = createNote(user, folder.getFolderId(), "first", BASE_TIME, false);

        NoteTag noteTag = new NoteTag();
        noteTag.setNoteId(note.getNoteId());
        noteTag.setTagId(tag.getTagId());
        noteTagMapper.insert(noteTag);

        assertThat(noteMapper.selectById(note.getNoteId()).getTitle()).isEqualTo("first");
        assertThat(folderMapper.selectById(folder.getFolderId()).getParentId()).isNull();
    }

    @Test
    void paginationReturnsPageAndOrdersByUpdatedAtDesc() {
        User user = createUser();
        Folder folder = createFolder(user, "root");
        createNote(user, folder.getFolderId(), "oldest", BASE_TIME.minusHours(2), false);
        createNote(user, folder.getFolderId(), "middle", BASE_TIME.minusHours(1), false);
        createNote(user, folder.getFolderId(), "newest", BASE_TIME, false);

        Page<Note> page = noteMapper.selectPage(new Page<>(1, 2), new LambdaQueryWrapper<Note>()
                .eq(Note::getUserId, user.getUserId())
                .eq(Note::getIsDeleted, false)
                .orderByDesc(Note::getUpdatedAt));

        assertThat(page.getTotal()).isEqualTo(3);
        assertThat(page.getRecords()).hasSize(2);
        assertThat(page.getRecords()).extracting(Note::getTitle)
                .containsExactly("newest", "middle");
    }

    @Test
    void listBreaksUpdatedAtTiesByNoteIdDesc() {
        User user = createUser();
        Note first = createNote(user, null, "tie-first", BASE_TIME, false);
        Note second = createNote(user, null, "tie-second", BASE_TIME, false);

        NoteListResponse response = noteService.list(user.getUserId(), null, null, null, 1, 20);

        assertThat(response.items())
                .extracting(NoteSummaryResponse::noteId)
                .containsExactly(second.getNoteId(), first.getNoteId());
    }

    @Test
    void softDeletedNotesAreExcludedByIsDeletedFilter() {
        User user = createUser();
        createNote(user, null, "active", BASE_TIME, false);
        createNote(user, null, "deleted", BASE_TIME, true);

        Long activeCount = noteMapper.selectCount(new LambdaQueryWrapper<Note>()
                .eq(Note::getUserId, user.getUserId())
                .eq(Note::getIsDeleted, false));

        assertThat(activeCount).isEqualTo(1L);
    }

    @Test
    void rootFolderNameIsUniquePerUser() {
        User user = createUser();
        createFolder(user, "duplicate");

        Folder second = new Folder();
        second.setUserId(user.getUserId());
        second.setName("duplicate");

        assertThatThrownBy(() -> folderMapper.insert(second))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void noteTagRowsAreDeletedByNoteId() {
        User user = createUser();
        Note note = createNote(user, null, "tagged", BASE_TIME, false);
        Tag tag = createTag(user, "java");

        NoteTag noteTag = new NoteTag();
        noteTag.setNoteId(note.getNoteId());
        noteTag.setTagId(tag.getTagId());
        noteTagMapper.insert(noteTag);

        int deleted = noteTagMapper.delete(new LambdaQueryWrapper<NoteTag>()
                .eq(NoteTag::getNoteId, note.getNoteId()));
        Long remaining = noteTagMapper.selectCount(new LambdaQueryWrapper<NoteTag>()
                .eq(NoteTag::getNoteId, note.getNoteId()));

        assertThat(deleted).isEqualTo(1);
        assertThat(remaining).isZero();
    }

    private User createUser() {
        User user = new User();
        user.setUsername("persist_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        user.setPasswordHash("x");
        user.setRole("STUDENT");
        userMapper.insert(user);
        return user;
    }

    private Folder createFolder(User user, String name) {
        Folder folder = new Folder();
        folder.setUserId(user.getUserId());
        folder.setName(name);
        folderMapper.insert(folder);
        return folder;
    }

    private Tag createTag(User user, String name) {
        Tag tag = new Tag();
        tag.setUserId(user.getUserId());
        tag.setName(name);
        tagMapper.insert(tag);
        return tag;
    }

    private Note createNote(User user, Long folderId, String title,
                            LocalDateTime updatedAt, boolean isDeleted) {
        Note note = new Note();
        note.setUserId(user.getUserId());
        note.setFolderId(folderId);
        note.setTitle(title);
        note.setContentMd("# " + title);
        note.setContentVersion(1);
        note.setIndexStatus("PENDING");
        note.setIsDeleted(isDeleted);
        note.setUpdatedAt(updatedAt);
        noteMapper.insert(note);
        return note;
    }
}
