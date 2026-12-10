/**
 * 文件作用：定义笔记详情接口的响应体，聚合笔记正文、版本号、索引状态、标签以及双向链接信息。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 由 Service 在查询笔记主体后，依次装配标签列表、出链 outgoingLinks 与反向链接 backlinks 后返回。
 * 2. noteId、folderId 均使用 @JsonSerialize(ToStringSerializer) 输出字符串，规避前端 Long 精度丢失。
 * 3. version 字段用于前端编辑时回传，配合 Service 层乐观锁校验并发修改冲突。
 * 4. indexStatus 暴露该笔记在向量/全文索引中的状态，便于前端展示索引进度或失败提示。
 * 5. 标签与链接嵌套复用 NoteTagResponse、NoteLinkResponse，避免详情结构重复定义。
 */
package com.campus.notes.note.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteDetailResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        String contentMd,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        Integer version,
        String indexStatus,
        List<NoteTagResponse> tags,
        List<NoteLinkResponse> outgoingLinks,
        List<NoteLinkResponse> backlinks) {
}
