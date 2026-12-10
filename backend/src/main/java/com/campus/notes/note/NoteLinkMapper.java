/**
 * 文件作用：笔记链接表的 MyBatis-Plus 数据访问接口，提供 note_link 的通用增删改查能力
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 继承 BaseMapper<NoteLink> 直接获得按主键查询、条件查询、插入、更新与删除等基础方法。
 * 2. @Mapper 注解将其注册为 MyBatis 映射接口，交给 Spring 扫描并生成代理实现。
 * 3. 未自定义 SQL，NoteLinkService 通过 Wrappers.lambdaQuery 附加 userId 与 sourceNoteId 条件查询，实现用户隔离。
 */
package com.campus.notes.note;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoteLinkMapper extends BaseMapper<NoteLink> {
}
