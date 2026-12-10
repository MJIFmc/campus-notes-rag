/**
 * 文件作用：笔记与标签的关联实体，映射 note_tag 中间表，表示某篇笔记被打上了某个标签
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 通过 @TableName("note_tag") 映射数据库表，@Data 生成 getter/setter。
 * 2. noteId 使用 @TableId 与 IdType.INPUT，由调用方显式赋值，非自增主键。
 * 3. 仅有 noteId 与 tagId 两个关联字段，不携带软删除与时间戳信息。
 * 4. 笔记更新时由 NoteService 按 noteId 删除旧关联再逐条插入，tagId 已在校验阶段去重。
 */
package com.campus.notes.note;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("note_tag")
public class NoteTag {

    @TableId(value = "note_id", type = IdType.INPUT)
    private Long noteId;
    private Long tagId;
}
