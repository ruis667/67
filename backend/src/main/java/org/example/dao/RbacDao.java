package org.example.dao;

import org.example.domain.Permission;
import org.example.domain.Role;

import java.util.List;

/**
 * RBAC 数据访问：角色、权限、用户-角色、角色-权限 四张关联表。
 */
public interface RbacDao {

    List<Role> findRolesByUserId(int userId);

    List<String> findRoleCodesByUserId(int userId);

    List<String> findPermissionCodesByUserId(int userId);

    List<Integer> findRoleIdsByUserId(int userId);

    List<Role> findAllRoles();

    Role findRoleById(int id);

    Role findRoleByCode(String code);

    List<Permission> findAllPermissions();

    List<String> findPermissionCodesByRoleId(int roleId);

    int insertRole(Role role);

    int updateRole(Role role);

    int deleteRole(int id);

    long countUsersByRole(int roleId);

    /** 全量覆盖某个角色的权限（先删后插） */
    void replaceRolePermissions(int roleId, List<Integer> permissionIds);

    /** 全量覆盖某个用户的角色（先删后插，支持一人多角色） */
    void replaceUserRoles(int userId, List<Integer> roleIds);
}
