/**
 * 文件作用：file_asset 表的 MyBatis-Plus 数据访问入口，提供文件元数据的增删查能力。
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 继承 BaseMapper<FileAsset>，直接获得 selectList、selectOne、insert、delete 等通用 CRUD 方法，无需手写 SQL。
 * 2. 标注 @Mapper 交由 MyBatis 扫描注册为 Spring Bean，供 FileStorageService 构造注入。
 * 3. 实际调用方用 LambdaQueryWrapper 按 userId 做归属过滤，按 sortOrder 升序、fileId 倒序排序，并在删除时附加 fileId + userId 双条件防止越权。
 */
package com.campus.notes.file;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FileAssetMapper extends BaseMapper<FileAsset> {
}
