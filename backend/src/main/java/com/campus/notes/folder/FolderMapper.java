/**
 * 文件作用：Folder 实体的 MyBatis-Plus Mapper 接口，为文件夹表的增删改查提供数据访问入口。
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. @Mapper 把接口注册为 MyBatis 映射器，交由 Spring 扫描并生成代理实现。
 * 2. 继承 BaseMapper<Folder> 直接获得 insert、selectOne、selectList、selectCount 等通用 CRUD 方法。
 * 3. 接口内不声明自定义 SQL，FolderService 通过 Wrappers.lambdaQuery 构造条件，因此无 XML 映射文件依赖。
 */
package com.campus.notes.folder;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FolderMapper extends BaseMapper<Folder> {
}
