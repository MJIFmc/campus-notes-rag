/**
 * 文件作用：定义系统用户的角色取值，用于注册时赋值与后续鉴权判断管理员权限。
 * 所属层次：实体层（实体/枚举）
 * 代码逻辑：
 * 1. 以枚举 STUDENT、ADMIN 两个常量约束角色取值范围，避免各处硬编码字符串。
 * 2. 该枚举未单独入库，User 实体用 String 字段存角色名，写入与比较时依赖枚举名称。
 * 3. 安全与鉴权组件通过比较角色是否为 ADMIN 来区分普通学生与管理员的操作权限。
 */
package com.campus.notes.user;

public enum Role {
    STUDENT,
    ADMIN
}
