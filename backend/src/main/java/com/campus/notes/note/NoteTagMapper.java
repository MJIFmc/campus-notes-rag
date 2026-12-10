/**
 * 文件作用：笔记标签关联表的 MyBatis-Plus 数据访问接口，提供 note_tag 的通用增删改查能力
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 继承 BaseMapper<NoteTag> 获得条件查询、插入与删除等基础方法。
 * 2. @Mapper 注解注册为 MyBatis 映射接口，由 Spring 生成代理实现。
 * 3. 未自定义 SQL，NoteService 通过 lambdaQuery 按 noteId 或 tagId 过滤，实现笔记与标签的关联查询与解绑。
 */
package com.campus.notes.note;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoteTagMapper extends BaseMapper<NoteTag> {
}
