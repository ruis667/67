package org.example.controller;

import org.example.domain.Permission;
import org.example.domain.Role;
import org.example.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 角色管理：角色的增删改查 + 给角色分配权限。
 * 只有管理员（role:manage / role:read）能操作。
 */
@RestController
@RequestMapping("/roles")
public class RoleController {

    @Autowired
    private RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public List<Role> list() {
        return roleService.list();
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('role:read')")
    public List<Permission> permissions() {
        return roleService.permissions();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('role:read')")
    public Role detail(@PathVariable int id) {
        return roleService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('role:manage')")
    public Role create(@RequestBody Map<String, Object> body) {
        Role role = new Role();
        role.setCode(str(body, "code"));
        role.setName(str(body, "name"));
        role.setDescription(str(body, "description"));
        return roleService.create(role, codes(body));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('role:manage')")
    public Role update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        Role patch = new Role();
        patch.setName(str(body, "name"));
        patch.setDescription(str(body, "description"));
        return roleService.update(id, patch, body.containsKey("permissions") ? codes(body) : null);
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('role:manage')")
    public Role assignPermissions(@PathVariable int id, @RequestBody Map<String, Object> body) {
        return roleService.assignPermissions(id, codes(body));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('role:manage')")
    public Map<String, Object> delete(@PathVariable int id) {
        roleService.delete(id);
        return Map.of("success", true, "message", "已删除");
    }

    @SuppressWarnings("unchecked")
    private List<String> codes(Map<String, Object> body) {
        Object v = body.get("permissions");
        return v instanceof List ? (List<String>) v : null;
    }

    private String str(Map<String, Object> body, String key) {
        Object v = body.get(key);
        return v == null ? null : v.toString();
    }
}
