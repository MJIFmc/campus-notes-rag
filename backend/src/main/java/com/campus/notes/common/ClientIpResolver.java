/**
 * 文件作用：从 HTTP 请求解析客户端来源 IP，供登录/注册/验证码接口按 IP 限流使用。
 * 所属层次：基础设施（统一响应/异常处理/请求追踪/限流）
 * 代码逻辑：
 * 1. 优先取 X-Real-IP：生产环境 Nginx 用 proxy_set_header 覆盖该头（值为 $remote_addr），
 *    客户端无法伪造，是最可信的单层代理来源地址。
 * 2. 缺失时回退 X-Forwarded-For 首个地址（多级代理链的最前端，可能被客户端伪造，仅作兜底）。
 * 3. 都缺失时回退直连地址 getRemoteAddr()（本地开发直连后端时的真实来源）。
 * 4. 信任边界：生产部署后端只监听 127.0.0.1 且位于 Nginx 之后，伪造 X-Real-IP 无效；
 *    只有本地开发直连后端时客户端才可能伪造请求头，属于可接受风险。
 */
package com.campus.notes.common;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIpResolver {

    private ClientIpResolver() {
    }

    public static String resolve(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String realIp = firstNonBlankHeader(request, "X-Real-IP");
        if (realIp != null) {
            return realIp;
        }
        String forwarded = firstNonBlankHeader(request, "X-Forwarded-For");
        if (forwarded != null) {
            int comma = forwarded.indexOf(',');
            return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded;
        }
        return request.getRemoteAddr();
    }

    private static String firstNonBlankHeader(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
