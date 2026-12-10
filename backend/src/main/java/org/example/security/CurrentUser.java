package org.example.security;

import org.example.domain.User;
import org.example.exception.ApiException;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 取「当前请求是谁」的小工具，省得每个 Controller 都写一遍 SecurityContext。
 */
@Component
public class CurrentUser {

    @Autowired
    private UserService userService;

    public User get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new ApiException(401, "未认证，请先登录");
        }
        User user = userService.findByUsername(auth.getName());
        if (user == null) {
            throw new ApiException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    public int id() {
        return get().getId();
    }

    /** 当前用户是否拥有某个权限（用来判断"是不是食堂/管理员"这类身份） */
    public boolean has(String authority) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> authority.equals(a.getAuthority()));
    }
}
