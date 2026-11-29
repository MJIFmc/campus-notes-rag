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
