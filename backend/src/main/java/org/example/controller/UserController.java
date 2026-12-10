package org.example.controller;

import org.example.domain.User;
import org.example.dto.PageResult;
import org.example.security.RolePermissions;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户管理（仅管理员）：看用户列表、改角色。
 * 改完角色后，对方不重新登录，下一次请求就会按新权限执行 —— 这是演示重点。
 */
@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping
    @PreAuthorize("hasAuthority('user:read')")
    public PageResult<User> page(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String role,
                                 @RequestParam(defaultValue = "1") int page,
                                 @RequestParam(defaultValue = "10") int size) {
        return userService.page(keyword, role, page, size);
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("hasAuthority('user:role')")
    public ResponseEntity<Map<String, Object>> updateRole(@PathVariable int id,
                                                          @RequestBody Map<String, String> body) {
        String role = body == null ? null : body.get("role");
        User user = userService.updateRole(id, role);
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("message", "角色已更新为 " + role + "，对方下一次请求即刻生效");
        resp.put("data", user);
        return ResponseEntity.ok(resp);
    }

    /** 给前端下拉框用：系统里有哪些角色、每个角色有哪些权限（README 里的矩阵同一份数据） */
    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('user:read')")
    public Map<String, Object> roles() {
        Map<String, Object> resp = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();
        for (String role : RolePermissions.roles()) {
            Map<String, Object> item = new HashMap<>();
            item.put("role", role);
            item.put("permissions", new ArrayList<>(RolePermissions.of(role)));
            list.add(item);
        }
        resp.put("roles", list);
        resp.put("allPermissions", RolePermissions.allPermissions());
        return resp;
    }
}
