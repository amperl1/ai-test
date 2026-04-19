package org.example.security;

import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * JWT 认证过滤器
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // 获取请求头中的 Authorization
        final String authHeader = request.getHeader("Authorization");

        // 如果没有 Authorization 头或不以 Bearer 开头，直接放行
        // 让 Spring Security 的 AuthorizationFilter 和 AuthenticationEntryPoint 处理未认证情况
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 提取 Token
        final String token = authHeader.substring(7);

        try {
            // 验证 Token
            if (!jwtUtil.validateToken(token)) {
                // Token 无效（可能已过期或格式错误）
                sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "TOKEN_INVALID", "Token无效或已过期，请重新登录");
                return;
            }
            
            // Token 有效，提取用户名并设置认证信息
            String username = jwtUtil.extractUsername(token);

            // 创建认证对象
            UserDetails userDetails = new User(username, "", Collections.emptyList());
            UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

            // 设置认证信息到 SecurityContext
            SecurityContextHolder.getContext().setAuthentication(authToken);
            
        } catch (ExpiredJwtException e) {
            // Token 过期，直接返回 401
            logger.error("JWT Token expired: " + e.getMessage());
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "TOKEN_EXPIRED", "登录已过期，请重新登录");
            return;
        } catch (Exception e) {
            // Token 验证失败，直接返回 401
            logger.error("JWT Token validation failed: " + e.getMessage());
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "TOKEN_INVALID", "Token无效: " + e.getMessage());
            return;
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 发送错误响应
     */
    private void sendErrorResponse(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(String.format("{\"success\":false,\"code\":\"%s\",\"message\":\"%s\"}", code, message));
    }
}
