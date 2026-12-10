package org.example.security;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * RBAC 的「角色 × 权限」矩阵 —— 整个系统唯一的权限事实来源。
 *
 * 规则：数据库 users.role 只存角色名；角色对应哪些权限写在这里；
 *      接口上用 @PreAuthorize("hasAuthority('xxx')") 校验具体权限。
 *      管理员改某个用户的角色后，下一次请求会重新加载 UserDetails，
 *      所以权限变更「即时生效」，不需要用户重新登录。
 */
public final class RolePermissions {

    public static final String CUSTOMER = "CUSTOMER";
    public static final String CANTEEN = "CANTEEN";
    public static final String ADMIN = "ADMIN";

    private static final Map<String, Set<String>> MATRIX = Map.of(
            CUSTOMER, Set.of(
                    "ROLE_CUSTOMER",
                    "dish:read",
                    "order:create",
                    "order:read:self",
                    "order:cancel"
            ),
            CANTEEN, Set.of(
                    "ROLE_CANTEEN",
                    "dish:read",
                    "order:read:all",
                    "order:accept",
                    "order:complete",
                    "order:reject"
            ),
            ADMIN, Set.of(
                    "ROLE_ADMIN",
                    "dish:read",
                    "dish:create",
                    "dish:update",
                    "dish:delete",
                    "order:read:all",
                    "order:accept",
                    "order:complete",
                    "order:reject",
                    "user:read",
                    "user:role"
            )
    );

    /** 演示 / README 里展示矩阵用 */
    private static final List<String> ALL_PERMISSIONS = List.of(
            "dish:read", "dish:create", "dish:update", "dish:delete",
            "order:create", "order:read:self", "order:read:all",
            "order:accept", "order:complete", "order:reject", "order:cancel",
            "user:read", "user:role"
    );

    private RolePermissions() {
    }

    public static Set<String> of(String role) {
        return MATRIX.getOrDefault(role, Set.of());
    }

    public static boolean isValidRole(String role) {
        return role != null && MATRIX.containsKey(role);
    }

    public static Set<String> roles() {
        return MATRIX.keySet();
    }

    public static List<String> allPermissions() {
        return ALL_PERMISSIONS;
    }

    public static Map<String, Set<String>> matrix() {
        return MATRIX;
    }
}
