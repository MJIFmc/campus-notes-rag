/**
 * 文件作用：文件删除接口的响应体，向前端返回本次删除是否成功。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 定义为单字段 record，字段 deleted 表示删除结果，由 FileStorageService.delete 在完成校验与清理后构造。
 * 2. 作为 ApiResponse<FileDeleteResponse> 的负载由 FileController 直接返回，结构固定、无需额外转换。
 * 3. 仅承载结果标志，不暴露磁盘路径等内部信息，避免泄露存储细节。
 */
package com.campus.notes.file.dto;

public record FileDeleteResponse(boolean deleted) {
}
