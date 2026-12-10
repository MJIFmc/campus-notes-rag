/**
 * 文件作用：文件夹列表接口的响应体 record，用 items 字段统一包裹返回的文件夹集合。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 仅持有一个 List<FolderResponse> items 组件，保持列表响应结构可扩展，前端按 items 取值。
 * 2. 由 FolderController.list 在拿到 FolderService 返回的列表后包装构造，不包含任何业务处理。
 */
package com.campus.notes.folder.dto;

import java.util.List;

public record FolderListResponse(List<FolderResponse> items) {
}
