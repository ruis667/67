package org.example.config;

import org.example.domain.User;
import org.example.security.RolePermissions;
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
 * 把数据库里的用户 + 角色，翻译成 Spring Security 认的 UserDetails。
 *
 * 关键点：权限不是写死在用户表里的，而是每次登录/每次请求都按
 * {@link RolePermissions} 现算 —— 所以管理员改了角色，下一请求立刻生效。
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserService userService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userService.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        for (String p : RolePermissions.of(user.getRole())) {
            authorities.add(new SimpleGrantedAuthority(p));
        }

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .build();
    }
}
