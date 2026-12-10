/**
 * 文件作用：定义保存笔记（新建/更新）后的响应体，回传笔记 ID、新版本号、索引状态与链接告警。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 保存成功后由 Service 填充 noteId 与递增后的 version，前端据此维护乐观锁版本号。
 * 2. indexStatus 表示本次保存触发的索引任务状态，便于前端轮询或提示「索引中」。
 * 3. linkWarnings 收集解析标记链接时产生的非致命告警（如目标笔记不存在），不影响保存主流程。
 * 4. noteId 使用 @JsonSerialize(ToStringSerializer) 输出字符串，避免前端 Long 精度丢失。
 */
package com.campus.notes.note.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record NoteSaveResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long noteId,
        Integer version,
        String indexStatus,
        List<String> linkWarnings) {
}
