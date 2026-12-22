/**
 * 文件作用：校验并归一化在线 AI 配置的 provider/baseUrl/model/API Key，阻止非法地址与超长输入入库。
 * 所属层次：业务层（校验工具）
 * 代码逻辑：
 * 1. provider 只允许 deepseek/glm（忽略大小写与首尾空白）。
 * 2. baseUrl 必须是 http/https 绝对地址，带主机名，不能包含 userinfo、查询参数或片段；去掉末尾斜杠。
 * 3. model 为 1–100 字符且不能含控制字符；API Key 为 1–512 个可见 ASCII 字符（不允许空白/换行）。
 * 4. 任何校验失败都抛 BusinessException(PARAM_INVALID) 并给出可读中文提示，不包含输入原值。
 */
package com.campus.notes.ai;

import com.campus.notes.common.BusinessException;
import com.campus.notes.common.ErrorCode;
import java.net.URI;
import java.net.URISyntaxException;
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

    static String baseUrl(String value) {
        String normalized = value == null ? "" : value.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.isEmpty() || normalized.length() > 500) {
            throw invalid("AI 服务地址长度需为 1–500 个字符");
        }
        URI uri;
        try {
            uri = new URI(normalized);
        } catch (URISyntaxException e) {
            throw invalid("AI 服务地址格式不合法");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw invalid("AI 服务地址仅支持 http/https");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw invalid("AI 服务地址缺少主机名");
        }
        if (uri.getUserInfo() != null) {
            throw invalid("AI 服务地址不能包含用户名或密码");
        }
        if (uri.getQuery() != null || uri.getFragment() != null) {
            throw invalid("AI 服务地址不能包含查询参数或片段");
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
