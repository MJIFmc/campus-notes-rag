package com.campus.notes.folder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.folder.dto.CreateFolderRequest;
import com.campus.notes.folder.dto.FolderResponse;

@ExtendWith(MockitoExtension.class)
class FolderServiceTest {

    @Mock
    FolderMapper folderMapper;

    @InjectMocks
    FolderService folderService;

    @Test
    void createRootFolder() {
        when(folderMapper.selectCount(any())).thenReturn(0L);
        when(folderMapper.insert(any(Folder.class))).thenAnswer(invocation -> {
            Folder folder = invocation.getArgument(0);
            folder.setFolderId(1L);
            return 1;
        });

        FolderResponse response = folderService.create(9L, new CreateFolderRequest("  root  ", null));

        assertThat(response.folderId()).isEqualTo(1L);
        assertThat(response.parentId()).isNull();
        assertThat(response.name()).isEqualTo("root");

        ArgumentCaptor<Folder> captor = ArgumentCaptor.forClass(Folder.class);
        verify(folderMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(9L);
        assertThat(captor.getValue().getParentId()).isNull();
        assertThat(captor.getValue().getName()).isEqualTo("root");
        verify(folderMapper, never()).selectOne(any());
    }

    @Test
    void createChildFolder() {
        when(folderMapper.selectOne(any())).thenReturn(folder(1L, null, "root"));
        when(folderMapper.selectCount(any())).thenReturn(0L);
        when(folderMapper.insert(any(Folder.class))).thenAnswer(invocation -> {
            Folder folder = invocation.getArgument(0);
            folder.setFolderId(2L);
            return 1;
        });

        FolderResponse response = folderService.create(9L, new CreateFolderRequest("child", 1L));

        assertThat(response.folderId()).isEqualTo(2L);
        assertThat(response.parentId()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("child");
    }

    @Test
    void createFolderAtMaxDepthAllowed() {
        // Parent chain 4 -> 3 -> 2 -> 1(root): the new folder is depth 5.
        when(folderMapper.selectOne(any()))
                .thenReturn(folder(4L, 3L, "d4"))
                .thenReturn(folder(3L, 2L, "d3"))
                .thenReturn(folder(2L, 1L, "d2"))
                .thenReturn(folder(1L, null, "root"));
        when(folderMapper.selectCount(any())).thenReturn(0L);
        when(folderMapper.insert(any(Folder.class))).thenAnswer(invocation -> {
            Folder folder = invocation.getArgument(0);
            folder.setFolderId(5L);
            return 1;
        });

        FolderResponse response = folderService.create(9L, new CreateFolderRequest("d5", 4L));

        assertThat(response.folderId()).isEqualTo(5L);
        assertThat(response.parentId()).isEqualTo(4L);
        assertThat(response.name()).isEqualTo("d5");
    }

    @Test
    void rejectsDepthSix() {
        // Parent chain 5 -> 4 -> 3 -> 2 -> 1(root): parent depth is 5, child would be depth 6.
        when(folderMapper.selectOne(any()))
                .thenReturn(folder(5L, 4L, "d5"))
                .thenReturn(folder(4L, 3L, "d4"))
                .thenReturn(folder(3L, 2L, "d3"))
                .thenReturn(folder(2L, 1L, "d2"))
                .thenReturn(folder(1L, null, "root"));

        assertThatThrownBy(() -> folderService.create(9L, new CreateFolderRequest("d6", 5L)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verify(folderMapper, never()).insert(any(Folder.class));
    }

    @Test
    void rejectsCyclicParentChain() {
        when(folderMapper.selectOne(any()))
                .thenReturn(folder(2L, 1L, "b"))
                .thenReturn(folder(1L, 2L, "a"))
                .thenReturn(folder(2L, 1L, "b"))
                .thenReturn(folder(1L, 2L, "a"))
                .thenReturn(folder(2L, 1L, "b"))
                .thenReturn(folder(1L, 2L, "a"));

        assertThatThrownBy(() -> folderService.create(9L, new CreateFolderRequest("loop", 2L)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verify(folderMapper, never()).insert(any(Folder.class));
    }

    @Test
    void rejectsDuplicateName() {
        when(folderMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> folderService.create(9L, new CreateFolderRequest("root", null)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.NAME_CONFLICT));

        verify(folderMapper, never()).insert(any(Folder.class));
    }

    @Test
    void mapsDuplicateKeyExceptionToNameConflict() {
        when(folderMapper.selectCount(any())).thenReturn(0L);
        when(folderMapper.insert(any(Folder.class))).thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> folderService.create(9L, new CreateFolderRequest("root", null)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.NAME_CONFLICT));
    }

    @Test
    void rejectsForeignParent() {
        when(folderMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> folderService.create(9L, new CreateFolderRequest("child", 99L)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));

        verify(folderMapper, never()).insert(any(Folder.class));
    }

    @Test
    void rejectsBlankName() {
        assertThatThrownBy(() -> folderService.create(9L, new CreateFolderRequest("   ", null)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verifyNoInteractions(folderMapper);
    }

    @Test
    void rejectsNameLongerThanFiftyChars() {
        assertThatThrownBy(() -> folderService.create(9L, new CreateFolderRequest("a".repeat(51), null)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID));

        verifyNoInteractions(folderMapper);
    }

    @Test
    void listsOnlyOwnFolders() {
        when(folderMapper.selectList(any())).thenReturn(List.of(
                folder(2L, null, "beta"),
                folder(1L, null, "alpha")));

        List<FolderResponse> responses = folderService.list(9L);

        assertThat(responses).containsExactly(
                new FolderResponse(2L, null, "beta"),
                new FolderResponse(1L, null, "alpha"));
    }

    private static Folder folder(Long folderId, Long parentId, String name) {
        Folder folder = new Folder();
        folder.setFolderId(folderId);
        folder.setUserId(9L);
        folder.setParentId(parentId);
        folder.setName(name);
        return folder;
    }
}
