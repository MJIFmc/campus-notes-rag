/**
 * 文件作用：定义笔记链接的轻量响应结构，用于表示一条出链或反向链接指向的目标笔记。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 仅保留 noteId 与 title 两个字段，作为笔记详情中 outgoingLinks、backlinks 的元素类型。
 * 2. noteId 通过 @JsonSerialize(ToStringSerializer) 序列化为字符串，防止前端精度丢失。
 * 3. 不包含正文内容，避免详情响应因链接展开而体积膨胀；由 Service 从链接表关联查询后填充。
 */
package com.campus.notes.note.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteLinkResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title) {
}
