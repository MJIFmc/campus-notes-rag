/**
 * 文件作用：标签的对外响应对象，向客户端暴露标签 ID 与名称两项信息
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以 record 定义不可变响应结构，包含 tagId 与 name 两个字段，由 TagService.toResponse 从 Tag 实体映射生成。
 * 2. tagId 上使用 @JsonSerialize(using = ToStringSerializer.class) 将 Long 序列化为字符串，避免前端 JavaScript 大整数精度丢失。
 * 3. 刻意不暴露 userId、createdAt、updatedAt 等内部字段，减少信息泄露并保持接口输出稳定。
 */
package com.campus.notes.tag.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record TagResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long tagId,
        String name) {
}
