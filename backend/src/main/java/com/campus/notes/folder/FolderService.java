package com.campus.notes.folder;

import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.folder.dto.CreateFolderRequest;
import com.campus.notes.folder.dto.FolderResponse;

@Service
public class FolderService {

    private static final int MAX_DEPTH = 5;
    private static final int MAX_NAME_LENGTH = 50;

    private final FolderMapper folderMapper;

    public FolderService(FolderMapper folderMapper) {
        this.folderMapper = folderMapper;
    }

    public FolderResponse create(Long userId, CreateFolderRequest request) {
        String name = normalizeName(request.name());
        Long parentId = request.parentId();

        int depth = 1;
        if (parentId != null) {
            depth = depthOf(userId, requireOwnedFolder(userId, parentId)) + 1;
        }
        if (depth > MAX_DEPTH) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }
        if (nameExists(userId, parentId, name)) {
            throw new BusinessException(ErrorCode.NAME_CONFLICT);
        }

        Folder folder = new Folder();
        folder.setUserId(userId);
        folder.setParentId(parentId);
        folder.setName(name);
        try {
            folderMapper.insert(folder);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.NAME_CONFLICT);
        }
        return toResponse(folder);
    }

    public List<FolderResponse> list(Long userId) {
        return folderMapper.selectList(
                        Wrappers.<Folder>lambdaQuery()
                                .eq(Folder::getUserId, userId)
                                .orderByAsc(Folder::getName))
                .stream()
                .map(FolderService::toResponse)
                .toList();
    }

    private Folder requireOwnedFolder(Long userId, Long folderId) {
        Folder folder = folderMapper.selectOne(
                Wrappers.<Folder>lambdaQuery()
                        .eq(Folder::getFolderId, folderId)
                        .eq(Folder::getUserId, userId));
        if (folder == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return folder;
    }

    /**
     * Computes the depth of an already-owned folder (root = 1). Walks the parent chain at
     * most {@link #MAX_DEPTH} times so a cyclic parent chain cannot loop forever; a chain
     * longer than the maximum depth is rejected as PARAM_INVALID.
     */
    private int depthOf(Long userId, Folder folder) {
        int depth = 1;
        Folder current = folder;
        for (int i = 0; i < MAX_DEPTH; i++) {
            Long parentId = current.getParentId();
            if (parentId == null) {
                return depth;
            }
            current = requireOwnedFolder(userId, parentId);
            depth++;
        }
        throw new BusinessException(ErrorCode.PARAM_INVALID);
    }

    private boolean nameExists(Long userId, Long parentId, String name) {
        var query = Wrappers.<Folder>lambdaQuery()
                .eq(Folder::getUserId, userId)
                .eq(Folder::getName, name);
        if (parentId == null) {
            query.isNull(Folder::getParentId);
        } else {
            query.eq(Folder::getParentId, parentId);
        }
        Long count = folderMapper.selectCount(query);
        return count != null && count > 0;
    }

    private static String normalizeName(String name) {
        if (name == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }
        return trimmed;
    }

    private static FolderResponse toResponse(Folder folder) {
        return new FolderResponse(folder.getFolderId(), folder.getParentId(), folder.getName());
    }
}
