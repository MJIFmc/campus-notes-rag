/**
 * 文件作用：提供用户表的数据访问入口，供认证与用户管理服务读写账号数据。
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 由 @Mapper 标注，交给 MyBatis 扫描并注册为 Spring Bean，无需额外 XML 配置。
 * 2. 继承 BaseMapper<User> 直接获得按主键查询、条件查询、插入、更新、删除等通用 CRUD 能力。
 * 3. 当前未声明自定义 SQL 方法，用户名唯一性校验、按用户名查询等均通过 BaseMapper 的 QueryWrapper 组合完成。
 */
package com.campus.notes.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
