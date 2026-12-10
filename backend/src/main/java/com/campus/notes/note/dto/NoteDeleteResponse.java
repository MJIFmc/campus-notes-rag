/**
 * 文件作用：定义删除笔记接口的响应体，仅回传删除是否成功，供前端判断操作结果。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以单字段 record 承载 deleted 布尔值，由 Service 完成软删除后组装并返回给 Controller。
 * 2. 刻意不暴露笔记内容与内部 ID，删除结果只表达「是否删除成功」这一语义，减少信息外泄。
 * 3. 不携带校验注解，属于纯出参结构，由 Jackson 直接序列化为 JSON。
 */
package com.campus.notes.note.dto;

public record NoteDeleteResponse(boolean deleted) {
}
