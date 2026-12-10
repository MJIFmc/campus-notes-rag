/**
 * 文件作用：note_chunk 表的 MyBatis-Plus Mapper，提供分块数据的增删改查入口。
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 标注 @Mapper 交由 MyBatis 扫描注册，避免在每个使用处重复写注解。
 * 2. 继承 BaseMapper<NoteChunk>，直接复用 insert/delete/selectList 等通用 CRUD，本接口不含自定义 SQL。
 * 3. 被 NoteChunkStore（写入/替换分块）与 RagSearchService（检索时批量读取用户分块）注入使用。
 */
package com.campus.notes.rag;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoteChunkMapper extends BaseMapper<NoteChunk> {
}
