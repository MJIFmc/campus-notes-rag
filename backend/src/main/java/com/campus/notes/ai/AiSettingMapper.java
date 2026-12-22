/**
 * 文件作用：ai_setting 表的 MyBatis-Plus 数据访问入口。
 * 所属层次：数据访问层（Mapper）
 * 代码逻辑：
 * 1. 继承 BaseMapper<AiSetting>，使用 selectById(1)、insert、updateById、deleteById(1) 操作单例配置行。
 * 2. 不提供按用户查询的方法：AI 配置是全局系统配置，读写权限由 Controller 校验管理员角色。
 */
package com.campus.notes.ai;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AiSettingMapper extends BaseMapper<AiSetting> {
}
