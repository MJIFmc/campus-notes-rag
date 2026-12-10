/**
 * 文件作用：文件夹对外返回的视图对象 record，仅暴露 ID、父 ID 与名称，避免泄露 userId 等内部字段。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. folderId 与 parentId 上加 @JsonSerialize(using = ToStringSerializer.class)，把 Long 序列化为字符串，防止前端 JS 大整数精度丢失。
 * 2. parentId 可为 null，表示该文件夹位于根层级。
 * 3. 实例由 FolderService.toResponse 从 Folder 实体转换生成，record 本身不含逻辑。
 */
package com.campus.notes.folder.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

public record FolderResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long folderId,
        @JsonSerialize(using = ToStringSerializer.class) Long parentId,
        String name) {
}
