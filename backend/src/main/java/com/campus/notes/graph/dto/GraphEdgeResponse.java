/**
 * 文件作用：承载知识图谱中一条有向边的两个端点，作为 /api/graph 响应的边集合元素。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. record 只声明 sourceNoteId 与 targetNoteId 两个字段，由编译器生成构造器与访问器，自身不含业务逻辑。
 * 2. 两个 Long 字段都标 @JsonSerialize(using = ToStringSerializer.class)，序列化为字符串，防止前端 JS 大整数精度丢失。
 * 3. 实例由 GraphService 依据 NoteLink 构造，只保留两端都属于当前用户有效节点的边。
 */
package com.campus.notes.graph.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record GraphEdgeResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long sourceNoteId,
        @JsonSerialize(using = ToStringSerializer.class) Long targetNoteId) {
}
