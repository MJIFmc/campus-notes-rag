package com.campus.notes.note;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("note")
public class Note {

    @TableId(value = "note_id", type = IdType.AUTO)
    private Long noteId;
    private Long userId;
    private Long folderId;
    private String title;
    private String contentMd;
    private Integer contentVersion;
    private String indexStatus;
    private Boolean isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
