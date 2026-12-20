package org.example.vo;

import org.example.domain.Permission;

/** 权限响应对象 */
public record PermissionVO(Integer id, String code, String name) {

    public static PermissionVO from(Permission p) {
        return new PermissionVO(p.getId(), p.getCode(), p.getName());
    }
}
