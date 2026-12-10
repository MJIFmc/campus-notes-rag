/**
 * 文件作用：绑定 application 配置中 file.* 前缀的文件存储参数，集中管理上传目录与各项限额。
 * 所属层次：配置层（@Configuration/@ConfigurationProperties）
 * 代码逻辑：
 * 1. 使用 @ConfigurationProperties(prefix = "file") 接收外部配置，并由 FileConfig 的 @EnableConfigurationProperties 完成注册。
 * 2. 字段带默认值：uploadDir=uploads、单文件 20MB、最多 100 个文件、总容量 500MB。
 * 3. allowedExtensions 默认限定 pdf/docx/txt/md/png/jpg/jpeg/webp，作为上传白名单的类型来源。
 * 4. 提供完整 getter/setter 以便 Spring Boot 宽松绑定覆盖默认值，服务层只读使用这些参数做校验。
 */
package com.campus.notes.file;

import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "file")
public class FileStorageProperties {

    private Path uploadDir = Path.of("uploads");
    private long maxSizeBytes = 20 * 1024 * 1024;
    private int maxFileCount = 100;
    private long maxTotalBytes = 500L * 1024 * 1024;
    private List<String> allowedExtensions = List.of(
            "pdf", "docx", "txt", "md", "png", "jpg", "jpeg", "webp");

    public Path getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(Path uploadDir) {
        this.uploadDir = uploadDir;
    }

    public long getMaxSizeBytes() {
        return maxSizeBytes;
    }

    public void setMaxSizeBytes(long maxSizeBytes) {
        this.maxSizeBytes = maxSizeBytes;
    }

    public int getMaxFileCount() {
        return maxFileCount;
    }

    public void setMaxFileCount(int maxFileCount) {
        this.maxFileCount = maxFileCount;
    }

    public long getMaxTotalBytes() {
        return maxTotalBytes;
    }

    public void setMaxTotalBytes(long maxTotalBytes) {
        this.maxTotalBytes = maxTotalBytes;
    }

    public List<String> getAllowedExtensions() {
        return allowedExtensions;
    }

    public void setAllowedExtensions(List<String> allowedExtensions) {
        this.allowedExtensions = allowedExtensions;
    }
}
