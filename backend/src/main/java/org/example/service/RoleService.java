package org.example.service;

import org.example.dao.RbacDao;
import org.example.domain.Permission;
import org.example.domain.Role;
import org.example.exception.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RoleService {

    @Autowired
    private RbacDao rbacDao;

    public List<Role> list() {
        List<Role> roles = rbacDao.findAllRoles();
        for (Role r : roles) {
            r.setPermissions(rbacDao.findPermissionCodesByRoleId(r.getId()));
        }
        return roles;
    }

    public List<Permission> permissions() {
        return rbacDao.findAllPermissions();
    }

    public Role get(int id) {
        Role role = rbacDao.findRoleById(id);
        if (role == null) {
            throw ApiException.notFound("角色不存在");
        }
        role.setPermissions(rbacDao.findPermissionCodesByRoleId(id));
        return role;
    }

    @Transactional
    public Role create(Role role, List<String> permissionCodes) {
        validate(role);
        if (rbacDao.findRoleByCode(role.getCode()) != null) {
            throw ApiException.badRequest("角色编码已存在：" + role.getCode());
        }
        rbacDao.insertRole(role);
        Role saved = rbacDao.findRoleByCode(role.getCode());
        replacePermissions(saved.getId(), permissionCodes);
        return get(saved.getId());
    }

    @Transactional
    public Role update(int id, Role patch, List<String> permissionCodes) {
        Role role = get(id);
        if (patch.getName() != null && !patch.getName().isBlank()) {
            role.setName(patch.getName());
        }
        if (patch.getDescription() != null) {
            role.setDescription(patch.getDescription());
        }
        rbacDao.updateRole(role);
        if (permissionCodes != null) {
            replacePermissions(id, permissionCodes);
        }
        return get(id);
    }

    @Transactional
    public void delete(int id) {
        get(id);
        long used = rbacDao.countUsersByRole(id);
        if (used > 0) {
            throw ApiException.conflict("该角色还有 " + used + " 个用户在用，先改掉他们的角色再删除");
        }
        rbacDao.deleteRole(id);
    }

    /** 给角色分配权限：传权限 code 列表，覆盖式 */
    public Role assignPermissions(int roleId, List<String> permissionCodes) {
        get(roleId);
        replacePermissions(roleId, permissionCodes);
        return get(roleId);
    }

    private void replacePermissions(int roleId, List<String> permissionCodes) {
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            throw ApiException.badRequest("至少保留一个权限");
        }
        List<Integer> ids = new ArrayList<>();
        for (String code : permissionCodes) {
            Integer pid = rbacDao.findAllPermissions().stream()
                    .filter(p -> p.getCode().equals(code))
                    .map(Permission::getId)
                    .findFirst()
                    .orElseThrow(() -> ApiException.badRequest("权限不存在：" + code));
            ids.add(pid);
        }
        rbacDao.replaceRolePermissions(roleId, ids);
    }

    private void validate(Role role) {
        if (role.getCode() == null || !role.getCode().matches("[A-Z_]{2,30}")) {
            throw ApiException.badRequest("角色编码只能是大写字母/下划线，长度 2~30");
        }
        if (role.getName() == null || role.getName().isBlank()) {
            throw ApiException.badRequest("角色名称不能为空");
        }
    }
}
