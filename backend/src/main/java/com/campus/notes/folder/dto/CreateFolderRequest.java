/**
 * 文件作用：创建文件夹接口的请求体 record，携带文件夹名称与可选的父文件夹 ID。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 作为不可变 record，由 Jackson 依据组件名反序列化 JSON 请求体。
 * 2. name 上的 @NotBlank 与 @Size(max = 50) 在 Controller 的 @Valid 处触发校验，先于业务层拦截空值与超长名称。
 * 3. parentId 允许为 null，表示创建根级文件夹；非空时由 FolderService 校验父文件夹归属与层级深度。
 */
package com.campus.notes.folder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateFolderRequest(
        @NotBlank @Size(max = 50) String name,
        Long parentId) {
}
