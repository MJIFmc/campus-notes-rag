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
