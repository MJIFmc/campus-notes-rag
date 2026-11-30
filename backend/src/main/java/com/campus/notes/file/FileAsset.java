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
    private LocalDateTime createdAt;
}
