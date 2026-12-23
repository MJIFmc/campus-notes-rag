/**
 * 文件作用：映射 file_asset 表，持久化用户上传文件的元数据（原文件名、存储名、类型、大小、归属用户）。
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 通过 @TableName("file_asset") 绑定表名，@TableId 指定主键 file_id 采用数据库自增（IdType.AUTO）。
 * 2. 冗余保存 userId，作为文件归属与用户隔离的唯一依据，查询、删除均按该字段过滤。
 * 3. 同时保留 originalName（用户可见原名）与 storedName（UUID 生成名），避免同名覆盖与路径注入。
 * 4. 用 @Data 生成 getter/setter，供 MyBatis-Plus 反射填充与 Service 层构造实体使用。
 */
package com.campus.notes.file;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("file_asset")
public class FileAsset {

    @TableId(value = "file_id", type = IdType.AUTO)
    private Long fileId;
    private Long userId;
    private String originalName;
    private String storedName;
    private String contentType;
    private Long sizeBytes;
    /** 升序展示，值越小越靠前；新上传资料排在当前列表最前面。 */
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
