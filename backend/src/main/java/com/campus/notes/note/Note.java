/**
 * 文件作用：笔记实体，映射 note 表并承载笔记正文、乐观锁版本号、软删除标记与索引状态等持久化字段
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 通过 @TableName("note") 映射数据库表，@Data 由 Lombok 生成 getter/setter，供 MyBatis-Plus 读写。
 * 2. noteId 使用 @TableId 与 IdType.AUTO，插入后由数据库自增主键回填。
 * 3. userId 用于按用户隔离数据，folderId 关联所属文件夹，contentVersion 作为更新与删除时的乐观锁版本号。
 * 4. isDeleted 支持软删除，indexStatus（如 PENDING）标记 RAG 索引状态，由索引事件驱动异步更新。
 */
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
