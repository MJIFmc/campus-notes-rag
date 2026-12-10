/**
 * 文件作用：下载场景的内部传输对象，把磁盘资源与响应所需的文件名、类型、长度一起从服务层传给控制层。
 * 所属层次：数据传输对象（DTO/record）
 * 代码逻辑：
 * 1. 由 FileStorageService.download 在完成归属校验与真实路径校验后构造，携带 FileSystemResource。
 * 2. 字段 originalName 供 Controller 生成 UTF-8 编码的 Content-Disposition 附件名，contentType/contentLength 用于设置响应头。
 * 3. 作为内部对象不经 JSON 序列化，只用于 Controller 组装 ResponseEntity，因此不会暴露文件系统路径。
 */
package com.campus.notes.file.dto;

import org.springframework.core.io.Resource;

public record FileDownload(
        Resource resource,
        String originalName,
        String contentType,
        long contentLength) {
}
