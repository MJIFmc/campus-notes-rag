/**
 * 文件作用：定义笔记列表项的精简展示结构，用于分页列表只输出摘要信息而不加载完整正文。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 作为 NoteListResponse.items 的元素类型，由 Service 将实体裁剪为 noteId、title、folderId 等字段。
 * 2. noteId、folderId 经 @JsonSerialize(ToStringSerializer) 转字符串，规避前端大整数精度丢失。
 * 3. updatedAt 直接输出 LocalDateTime，由全局 Jackson 时间格式配置统一序列化。
 * 4. version 供列表跳转详情后的编辑操作携带，配合后端乐观锁做并发校验。
 */
package com.campus.notes.note.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteSummaryResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        LocalDateTime updatedAt,
        Integer version) {
}
