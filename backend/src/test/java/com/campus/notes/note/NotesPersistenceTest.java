package com.campus.notes.note;

import static org.assertj.core.api.Assertions.assertThat;

import com.campus.notes.folder.Folder;
import com.campus.notes.folder.FolderMapper;
import com.campus.notes.tag.Tag;
import com.campus.notes.tag.TagMapper;
import com.campus.notes.user.User;
import com.campus.notes.user.UserMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class NotesPersistenceTest {

    @Autowired UserMapper userMapper;
    @Autowired FolderMapper folderMapper;
    @Autowired TagMapper tagMapper;
    @Autowired NoteMapper noteMapper;
    @Autowired NoteTagMapper noteTagMapper;

    @Test
    void schemaAndMappersWork() {
        User user = new User();
        user.setUsername("schema_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        user.setPasswordHash("x");
        user.setRole("STUDENT");
        userMapper.insert(user);

        Folder folder = new Folder();
        folder.setUserId(user.getUserId());
        folder.setName("root");
        folderMapper.insert(folder);

        Tag tag = new Tag();
        tag.setUserId(user.getUserId());
        tag.setName("java");
        tagMapper.insert(tag);

        Note note = new Note();
        note.setUserId(user.getUserId());
        note.setFolderId(folder.getFolderId());
        note.setTitle("first");
        note.setContentMd("# hello");
        note.setContentVersion(1);
        note.setIndexStatus("PENDING");
        note.setIsDeleted(false);
        noteMapper.insert(note);

        NoteTag noteTag = new NoteTag();
        noteTag.setNoteId(note.getNoteId());
        noteTag.setTagId(tag.getTagId());
        noteTagMapper.insert(noteTag);

        assertThat(noteMapper.selectById(note.getNoteId()).getTitle()).isEqualTo("first");
        assertThat(folderMapper.selectById(folder.getFolderId()).getParentId()).isNull();
    }
}
