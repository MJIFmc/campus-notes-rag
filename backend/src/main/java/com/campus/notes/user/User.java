/**
 * 文件作用：映射数据库 user 表的用户实体，承载账号、密码哈希与角色等持久化数据。
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 用 @TableName 指定表名为带反引号的 `user`，规避 MySQL 保留字冲突。
 * 2. 主键 userId 通过 @TableId 标注为数据库自增（IdType.AUTO），插入后由 MyBatis-Plus 回填。
 * 3. 仅保存 passwordHash 密码哈希，不存明文；role 以字符串形式对应 Role 枚举的取值。
 * 4. createdAt、updatedAt 由框架自动填充或数据库维护，用于记录账号创建与最近修改时间。
 * 5. 借助 Lombok @Data 生成 getter/setter，供各层读写字段。
 */
package com.campus.notes.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("`user`")
public class User {

    @TableId(value = "user_id", type = IdType.AUTO)
    private Long userId;
    private String username;
    private String passwordHash;
    private String role;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
