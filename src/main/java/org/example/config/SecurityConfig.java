package org.example.config;

import org.example.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.core.context.SecurityContextHolder;

import jakarta.annotation.PostConstruct;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Spring Security 配置
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    /**
     * 启用 SecurityContext 在异步线程中的传播策略
     */
    @PostConstruct
    public void enableSecurityContextPropagation() {
        SecurityContextHolder.setStrategyName(SecurityContextHolder.MODE_INHERITABLETHREADLOCAL);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 禁用 CSRF（使用 JWT 不需要）
            .csrf(AbstractHttpConfigurer::disable)
            
            // 配置 CORS
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            
            // 无状态会话（不使用 Session）
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            
            // 启用 SecurityContext 在异步线程中的传播
            .securityContext(securityContext ->
                securityContext.requireExplicitSave(false)
            )
            
            // 配置请求权限
            .authorizeHttpRequests(auth -> auth
                // 公开接口（无需登录）
                .requestMatchers("/", "/index.html", "/login.html", "/register.html",
                               "/auth/**", "/static/**", "/error", "/asr.html", "/dashboard.html").permitAll()
                // WebSocket 端点
                .requestMatchers("/ws/**").permitAll()
                // AI 接口需要认证
                .requestMatchers("/ai/**", "/ai/multimodal/**").authenticated()
                // 其他接口默认允许
                .anyRequest().permitAll()
            )
            
            // 添加 JWT 过滤器
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            
            // 配置认证失败处理
            .exceptionHandling(exception -> 
                exception.authenticationEntryPoint(authenticationEntryPoint())
            );

        return http.build();
    }

    /**
     * 认证失败入口点 - 返回 JSON 格式的 401 错误
     * 区分 Token 过期和其他未认证情况
     */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> {
            // 检查响应是否已提交
            if (response.isCommitted()) {
                return;
            }
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            
            String message;
            String code;
            
            // 从请求属性中判断是否 Token 过期
            Boolean tokenExpired = (Boolean) request.getAttribute("TOKEN_EXPIRED");
            String tokenErrorMessage = (String) request.getAttribute("TOKEN_ERROR_MESSAGE");
            
            if (Boolean.TRUE.equals(tokenExpired)) {
                message = "登录已过期，请重新登录";
                code = "TOKEN_EXPIRED";
            } else if (tokenErrorMessage != null) {
                message = tokenErrorMessage;
                code = "TOKEN_INVALID";
            } else {
                message = "未登录或Token无效，请先登录";
                code = "UNAUTHORIZED";
            }
            
            try {
                response.getWriter().write(
                    String.format("{\"success\":false,\"code\":\"%s\",\"message\":\"%s\"}", code, message)
                );
            } catch (IOException e) {
                // 忽略写入错误
            }
        };
    }

    /**
     * CORS 配置
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setExposedHeaders(Arrays.asList("Authorization"));
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
