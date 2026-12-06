package org.example.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 练习7：JWT 认证过滤器（自学内容）
 *
 * ★ 开始写代码之前，请先阅读 docs/JWT自学指南.md 的第 5 节。
 *
 * 作用：每个请求进来时，检查请求头里有没有合法的 token。
 *      如果有，就告诉 Spring Security "这个请求是某某用户发的"。
 *
 * 前端发请求时会带上这样的请求头：
 *     Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ0b20i...
 *                    ^^^^^^^ 注意 Bearer 后面有一个空格
 *
 * 为什么继承 OncePerRequestFilter？它保证同一个请求只会经过这个过滤器一次。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // =================================================================
        // 练习7-1：从请求中取出 token，校验后把用户信息放进 SecurityContext
        // -----------------------------------------------------------------
        // 步骤：
        //   1. 读取请求头 "Authorization"
        //   2. 如果它不为空，并且以 "Bearer " 开头：
        //      2.1 截掉前面的 "Bearer "（7 个字符），得到真正的 token
        //      2.2 用 jwtUtil.validateToken(token) 校验，不合法就什么都不做
        //      2.3 用 jwtUtil.extractUsername(token) 取出用户名
        //      2.4 用 userDetailsService.loadUserByUsername(username) 加载用户
        //          （这样能拿到用户的权限；如果用户已经被删除，会抛 UsernameNotFoundException，
        //            捕获它，不设置认证信息即可）
        //      2.5 创建一个"已认证"的 Authentication 对象：
        //            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities())
        //          注意：这里必须用"三个参数"的构造方法，才表示"已认证"。
        //          （两个参数的构造方法表示"待认证"，练习5 登录时用的就是那个。）
        //      2.6 把它放进 SecurityContextHolder.getContext().setAuthentication(...)
        //   3. 不管有没有 token、token 合不合法，最后都要调用 filterChain.doFilter 放行
        //
        // 思考：
        //   - 第 3 步如果没有 token 也放行，那未登录的人是在哪里被拦下来的？
        //   - 为什么第 2.5 步要把权限（authorities）传进去？不传的话，
        //     删除图书（需要 book:delete 权限）会得到什么结果？
        // =================================================================
        // TODO 练习7-1
        // 1. 读取请求头
        String header = request.getHeader("Authorization");

        // 2. 必须带 "Bearer " 前缀（注意后面有一个空格）
        if (header != null && header.startsWith("Bearer ")) {
            // 2.1 截掉前 7 个字符，拿到真正的 token
            String token = header.substring(7);

            // 2.2 校验：签名不对 / 过期 / 乱写都会返回 false，这时什么都不做
            if (jwtUtil.validateToken(token)) {
                // 2.3 从 token 里取用户名
                String username = jwtUtil.extractUsername(token);
                try {
                    // 2.4 重新加载用户 —— 拿到最新的权限（也顺便处理"用户已被删除"）
                    UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                    // 2.5 三个参数的构造方法 = 已认证（两个参数的 = 待认证）
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails, null, userDetails.getAuthorities());

                    // 2.6 放进 SecurityContext，后续的授权规则和 @PreAuthorize 才能看到
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } catch (UsernameNotFoundException e) {
                    // 用户被删了：不设置认证信息，交给后面的授权规则返回 401
                    SecurityContextHolder.clearContext();
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
