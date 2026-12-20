package org.example.controller;

import org.example.domain.Permission;
import org.example.domain.Role;
import org.example.service.RoleService;
import org.example.vo.PermissionVO;
import org.example.vo.RoleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 角色管理：角色的增删改查 + 给角色分配权限。
 * 只有管理员（role:manage / role:read）能操作。
 * 接口返回 {@link RoleVO} / {@link PermissionVO}（响应对象），不直接返回实体。
 */
@RestController
@RequestMapping("/roles")
public class RoleController {

    @Autowired
    private RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public List<RoleVO> list() {
        return roleService.list().stream().map(RoleVO::from).toList();
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('role:read')")
    public List<PermissionVO> permissions() {
        return roleService.permissions().stream().map(PermissionVO::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('role:read')")
    public RoleVO detail(@PathVariable int id) {
        return RoleVO.from(roleService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('role:manage')")
    public RoleVO create(@RequestBody Map<String, Object> body) {
        Role role = new Role();
        role.setCode(str(body, "code"));
        role.setName(str(body, "name"));
        role.setDescription(str(body, "description"));
        return RoleVO.from(roleService.create(role, codes(body)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('role:manage')")
    public RoleVO update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        Role patch = new Role();
        patch.setName(str(body, "name"));
        patch.setDescription(str(body, "description"));
        return RoleVO.from(roleService.update(id, patch, body.containsKey("permissions") ? codes(body) : null));
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('role:manage')")
    public RoleVO assignPermissions(@PathVariable int id, @RequestBody Map<String, Object> body) {
        return RoleVO.from(roleService.assignPermissions(id, codes(body)));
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
