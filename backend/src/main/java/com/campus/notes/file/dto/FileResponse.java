/**
 * 文件作用：单个文件对外的元数据视图，用于上传返回与列表展示。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 定义 record 承载 fileId、name、contentType、size、createdAt，由 FileStorageService.toResponse 从 FileAsset 映射生成。
 * 2. fileId 标注 @JsonSerialize(using = ToStringSerializer.class)，把 Long 序列化成字符串，防止前端 JS 大整数精度丢失。
 * 3. 只暴露展示所需字段，不下发 userId 与磁盘 storedName，避免泄露归属和存储布局。
 */
package com.campus.notes.file.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDateTime;

public record FileResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long fileId,
        String name,
        String contentType,
        long size,
        LocalDateTime createdAt) {
}
