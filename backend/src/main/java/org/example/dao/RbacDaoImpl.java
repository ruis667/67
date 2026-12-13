package org.example.dao;

import org.example.domain.Permission;
import org.example.domain.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class RbacDaoImpl implements RbacDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final RowMapper<Role> ROLE_ROW = new BeanPropertyRowMapper<>(Role.class);
    private static final RowMapper<Permission> PERM_ROW = new BeanPropertyRowMapper<>(Permission.class);

    @Override
    public List<Role> findRolesByUserId(int userId) {
        return jdbcTemplate.query(
                "SELECT r.* FROM roles r JOIN user_roles ur ON ur.role_id = r.id WHERE ur.user_id = ? ORDER BY r.id",
                ROLE_ROW, userId);
    }

    @Override
    public List<String> findRoleCodesByUserId(int userId) {
        return jdbcTemplate.queryForList(
                "SELECT r.code FROM roles r JOIN user_roles ur ON ur.role_id = r.id WHERE ur.user_id = ? ORDER BY r.id",
                String.class, userId);
    }

    @Override
    public List<String> findPermissionCodesByUserId(int userId) {
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT p.code FROM permissions p "
                        + "JOIN role_permissions rp ON rp.permission_id = p.id "
                        + "JOIN user_roles ur ON ur.role_id = rp.role_id "
                        + "WHERE ur.user_id = ? ORDER BY p.code",
                String.class, userId);
    }

    @Override
    public List<Integer> findRoleIdsByUserId(int userId) {
        return jdbcTemplate.queryForList(
                "SELECT role_id FROM user_roles WHERE user_id = ? ORDER BY role_id", Integer.class, userId);
    }

    @Override
    public List<Role> findAllRoles() {
        return jdbcTemplate.query("SELECT * FROM roles ORDER BY id", ROLE_ROW);
    }

    @Override
    public Role findRoleById(int id) {
        try {
            return jdbcTemplate.queryForObject("SELECT * FROM roles WHERE id = ?", ROLE_ROW, id);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Role findRoleByCode(String code) {
        try {
            return jdbcTemplate.queryForObject("SELECT * FROM roles WHERE code = ?", ROLE_ROW, code);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public List<Permission> findAllPermissions() {
        return jdbcTemplate.query("SELECT * FROM permissions ORDER BY id", PERM_ROW);
    }

    @Override
    public List<String> findPermissionCodesByRoleId(int roleId) {
        return jdbcTemplate.queryForList(
                "SELECT p.code FROM permissions p JOIN role_permissions rp ON rp.permission_id = p.id "
                        + "WHERE rp.role_id = ? ORDER BY p.code",
                String.class, roleId);
    }

    @Override
    public int insertRole(Role role) {
        return jdbcTemplate.update(
                "INSERT INTO roles (code, name, description) VALUES (?, ?, ?)",
                role.getCode(), role.getName(), role.getDescription());
    }

    @Override
    public int updateRole(Role role) {
        return jdbcTemplate.update(
                "UPDATE roles SET code = ?, name = ?, description = ? WHERE id = ?",
                role.getCode(), role.getName(), role.getDescription(), role.getId());
    }

    @Override
    public int deleteRole(int id) {
        return jdbcTemplate.update("DELETE FROM roles WHERE id = ?", id);
    }

    @Override
    public long countUsersByRole(int roleId) {
        Long n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_roles WHERE role_id = ?", Long.class, roleId);
        return n == null ? 0 : n;
    }

    @Override
    public void replaceRolePermissions(int roleId, List<Integer> permissionIds) {
        jdbcTemplate.update("DELETE FROM role_permissions WHERE role_id = ?", roleId);
        if (permissionIds == null || permissionIds.isEmpty()) {
            return;
        }
        List<Object[]> batch = new ArrayList<>();
        for (Integer pid : permissionIds) {
            batch.add(new Object[]{roleId, pid});
        }
        jdbcTemplate.batchUpdate(
                "INSERT INTO role_permissions (role_id, permission_id) VALUES (?, ?)", batch);
    }

    @Override
    public void replaceUserRoles(int userId, List<Integer> roleIds) {
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", userId);
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        List<Object[]> batch = new ArrayList<>();
        for (Integer rid : roleIds) {
            batch.add(new Object[]{userId, rid});
        }
        jdbcTemplate.batchUpdate("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", batch);
    }
}
