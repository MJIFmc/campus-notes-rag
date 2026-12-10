/**
 * 文件作用：定义笔记分页列表接口的响应体，包装当前页数据、总条数与页码。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. items 复用 NoteSummaryResponse 列表，只返回列表页所需的摘要字段而非完整正文。
 * 2. total 为满足查询条件的总记录数，page 回显当前页码，供前端计算总页数与翻页控件。
 * 3. 由 Service 在分页查询后组装，保证 items 与 total 出自同一查询条件（含用户隔离条件）。
 */
package com.campus.notes.note.dto;

import java.util.List;

public record NoteListResponse(List<NoteSummaryResponse> items, long total, int page) {
}
