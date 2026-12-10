/**
 * 文件作用：逐个请求解析 Authorization 中的 Bearer JWT，把认证身份写入 SecurityContext，实现无状态鉴权。
 * 所属层次：安全组件（过滤器/认证入口/鉴权处理器）
 * 代码逻辑：
 * 1. 继承 OncePerRequestFilter，shouldNotFilter 对 /api/auth/register 与 /api/auth/login 放行，公开接口不解析令牌。
 * 2. 读取 Authorization 头，缺失或不以 "Bearer " 开头时直接放行，交由后续安全链判断是否需要认证。
 * 3. 截取并 trim 令牌后调用 JwtService.parse 得到 AuthUser，构造带 ROLE_ 前缀权限的 UsernamePasswordAuthenticationToken 并补充请求详情。
 * 4. 令牌非法、过期或 subject 非数字时捕获 JwtException/IllegalArgumentException，清空 SecurityContext 后继续放行，不中断请求。
 */
package com.campus.notes.auth;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> PUBLIC_AUTH_ENDPOINTS =
            Set.of("/api/auth/register", "/api/auth/login");

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return PUBLIC_AUTH_ENDPOINTS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        try {
            AuthUser authUser = jwtService.parse(token);
            var authentication = new UsernamePasswordAuthenticationToken(
                    authUser, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + authUser.role())));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
        }
        filterChain.doFilter(request, response);
    }
}
