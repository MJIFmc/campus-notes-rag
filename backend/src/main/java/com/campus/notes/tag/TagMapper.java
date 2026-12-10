/**
 * 文件作用：标签表的数据访问接口，为 TagService 提供基于 MyBatis-Plus 的标签增删查改能力
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 使用 @Mapper 交由 MyBatis 扫描注册为 Mapper Bean，无需额外 XML 即可使用。
 * 2. 继承 BaseMapper<Tag> 直接获得 insert、selectList、selectCount 等通用方法，泛型绑定 Tag 实体与 tag 表。
 * 3. 业务层通过 Wrappers.<Tag>lambdaQuery() 传入按 userId、name 的查询条件，本接口不额外声明自定义 SQL。
 */
package com.campus.notes.tag;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {
}
