/**
 * 文件作用：映射 note_chunk 表的笔记分块实体，持久化每个文本块的标题、正文与向量。
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. @TableName("note_chunk") 指定表名，@TableId(value = "chunk_id", type = IdType.AUTO) 使用数据库自增主键。
 * 2. userId/noteId/chunkIndex 定位“某用户某笔记的第几块”，heading/content 保存语义内容与标题路径。
 * 3. embedding 以 JSON 字符串保存 float[] 向量，同时冗余 embeddingModel/embeddingDim 便于识别模型或维度变更后的旧数据。
 * 4. createdAt/updatedAt 记录时间戳；类上 @Data 由 Lombok 生成 getter/setter，供 MyBatis-Plus 与各 Service 读写。
 */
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
