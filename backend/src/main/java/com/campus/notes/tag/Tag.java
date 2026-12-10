/**
 * 文件作用：标签实体，映射数据库 tag 表，承载某个用户自定义标签的持久化数据
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 使用 Lombok @Data 自动生成 getter/setter 等访问方法，@TableName("tag") 绑定 tag 表。
 * 2. tagId 通过 @TableId(value = "tag_id", type = IdType.AUTO) 声明为主键并交由数据库自增回填。
 * 3. userId 字段标识标签归属用户，配合业务层按用户过滤实现数据隔离；name 存标签名，createdAt/updatedAt 记录创建与更新时间。
 */
package com.campus.notes.tag;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("tag")
public class Tag {

    @TableId(value = "tag_id", type = IdType.AUTO)
    private Long tagId;
    private Long userId;
    private String name;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
