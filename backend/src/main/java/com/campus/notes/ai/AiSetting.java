/**
 * 文件作用：映射 ai_setting 单例表，持久化管理员在线保存的全局 AI 配置覆盖（provider/baseUrl/model/加密后的 Key）。
 * 所属层次：实体层（实体）
 * 代码逻辑：
 * 1. 表只允许一行，主键固定为 1（IdType.INPUT），由服务层显式赋值。
 * 2. 覆盖行一旦存在就整体覆盖 provider/baseUrl/model；apiKeyCiphertext 为空表示不覆盖 Key（回退环境变量）。
 * 3. updatedBy / updatedAt / apiKeyUpdatedAt 用于审计，不保存明文 Key；删除该行即恢复纯环境变量配置。
 */
package com.campus.notes.ai;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ai_setting")
public class AiSetting {

    @TableId(value = "setting_id", type = IdType.INPUT)
    private Integer settingId;
    private String provider;
    private String baseUrl;
    private String model;
    /** 允许 updateById 把该列显式更新为 NULL（清除在线 Key）。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String apiKeyCiphertext;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime apiKeyUpdatedAt;
    private Long updatedBy;
    private LocalDateTime updatedAt;
}
