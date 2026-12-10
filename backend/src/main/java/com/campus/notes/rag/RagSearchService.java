/**
 * 文件作用：实现语义检索的计算与结果组装，并提供索引状态统计和全量重建的触发逻辑。
 * 所属层次：业务层（Service）
 * 代码逻辑：
 * 1. search() 先做边界校验：topK 必须落在 1~20，query 去空白后不能为空，否则抛 PARAM_INVALID；随后把查询文本向量化并校验返回单条有效向量。
 * 2. 只保留当前用户 indexStatus=INDEXED 的未删除笔记，再按 userId 读取其全部分块，逐块跳过非本人、笔记未命中或向量缺失/长度不一致的数据，用余弦相似度算分，异常解析仅 warn 跳过；最后按 score 倒序截取 topK。
 * 3. settings() 统计该用户笔记总数与 PENDING/PROCESSING/INDEXED/FAILED 各状态数量，并带上 provider、baseUrl、model、dimension 供前端展示。
 * 4. reindex() 标注 @Transactional，把该用户全部未删除笔记状态批量置为 PENDING（用 setSql("updated_at = updated_at") 避免误触发时间更新）后发布 NoteReindexAllEvent 异步重建，返回待重建数量。
 * 5. activeNotes() 统一以 userId + isDeleted=false 查询做用户隔离与软删除过滤，cosine() 对维度不等、空向量分别抛异常或返回 0。
 */
package com.campus.notes.rag;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import com.campus.notes.note.Note;
import com.campus.notes.note.NoteMapper;
import com.campus.notes.rag.dto.RagReindexResponse;
import com.campus.notes.rag.dto.RagSearchResponse;
import com.campus.notes.rag.dto.RagSearchResultResponse;
import com.campus.notes.rag.dto.RagSettingsResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RagSearchService {

    private static final Logger log = LoggerFactory.getLogger(RagSearchService.class);
    private static final int MIN_TOP_K = 1;
    private static final int MAX_TOP_K = 20;
    private static final String PENDING = "PENDING";
    private static final String PROCESSING = "PROCESSING";
    private static final String INDEXED = "INDEXED";
    private static final String FAILED = "FAILED";

    private final NoteMapper noteMapper;
    private final NoteChunkMapper noteChunkMapper;
    private final EmbeddingClient embeddingClient;
    private final EmbeddingProperties properties;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public RagSearchService(NoteMapper noteMapper, NoteChunkMapper noteChunkMapper,
                            EmbeddingClient embeddingClient, EmbeddingProperties properties,
                            ObjectMapper objectMapper, ApplicationEventPublisher eventPublisher) {
        this.noteMapper = noteMapper;
        this.noteChunkMapper = noteChunkMapper;
        this.embeddingClient = embeddingClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    public RagSearchResponse search(Long userId, String query, int topK) {
        if (topK < MIN_TOP_K || topK > MAX_TOP_K) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID);
        }

        List<float[]> queryEmbeddings = embeddingClient.embed(List.of(normalizedQuery));
        if (queryEmbeddings == null || queryEmbeddings.size() != 1
                || queryEmbeddings.get(0) == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "语义检索服务返回了无效的查询向量");
        }
        float[] queryVector = queryEmbeddings.get(0);

        Map<Long, Note> activeNotes = activeNotes(userId).stream()
                .filter(note -> INDEXED.equals(note.getIndexStatus()))
                .collect(Collectors.toMap(Note::getNoteId, Function.identity(),
                        (left, right) -> left));
        if (activeNotes.isEmpty()) {
            return new RagSearchResponse(List.of());
        }

        List<NoteChunk> chunks = noteChunkMapper.selectList(Wrappers.<NoteChunk>lambdaQuery()
                .eq(NoteChunk::getUserId, userId)
                .orderByAsc(NoteChunk::getNoteId)
                .orderByAsc(NoteChunk::getChunkIndex));
        if (chunks == null || chunks.isEmpty()) {
            return new RagSearchResponse(List.of());
        }

        List<RagSearchResultResponse> results = new ArrayList<>();
        for (NoteChunk chunk : chunks) {
            if (!userId.equals(chunk.getUserId())) {
                continue;
            }
            Note note = activeNotes.get(chunk.getNoteId());
            if (note == null || chunk.getEmbedding() == null) {
                continue;
            }
            float[] storedVector = readVector(chunk);
            if (storedVector == null || storedVector.length != queryVector.length) {
                continue;
            }
            try {
                results.add(new RagSearchResultResponse(
                        note.getNoteId(),
                        note.getTitle(),
                        chunk.getHeading(),
                        chunk.getContent(),
                        cosine(queryVector, storedVector)));
            } catch (IllegalArgumentException ex) {
                log.warn("Skipping malformed embedding for chunk {}", chunk.getChunkId());
            }
        }

        List<RagSearchResultResponse> topResults = results.stream()
                .sorted(Comparator.comparingDouble(RagSearchResultResponse::score).reversed())
                .limit(topK)
                .toList();
        return new RagSearchResponse(topResults);
    }

    public RagSettingsResponse settings(Long userId) {
        List<Note> notes = activeNotes(userId);
        long indexed = 0;
        long pending = 0;
        long processing = 0;
        long failed = 0;
        for (Note note : notes) {
            String status = note.getIndexStatus();
            if (INDEXED.equals(status)) {
                indexed++;
            } else if (PENDING.equals(status)) {
                pending++;
            } else if (PROCESSING.equals(status)) {
                processing++;
            } else if (FAILED.equals(status)) {
                failed++;
            }
        }
        return new RagSettingsResponse(
                properties.getProvider(),
                properties.getBaseUrl(),
                properties.getModel(),
                properties.getDimension(),
                notes.size(),
                indexed,
                pending,
                processing,
                failed);
    }

    @Transactional
    public RagReindexResponse reindex(Long userId) {
        List<Note> notes = activeNotes(userId);
        if (notes.isEmpty()) {
            return new RagReindexResponse(0);
        }

        List<Long> noteIds = notes.stream().map(Note::getNoteId).toList();
        Note pending = new Note();
        pending.setIndexStatus(PENDING);
        noteMapper.update(pending, Wrappers.<Note>lambdaUpdate()
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false)
                .in(Note::getNoteId, noteIds)
                .setSql("updated_at = updated_at"));
        eventPublisher.publishEvent(new NoteReindexAllEvent(userId));
        return new RagReindexResponse(noteIds.size());
    }

    public static double cosine(float[] left, float[] right) {
        if (left == null || right == null || left.length != right.length) {
            throw new IllegalArgumentException("Vectors must be non-null and have equal dimensions");
        }
        double dot = 0;
        double leftNorm = 0;
        double rightNorm = 0;
        for (int i = 0; i < left.length; i++) {
            dot += (double) left[i] * right[i];
            leftNorm += (double) left[i] * left[i];
            rightNorm += (double) right[i] * right[i];
        }
        if (leftNorm == 0 || rightNorm == 0) {
            return 0;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private List<Note> activeNotes(Long userId) {
        List<Note> notes = noteMapper.selectList(Wrappers.<Note>lambdaQuery()
                .eq(Note::getUserId, userId)
                .eq(Note::getIsDeleted, false));
        return notes == null ? List.of() : notes;
    }

    private float[] readVector(NoteChunk chunk) {
        try {
            return objectMapper.readValue(chunk.getEmbedding(), float[].class);
        } catch (Exception ex) {
            log.warn("Skipping unreadable embedding for chunk {}", chunk.getChunkId());
            return null;
        }
    }
}
