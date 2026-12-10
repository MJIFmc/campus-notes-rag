/**
 * 文件作用：AI 回答引用的单条笔记来源，供前端渲染引文卡片并与回答中的编号对应
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. noteId 通过 @JsonSerialize(ToStringSerializer) 序列化为字符串，防止前端 Long 精度丢失。
 * 2. title/heading/score 分别为来源笔记标题、章节标题与检索相似度得分，标题与章节已在业务层截断。
 */
package com.campus.notes.ai.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record AiSourceResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        String title,
        String heading,
        double score) {
}
