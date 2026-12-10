package org.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Spring Security 总配置。
 *
 * 认证：无状态 JWT（每个请求带 Authorization: Bearer …）
 * 授权：接口方法上用 @PreAuthorize + 权限字符串（见 RolePermissions 的角色×权限矩阵）
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // 让 @PreAuthorize("hasAuthority('…')") 生效
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt 自带随机盐：同一个密码每次加密结果都不同，登录只能用 matches() 比对
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {

        // 前后端分离 + token 认证：关闭 CSRF、不建 Session
        http.csrf(csrf -> csrf.disable());
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        // 只有注册和登录是公开的，其余一律要登录
        //
        // 注意：本项目 context-path=/restCase2，而 Spring Security 6.5 的
        // requestMatchers(String) 是按完整请求 URI 匹配的（/restCase2/auth/register），
        // 用 AntPathRequestMatcher 按 servletPath 匹配才对得上 /auth/register。
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        AntPathRequestMatcher.antMatcher("/auth/register"),
                        AntPathRequestMatcher.antMatcher("/auth/login"))
                .permitAll()
                .anyRequest().authenticated()
        );

        // JWT 过滤器必须在表单登录过滤器之前：否则请求还没机会设置 SecurityContext 就被拦下
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        // 统一的 401 / 403 返回体（前端只看 success + message）
        http.exceptionHandling(exception -> exception
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setContentType("application/json;charset=UTF-8");
                    response.setStatus(401);
                    response.getWriter().write("{\"success\":false,\"message\":\"未认证，请先登录\"}");
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setContentType("application/json;charset=UTF-8");
                    response.setStatus(403);
                    response.getWriter().write("{\"success\":false,\"message\":\"权限不足\"}");
                })
        );

        return http.build();
    }
}
