/**
 * 文件作用：笔记表的 MyBatis-Plus 数据访问接口，为笔记的查询、分页与版本条件更新提供基础能力
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 继承 BaseMapper<Note> 获得 selectOne、selectPage、insert、update 等通用方法。
 * 2. @Mapper 注解注册为 MyBatis 映射接口，由 Spring 生成代理实现。
 * 3. 未声明自定义 SQL，NoteService 通过 LambdaQueryWrapper 与 LambdaUpdateWrapper 拼装 userId、isDeleted、contentVersion 条件，实现用户隔离与乐观锁。
 */
package com.campus.notes.note;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoteMapper extends BaseMapper<Note> {
}
