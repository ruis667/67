package org.example.config;

import org.example.domain.User;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 练习3：告诉 Spring Security "如何根据用户名找到用户"
 *
 * 登录时 AuthenticationManager 会自动调用 loadUserByUsername()，
 * 拿到 UserDetails 后，再用 PasswordEncoder 比对密码。
 * 在 JWT 过滤器（练习7）里，你也会调用它来加载用户的权限。
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserService userService;

    // =====================================================================
    // 练习3：实现 loadUserByUsername
    // ---------------------------------------------------------------------
    // 步骤：
    //   1. 通过 userService 根据用户名查询用户
    //   2. 查不到时抛出 UsernameNotFoundException（注意：不能返回 null）
    //   3. 给用户准备两个权限："ROLE_USER" 和 "book:delete"
    //      （BookController 中删除接口需要 book:delete 权限）
    //   4. 用 org.springframework.security.core.userdetails.User.builder()
    //      构造并返回 UserDetails（用户名、密码、权限）
    //
    // 思考：这里设置的 password 应该是明文还是数据库里的密文？为什么？
    //
    // 注意：Spring Security 自己的 User 类和我们 domain 包里的 User 同名，
    //      所以要写全限定名 org.springframework.security.core.userdetails.User
    // =====================================================================
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1. 按用户名查库
        User user = userService.findByUsername(username);

        // 2. 查不到必须抛异常，不能返回 null（否则 Spring Security 会报 NPE，登录错误信息也不对）
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }

        // 3. 普通用户拥有两个权限：
        //    ROLE_USER    —— 角色（hasRole 会自动加上 ROLE_ 前缀）
        //    book:delete  —— 细粒度权限（BookController 的 @PreAuthorize 依赖它）
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        authorities.add(new SimpleGrantedAuthority("book:delete"));

        // 4. 密码必须是数据库里的密文：登录时 Spring Security 会用 PasswordEncoder.matches(明文, 这里的值)
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .build();
    }
}
