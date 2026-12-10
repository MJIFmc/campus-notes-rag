/**
 * 文件作用：定义笔记标签的精简响应结构，用于详情页展示某条笔记所挂的标签。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 仅保留 tagId 与 name 两个字段，作为 NoteDetailResponse.tags 的元素类型。
 * 2. tagId 通过 @JsonSerialize(ToStringSerializer) 序列化为字符串，防止前端 Long 精度丢失。
 * 3. 由 Service 关联查询标签表后填充，不暴露标签的审计字段与内部排序信息。
 */
package com.campus.notes.note.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteTagResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long tagId,
        String name) {
}
