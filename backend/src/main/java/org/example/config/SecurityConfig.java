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
 * Spring Security 总配置
 *
 * 本文件包含：练习1（PasswordEncoder / AuthenticationManager）
 *           练习4（SecurityFilterChain 访问规则）
 *           练习7-2（把 JWT 过滤器加入过滤器链）
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // 开启方法级权限控制，BookController 上的 @PreAuthorize 依赖它
public class SecurityConfig {

    // =====================================================================
    // 练习1-1：定义密码加密器
    // ---------------------------------------------------------------------
    // 要求：返回一个 BCrypt 加密器。
    // 思考：为什么要把它声明成 @Bean，而不是在需要的地方自己 new 一个？
    //      （提示：登录时 Spring Security 会自动从容器里找 PasswordEncoder
    //       来比对密码，注册时你也要用"同一个"加密器。）
    // =====================================================================
    @Bean
    public PasswordEncoder passwordEncoder() {
        // 练习1-1：BCrypt 是自带随机盐的单向散列，同一个密码每次加密结果都不同，
        // 所以登录时只能用 matches(明文, 密文) 比对，不能把明文再加密一次去 equals。
        return new BCryptPasswordEncoder();
    }

    // =====================================================================
    // 练习1-2：暴露 AuthenticationManager
    // ---------------------------------------------------------------------
    // AuthController 登录时需要注入 AuthenticationManager 来校验用户名和密码，
    // 但 Spring Security 默认不会把它放进容器，需要我们手动声明为 Bean。
    // 提示：参数 authConfig 有一个方法可以直接拿到 AuthenticationManager。
    // =====================================================================
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        // 练习1-2：AuthenticationConfiguration 里已经装配好了 ProviderManager
        //（它会用 CustomUserDetailsService + PasswordEncoder 来校验密码）
        return authConfig.getAuthenticationManager();
    }

    // =====================================================================
    // 练习4：配置过滤器链 SecurityFilterChain
    // ---------------------------------------------------------------------
    // 参数 jwtAuthenticationFilter 已经帮你注入好了，练习7 会用到。
    // （它写在方法参数里而不是用 @Autowired 字段，是为了避免循环依赖。）
    // =====================================================================
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {

        // TODO 练习4-1：关闭 CSRF 防护
        //   我们是前后端分离、用 token 认证的接口，不需要 CSRF。
        //   不关闭的话，所有 POST 请求（包括注册、登录）都会返回 403。
        http.csrf(csrf -> csrf.disable());

        // TODO 练习4-2：把 Session 策略设置为"无状态"（STATELESS）
        //   用了 JWT 之后，服务器不再保存登录状态，也就不需要 Session。
        //   相关的类已经 import 好了：SessionCreationPolicy
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        // TODO 练习4-3：配置访问规则 authorizeHttpRequests
        //   - "/auth/register" 和 "/auth/login" 所有人都可以访问
        //   - 其他所有请求都必须登录后才能访问
        //
        // 注意这里用的是 AntPathRequestMatcher（按"应用内路径"匹配）而不是 requestMatchers("/auth/register")：
        //   本项目 application.properties 里配了 server.servlet.context-path=/restCase2，
        //   而 Spring Security 6.5 的 requestMatchers(String) 是按完整请求 URI 匹配的，
        //   实际请求是 /restCase2/auth/register → 只写 /auth/register 匹配不上 → 注册/登录会莫名其妙返回 401。
        //   AntPathRequestMatcher 用的是 servletPath（不含 context-path），所以写 /auth/register 就对。
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        AntPathRequestMatcher.antMatcher("/auth/register"),
                        AntPathRequestMatcher.antMatcher("/auth/login"))
                .permitAll()
                .anyRequest().authenticated()
        );

        // TODO 练习7-2（完成 JWT 过滤器后再做）：
        //   把 jwtAuthenticationFilter 加到 UsernamePasswordAuthenticationFilter 之前
        //   思考：为什么一定要加在它"之前"？（见 docs/JWT自学指南.md 第 5 节）
        //   因为表单登录过滤器一旦先跑，没登录的请求会直接被它拦截/重定向，
        //   JWT 过滤器根本没机会把 Authorization 头里的用户放进 SecurityContext。
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        // 下面是异常处理，已经写好了，不需要修改：
        //   未登录 → 401；已登录但权限不够 → 403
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
