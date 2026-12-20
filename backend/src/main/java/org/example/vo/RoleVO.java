package org.example.vo;

import org.example.domain.Role;

import java.util.List;

/** 角色响应对象：带该角色拥有的权限代码列表 */
public record RoleVO(Integer id, String code, String name, String description, List<String> permissions) {

    public static RoleVO from(Role role) {
        return new RoleVO(role.getId(), role.getCode(), role.getName(), role.getDescription(),
                role.getPermissions());
    }
}
