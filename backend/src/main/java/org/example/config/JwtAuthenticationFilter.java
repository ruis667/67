package org.example.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.security.TokenBlacklist;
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
 * 每个请求进来时，检查 Authorization: Bearer &lt;token&gt;。
 *
 * 合法且未被作废 → 按数据库里的最新角色重新加载权限，放进 SecurityContext；
 * 不合法 / 已退出 → 什么都不做，后面由授权规则返回 401。
 *
 * 注意这里每次都 loadUserByUsername：既保证「管理员改角色即时生效」，
 * 也能识别「用户已被删除」和「用户已被禁用」（禁用后旧 token 立刻失效）。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private TokenBlacklist tokenBlacklist;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            if (jwtUtil.validateToken(token)) {
                // 退出登录后被作废的 token：一律当未登录处理
                if (!tokenBlacklist.isRevoked(jwtUtil.extractJti(token))) {
                    String username = jwtUtil.extractUsername(token);
                    try {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                        // 账号已被管理员禁用：之前签发的旧 token 立即失效，不用等到它自然过期
                        if (!userDetails.isEnabled()) {
                            SecurityContextHolder.clearContext();
                        } else {
                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            userDetails, null, userDetails.getAuthorities());
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        }
                    } catch (UsernameNotFoundException e) {
                        SecurityContextHolder.clearContext();
                    }
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
