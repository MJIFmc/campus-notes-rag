/**
 * 文件作用：单条语义检索命中结果，描述某个笔记片段及其与查询的相似度得分。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. noteId 使用 Jackson 的 ToStringSerializer 序列化为字符串，避免前端 JS 大整数精度丢失。
 * 2. 由 RagSearchService.search 在按 userId 校验分块归属、比对向量维度通过后构造，score 为余弦相似度。
 * 3. 结果按 score 倒序排序并截断 topK；AiChatService 读取 title、heading、content 组装提示词。
 */
package com.campus.notes.rag.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record RagSearchResultResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        String heading,
        String content,
        double score) {
}
