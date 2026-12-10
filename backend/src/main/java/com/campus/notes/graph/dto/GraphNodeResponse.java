/**
 * 文件作用：承载知识图谱中一个笔记节点的基础信息，作为 /api/graph 响应的节点集合元素。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. record 声明 noteId、title、folderId 三个字段，由编译器生成构造器与访问器，不含业务逻辑。
 * 2. noteId 与 folderId 标 @JsonSerialize(using = ToStringSerializer.class) 输出为字符串，避免前端 JS 大整数精度丢失。
 * 3. title 原样输出，供前端渲染节点标签；folderId 用于前端按文件夹着色或分组。
 * 4. 实例由 GraphService 从未删除的 Note 实体映射而来，不直接暴露实体自身。
 */
package com.campus.notes.graph.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record GraphNodeResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId) {
}
