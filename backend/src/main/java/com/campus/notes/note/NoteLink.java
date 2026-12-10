/**
 * 文件作用：笔记链接实体，映射 note_link 表并记录一条从源笔记指向目标笔记的有向链接
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 通过 @TableName("note_link") 映射数据库表，@Data 生成 getter/setter。
 * 2. linkId 由 @TableId 与 IdType.AUTO 声明为数据库自增主键。
 * 3. userId 用于按用户隔离链接数据，sourceNoteId 与 targetNoteId 用于组装出链和反向链接。
 * 4. 该实体没有软删除字段，链接在笔记更新时由 NoteLinkService 整体删除后重建。
 */
package com.campus.notes.note;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("note_link")
public class NoteLink {

    @TableId(value = "link_id", type = IdType.AUTO)
    private Long linkId;
    private Long userId;
    private Long sourceNoteId;
    private Long targetNoteId;
    private LocalDateTime createdAt;
}
