/**
 * 文件作用：笔记双向链接服务，解析正文中的 Wiki 链接，在笔记保存时重建出链并在详情查询时组装出链与反向链接
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. rebuild 先按 userId 与 sourceNoteId 删除旧链接，再调用 WikiLinkParser 解析出全部目标标题。
 * 2. resolve 按标题检索当前用户未删除的笔记，支持「文件夹/标题」形式按目录路径过滤，并优先匹配同文件夹笔记来消歧。
 * 3. 标题找不到或命中多篇时不抛异常，而是收集为中文警告文本返回，实现异常降级；并用 Set 去重避免重复插入链接。
 * 4. getLinks 分别查出链与入链后批量加载未删除的目标笔记（用户隔离），出链按查询顺序返回，反向链接按 updatedAt 降序、noteId 倒序排列。
 * 5. folderPath 递归回溯父目录并用 Map 缓存已算路径，避免重复计算与重复遍历。
 */
package com.campus.notes.note;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.folder.Folder;
import com.campus.notes.folder.FolderMapper;
import com.campus.notes.note.dto.NoteLinkResponse;

@Service
public class NoteLinkService {

    private final NoteLinkMapper noteLinkMapper;
    private final NoteMapper noteMapper;
    private final FolderMapper folderMapper;
    private final WikiLinkParser parser;

    public NoteLinkService(NoteLinkMapper noteLinkMapper, NoteMapper noteMapper,
                           FolderMapper folderMapper, WikiLinkParser parser) {
        this.noteLinkMapper = noteLinkMapper;
        this.noteMapper = noteMapper;
        this.folderMapper = folderMapper;
        this.parser = parser;
    }

    /**
     * Rebuilds the outgoing links of a note and returns human-readable
     * warnings for targets that are missing or ambiguous.
     */
    public List<String> rebuild(Long userId, Long sourceNoteId, Long sourceFolderId,
                                String contentMd) {
        noteLinkMapper.delete(Wrappers.<NoteLink>lambdaQuery()
                .eq(NoteLink::getUserId, userId)
                .eq(NoteLink::getSourceNoteId, sourceNoteId));

        List<String> targets = parser.parse(contentMd);
        if (targets.isEmpty()) {
            return List.of();
        }

        List<Folder> folders = folderMapper.selectList(Wrappers.<Folder>lambdaQuery()
                .eq(Folder::getUserId, userId));
        Map<Long, Folder> folderById = folders.stream()
                .collect(Collectors.toMap(Folder::getFolderId, folder -> folder));
        Map<Long, String> folderPaths = new HashMap<>();
        Set<Long> linkedTargets = new HashSet<>();
        LinkedHashSet<String> warnings = new LinkedHashSet<>();

        for (String target : targets) {
            Resolution resolution = resolve(userId, sourceFolderId, target, folderById, folderPaths);
            if (resolution.targetNoteId() != null
                    && !Objects.equals(sourceNoteId, resolution.targetNoteId())
                    && linkedTargets.add(resolution.targetNoteId())) {
                NoteLink link = new NoteLink();
                link.setUserId(userId);
                link.setSourceNoteId(sourceNoteId);
                link.setTargetNoteId(resolution.targetNoteId());
                noteLinkMapper.insert(link);
            }
            if (resolution.warning() != null) {
                warnings.add(resolution.warning());
            }
        }
        return List.copyOf(warnings);
    }

