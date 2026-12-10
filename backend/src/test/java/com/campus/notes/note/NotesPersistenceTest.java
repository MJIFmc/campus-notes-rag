/**
 * 文件作用：以 @SpringBootTest 启动完整容器并连接真实数据库，验证笔记相关表结构、MyBatis-Plus Mapper 与 NoteService 查询在持久层的真实行为。
 * 所属层次：测试层（JUnit 测试）
 * 代码逻辑：
 * 1. 类上同时标注 @SpringBootTest 与 @Transactional，每个用例结束后事务回滚，避免测试数据污染数据库；通过 @Autowired 注入 User/Folder/Tag/Note/NoteTag 的 Mapper 及 NoteService。
 * 2. 用例内先调用 createUser/createFolder/createTag/createNote 私有工厂造数据（用户名拼接 12 位 UUID 片段保证唯一），再断言 selectById 与关联表插入确实生效。
 * 3. 验证分页：selectPage 按 updated_at DESC 返回且 total 为全量条数；同时验证 updated_at 相同时 NoteService.list 以 note_id DESC 兜底，保证排序稳定不抖动。
 * 4. 验证软删除：is_deleted 为 true 的笔记被查询条件排除；验证唯一约束：同一用户重复插入同名文件夹会抛 DuplicateKeyException。
 * 5. 验证 note_tag 关联可按 note_id 批量删除，并断言删除条数与删除后的剩余条数。
 */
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
