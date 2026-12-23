/**
 * 文件作用：校验并归一化在线 AI 配置的 provider/model/API Key，阻止非法值与超长输入入库。
 * 所属层次：业务层（校验工具）
 * 代码逻辑：
 * 1. provider 只允许 deepseek/glm（忽略大小写与首尾空白）。
 * 2. model 为 1–100 字符且不能含控制字符；API Key 为 1–512 个可见 ASCII 字符（不允许空白/换行）。
 * 3. baseUrl 的 https/公网主机校验由 AiBaseUrlPolicy 负责。
 * 4. 任何校验失败都抛 BusinessException(PARAM_INVALID) 并给出可读中文提示，不包含输入原值。
 */
package com.campus.notes.ai;

import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import java.util.Locale;
import java.util.Set;

final class AiSettingsValidator {

    private static final Set<String> PROVIDERS = Set.of("deepseek", "glm");

    private AiSettingsValidator() {
    }

    static String provider(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (!PROVIDERS.contains(normalized)) {
            throw invalid("AI provider 仅支持 deepseek 或 glm");
        }
        return normalized;
    }

    static String model(String value) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty() || normalized.length() > 100) {
            throw invalid("AI 模型名称长度需为 1–100 个字符");
        }
        if (normalized.chars().anyMatch(Character::isISOControl)) {
            throw invalid("AI 模型名称包含非法字符");
        }
        return normalized;
    }

    static String apiKey(String value) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty() || normalized.length() > 512) {
            throw invalid("API Key 长度需为 1–512 个字符");
        }
        if (normalized.chars().anyMatch(ch -> ch <= 0x20 || ch >= 0x7f)) {
            throw invalid("API Key 包含非法字符");
        }
        return normalized;
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.PARAM_INVALID, message);
    }
}
