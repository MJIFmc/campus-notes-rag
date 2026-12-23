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

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIpResolver {

    private ClientIpResolver() {
    }

    /**
     * 兼容旧签名：不信任任何代理头，直接返回 TCP 对端地址。
     * 限流等安全用途必须显式传入受信代理网段，避免伪造头绕过。
     */
    public static String resolve(HttpServletRequest request) {
        return resolve(request, List.of());
    }

    /**
     * 解析客户端真实 IP：仅当 TCP 对端地址命中 trustedProxies（精确 IP 或 CIDR）时才采信
     * X-Real-IP / X-Forwarded-For；X-Forwarded-For 从右侧跳过受信代理取第一个不可信条目
     * （追加模式的转发链里，最右侧的不可信值才是真实客户端）。任何非法值都回退 remoteAddr。
     */
    public static String resolve(HttpServletRequest request, List<String> trustedProxies) {
        if (request == null) {
            return "unknown";
        }
        String remote = request.getRemoteAddr();
        List<String> proxies = trustedProxies == null ? List.of() : trustedProxies;
        if (!isTrusted(remote, proxies)) {
            return remote;
        }
        String realIp = firstIpLiteral(request, "X-Real-IP");
        if (realIp != null) {
            return realIp;
        }
        String forwarded = firstNonBlankHeader(request, "X-Forwarded-For");
        if (forwarded != null) {
            List<String> hops = splitForwarded(forwarded);
            for (int i = hops.size() - 1; i >= 0; i--) {
                String hop = hops.get(i);
                if (!isIpLiteral(hop) || isTrusted(hop, proxies)) {
                    continue;
                }
                return hop;
            }
        }
        return remote;
    }

    private static String firstNonBlankHeader(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String firstIpLiteral(HttpServletRequest request, String name) {
        String value = firstNonBlankHeader(request, name);
        if (value == null) {
            return null;
        }
        String trimmed = value.split(",")[0].trim();
        return isIpLiteral(trimmed) ? trimmed : null;
    }

    private static List<String> splitForwarded(String forwarded) {
        List<String> hops = new ArrayList<>();
        for (String part : forwarded.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                hops.add(trimmed);
            }
        }
        return hops;
    }

    private static boolean isIpLiteral(String value) {
        if (value == null || value.isEmpty() || value.length() > 45) {
            return false;
        }
        try {
            InetAddress.getByName(value);
            return true;
        } catch (UnknownHostException e) {
            return false;
        }
    }

    private static boolean isTrusted(String ip, List<String> trustedProxies) {
        if (ip == null || !isIpLiteral(ip)) {
            return false;
        }
        for (String entry : trustedProxies) {
            if (entry == null) {
                continue;
            }
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int slash = trimmed.indexOf('/');
            if (slash < 0) {
                if (trimmed.equals(ip)) {
                    return true;
                }
                continue;
            }
            if (cidrContains(trimmed, ip)) {
                return true;
            }
        }
        return false;
    }

    private static boolean cidrContains(String cidr, String ip) {
        try {
            String[] parts = cidr.split("/");
            byte[] network = InetAddress.getByName(parts[0]).getAddress();
            int prefixLength = Integer.parseInt(parts[1]);
            byte[] address = InetAddress.getByName(ip).getAddress();
            if (network.length != address.length || prefixLength < 0
                    || prefixLength > network.length * 8) {
                return false;
            }
            int fullBytes = prefixLength / 8;
            int remainderBits = prefixLength % 8;
            for (int i = 0; i < fullBytes; i++) {
                if (network[i] != address[i]) {
                    return false;
                }
            }
            if (remainderBits == 0) {
                return true;
            }
            int mask = 0xFF << (8 - remainderBits);
            return (network[fullBytes] & mask) == (address[fullBytes] & mask);
        } catch (UnknownHostException | NumberFormatException
                 | ArrayIndexOutOfBoundsException e) {
            return false;
        }
    }
}
