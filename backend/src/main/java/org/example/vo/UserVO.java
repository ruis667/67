package org.example.vo;

import org.example.domain.User;

import java.util.List;

/**
 * 用户响应对象：Controller 返回给前端的用户数据。
 *
 * 不直接返回 User 实体的原因：
 *   1. 实体里的 password（密码哈希）、registerAs（只在注册请求里用）都不应出现在响应里；
 *   2. 以后给实体加内部字段时，不会无意中泄露给前端。
 * 字段与原来的接口返回保持一致，前端不需要改动。
 */
public record UserVO(Integer id,
                     String username,
                     String nickname,
                     boolean enabled,
                     List<String> roles,
                     List<String> permissions) {

    public static UserVO from(User user) {
        return new UserVO(user.getId(), user.getUsername(), user.getNickname(),
                user.isEnabled(), user.getRoles(), user.getPermissions());
    }
}
