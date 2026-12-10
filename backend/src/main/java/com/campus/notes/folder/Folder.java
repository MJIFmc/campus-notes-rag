/**
 * 文件作用：映射 folder 表的笔记文件夹实体，承载用户、父文件夹、名称及时间戳等字段，供 MyBatis-Plus 读写。
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 用 @TableName("folder") 绑定数据库表，@Data 由 Lombok 生成 getter/setter/equals/hashCode/toString。
 * 2. folderId 通过 @TableId(value = "folder_id", type = IdType.AUTO) 声明为自增主键，插入后回填到实例。
 * 3. userId 用于按用户隔离数据，parentId 为 null 表示根文件夹，与 Service 的层级深度校验配合使用。
 * 4. createdAt/updatedAt 为 LocalDateTime，由数据库默认值或更新时机维护，类中不写业务逻辑。
 */
package com.campus.notes.folder;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("folder")
public class Folder {

    @TableId(value = "folder_id", type = IdType.AUTO)
    private Long folderId;
    private Long userId;
    private Long parentId;
    private String name;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
