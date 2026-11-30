package com.campus.notes.rag;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("note_chunk")
public class NoteChunk {

    @TableId(value = "chunk_id", type = IdType.AUTO)
    private Long chunkId;
    private Long userId;
    private Long noteId;
    private Integer chunkIndex;
    private String heading;
    private String content;
    private String embedding;
    private String embeddingModel;
    private Integer embeddingDim;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
