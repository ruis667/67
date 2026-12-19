package org.example.controller;

import org.example.domain.Role;
import org.example.domain.User;
import org.example.dto.PageResult;
import org.example.security.CurrentUser;
import org.example.service.RoleService;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户管理（管理员）：增删改查、禁用/启用、分配角色。
 * 角色可以多选（user_roles 支持一人多角色）。
 */
@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private CurrentUser currentUser;

    @GetMapping
    @PreAuthorize("hasAuthority('user:read')")
    public PageResult<User> page(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String role,
                                 @RequestParam(required = false) Boolean enabled,
                                 @RequestParam(defaultValue = "1") int page,
                                 @RequestParam(defaultValue = "10") int size) {
        return userService.page(keyword, role, enabled, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('user:read')")
    public User detail(@PathVariable int id) {
        return userService.findById(id);
    }

    /** 角色 × 权限矩阵（README 里那张表的同一份数据，来自数据库） */
    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('role:read')")
    public Map<String, Object> roles() {
        List<Role> roles = roleService.list();
        return Map.of("roles", roles);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('user:manage')")
    public User create(@RequestBody Map<String, Object> body) {
        User user = new User();
        user.setUsername(str(body, "username"));
        user.setPassword(str(body, "password"));
        user.setNickname(str(body, "nickname"));
        Object enabled = body.get("enabled");
        user.setEnabled(enabled == null || Boolean.parseBoolean(enabled.toString()));
        @SuppressWarnings("unchecked")
        List<String> roles = body.get("roles") instanceof List ? (List<String>) body.get("roles") : null;
        return userService.create(user, roles);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('user:manage')")
    public User update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        User patch = new User();
        patch.setNickname(str(body, "nickname"));
        patch.setEnabled(body.get("enabled") == null || Boolean.parseBoolean(body.get("enabled").toString()));
        return userService.update(id, patch);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('user:manage')")
    public Map<String, Object> delete(@PathVariable int id) {
        userService.delete(id, currentUser.id());
        return Map.of("success", true, "message", "已删除");
    }

    /** 禁用 / 启用：禁用后该用户连登录都不行（UserDetails.disabled） */
    @PutMapping("/{id}/enabled")
    @PreAuthorize("hasAuthority('user:manage')")
    public User setEnabled(@PathVariable int id, @RequestBody Map<String, Object> body) {
        boolean enabled = body.get("enabled") == null || Boolean.parseBoolean(body.get("enabled").toString());
        return userService.setEnabled(id, enabled, currentUser.id());
    }

    /** 分配角色：body { "roles": ["CUSTOMER","MERCHANT"] }，覆盖式 */
    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('user:role')")
    public User assignRoles(@PathVariable int id, @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<String> roles = body.get("roles") instanceof List ? (List<String>) body.get("roles") : null;
        return userService.assignRoles(id, roles);
    }

    private String str(Map<String, Object> body, String key) {
        Object v = body.get(key);
        return v == null ? null : v.toString();
    }
}
