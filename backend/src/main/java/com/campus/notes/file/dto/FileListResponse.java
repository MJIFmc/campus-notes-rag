/**
 * 文件作用：文件列表接口的响应包装，用 items 字段承载当前用户的文件元数据集合。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 定义为持有 List<FileResponse> 的 record，由 FileController.list 包裹服务层查询结果构造。
 * 2. 采用对象包裹而非裸数组，便于后续在同一响应中扩展总数、分页等字段而不破坏契约。
 * 3. 列表内容已在服务层按 userId 过滤并倒序排列，本对象只负责结构承载。
 */
package com.campus.notes.file.dto;

import java.util.List;

public record FileListResponse(List<FileResponse> items) {
}