    public NoteLinks getLinks(Long userId, Long noteId) {
        List<NoteLink> outgoing = noteLinkMapper.selectList(Wrappers.<NoteLink>lambdaQuery()
                .eq(NoteLink::getUserId, userId)
                .eq(NoteLink::getSourceNoteId, noteId));
        List<NoteLink> incoming = noteLinkMapper.selectList(Wrappers.<NoteLink>lambdaQuery()
                .eq(NoteLink::getUserId, userId)
                .eq(NoteLink::getTargetNoteId, noteId));

        Set<Long> noteIds = new HashSet<>();
        outgoing.forEach(link -> noteIds.add(link.getTargetNoteId()));
        incoming.forEach(link -> noteIds.add(link.getSourceNoteId()));
        if (noteIds.isEmpty()) {
            return NoteLinks.empty();
        }

        Map<Long, Note> notesById = noteMapper.selectList(Wrappers.<Note>lambdaQuery()
                        .eq(Note::getUserId, userId)
                        .eq(Note::getIsDeleted, false)
                        .in(Note::getNoteId, noteIds))
                .stream()
                .collect(Collectors.toMap(Note::getNoteId, note -> note));

        List<NoteLinkResponse> outgoingLinks = new ArrayList<>();
        for (NoteLink link : outgoing) {
            Note target = notesById.get(link.getTargetNoteId());
            if (target != null) {
                outgoingLinks.add(new NoteLinkResponse(target.getNoteId(), target.getTitle()));
            }
        }

        List<NoteLinkResponse> backlinks = incoming.stream()
                .map(link -> notesById.get(link.getSourceNoteId()))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Note::getUpdatedAt,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed()
                        .thenComparing(Note::getNoteId, Comparator.reverseOrder()))
                .map(note -> new NoteLinkResponse(note.getNoteId(), note.getTitle()))
                .toList();

        return new NoteLinks(outgoingLinks, backlinks);
    }

    private Resolution resolve(Long userId, Long sourceFolderId, String target,
                               Map<Long, Folder> folderById, Map<Long, String> folderPaths) {
        int slash = target.lastIndexOf('/');
        String linkedFolderPath = slash >= 0 ? target.substring(0, slash).trim() : null;
        String title = (slash >= 0 ? target.substring(slash + 1) : target).trim();
        if (title.isEmpty()) {
            return Resolution.warning("未找到笔记：" + target);
        }

        List<Note> candidates = noteMapper.selectList(Wrappers.<Note>lambdaQuery()
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false)
                .eq(Note::getTitle, title));

        if (linkedFolderPath != null) {
            String wantedPath = linkedFolderPath;
            candidates = candidates.stream()
                    .filter(note -> wantedPath.equalsIgnoreCase(folderPath(note.getFolderId(),
                            folderById, folderPaths)))
                    .toList();
        }

        if (candidates.isEmpty()) {
            return Resolution.warning("未找到笔记：" + target);
        }
        if (candidates.size() == 1) {
            return Resolution.link(candidates.get(0).getNoteId());
        }
        if (linkedFolderPath == null) {
            List<Note> sameFolder = candidates.stream()
                    .filter(note -> Objects.equals(note.getFolderId(), sourceFolderId))
                    .toList();
            if (sameFolder.size() == 1) {
                return Resolution.link(sameFolder.get(0).getNoteId());
            }
        }
        return Resolution.warning("标题「" + title + "」对应多篇笔记，请使用 [[文件夹/" + title + "]]");
    }

    private String folderPath(Long folderId, Map<Long, Folder> folderById,
                              Map<Long, String> folderPaths) {
        if (folderId == null) {
            return "";
        }
        String cached = folderPaths.get(folderId);
        if (cached != null) {
            return cached;
        }
        Folder folder = folderById.get(folderId);
        if (folder == null) {
            return "";
        }
        String parent = folderPath(folder.getParentId(), folderById, folderPaths);
        String path = parent.isEmpty() ? folder.getName() : parent + "/" + folder.getName();
        folderPaths.put(folderId, path);
        return path;
    }

    private record Resolution(Long targetNoteId, String warning) {
        static Resolution link(Long targetNoteId) {
            return new Resolution(targetNoteId, null);
        }

        static Resolution warning(String warning) {
            return new Resolution(null, warning);
        }
    }

    public record NoteLinks(List<NoteLinkResponse> outgoingLinks,
                            List<NoteLinkResponse> backlinks) {
        public static NoteLinks empty() {
            return new NoteLinks(List.of(), List.of());
        }
    }
}
