/**
 * 文件作用：定义「新建笔记」接口的请求体结构，承载标题、Markdown 正文、所属文件夹与标签列表。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 以 record 声明不可变请求体，由 Spring MVC 在 Controller 入参处反序列化并触发 Jakarta Validation 校验。
 * 2. title 标注 @NotBlank 且 @Size(max = 200)，保证标题非空且不超出数据库列长度。
 * 3. contentMd 限制 @Size(max = 100000)，防止超长正文写入导致存储与索引压力。
 * 4. folderId 用 @JsonSerialize(ToStringSerializer) 把 Long 序列化为字符串，避免前端 JS 大整数精度丢失。
 * 5. tagIds 限制最多 20 个标签，控制关联写入量；其余业务校验与用户隔离由 Service 层完成。
 */
package com.campus.notes.note.dto;

import java.util.List;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateNoteRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 100000) String contentMd,
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        @Size(max = 20) List<Long> tagIds) {
}
