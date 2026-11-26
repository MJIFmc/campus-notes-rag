package com.campus.notes.tag;

import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.tag.dto.CreateTagRequest;
import com.campus.notes.tag.dto.TagResponse;

@Service
public class TagService {

    private static final int MAX_NAME_LENGTH = 50;

    private final TagMapper tagMapper;

    public TagService(TagMapper tagMapper) {
        this.tagMapper = tagMapper;
    }

    public TagResponse create(Long userId, CreateTagRequest request) {
        String name = normalizeName(request.name());
        if (nameExists(userId, name)) {
            throw new BusinessException(ErrorCode.NAME_CONFLICT);
        }

        Tag tag = new Tag();
        tag.setUserId(userId);
        tag.setName(name);
        try {
            tagMapper.insert(tag);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.NAME_CONFLICT);
        }
        return toResponse(tag);
    }

    public List<TagResponse> list(Long userId) {
        return tagMapper.selectList(
                        Wrappers.<Tag>lambdaQuery()
                                .eq(Tag::getUserId, userId)
                                .orderByAsc(Tag::getName))
                .stream()
                .map(TagService::toResponse)
                .toList();
    }

    private boolean nameExists(Long userId, String name) {
        Long count = tagMapper.selectCount(
                Wrappers.<Tag>lambdaQuery()
                        .eq(Tag::getUserId, userId)
                        .eq(Tag::getName, name));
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

    private static TagResponse toResponse(Tag tag) {
        return new TagResponse(tag.getTagId(), tag.getName());
    }
}
