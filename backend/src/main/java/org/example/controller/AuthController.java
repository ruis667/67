package org.example.controller;

import org.example.domain.User;
import org.example.security.LoginAttemptService;
import org.example.security.TokenBlacklist;
import org.example.service.UserService;
import org.example.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证：注册 / 登录 / 退出 / 当前用户（含角色与权限列表，供前端按权限渲染菜单）。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenBlacklist tokenBlacklist;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody User user) {
        if (userService.register(user)) {
            Map<String, Object> body = new HashMap<>();
            body.put("success", true);
            body.put("message", "注册成功");
            return ResponseEntity.ok(body);
        }
        return fail("注册失败，用户名已存在");
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return fail("用户名和密码不能为空");
        }

        // 连续失败 5 次锁定 10 分钟
        if (loginAttemptService.isLocked(username)) {
            Map<String, Object> locked = new HashMap<>();
            locked.put("success", false);
            locked.put("message", "登录失败次数过多，请 10 分钟后再试");
            return ResponseEntity.status(429).body(locked);
        }

        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
        } catch (AuthenticationException e) {
            loginAttemptService.onFailure(username);
            // 统一提示：不区分「用户不存在」和「密码错误」
            return fail("用户名或密码错误");
        }
        loginAttemptService.onSuccess(username);

        User user = userService.loadWithAuthorities(username);
        String token = jwtUtil.generateToken(username, user.getRoles().isEmpty() ? "" : user.getRoles().get(0));

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "登录成功");
        body.put("id", user.getId());
        body.put("username", username);
        body.put("nickname", user.getNickname());
        body.put("roles", user.getRoles());
        body.put("permissions", user.getPermissions());
        body.put("role", user.getRoles().isEmpty() ? null : user.getRoles().get(0));
        body.put("token", token);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(@RequestHeader(value = "Authorization", required = false) String header) {
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            if (jwtUtil.validateToken(token)) {
                tokenBlacklist.revoke(jwtUtil.extractJti(token), jwtUtil.extractExpirationMillis(token));
            }
        }
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "已退出登录");
        return ResponseEntity.ok(body);
    }

    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return fail401();
        }

        User user = userService.loadWithAuthorities(authentication.getName());
        if (user == null) {
            return fail401();
        }

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("id", user.getId());
        body.put("username", user.getUsername());
        body.put("nickname", user.getNickname());
        body.put("roles", user.getRoles());
        body.put("permissions", user.getPermissions());
        body.put("role", user.getRoles().isEmpty() ? null : user.getRoles().get(0));
        body.put("authenticated", true);
        body.put("authorities", new ArrayList<>(authentication.getAuthorities().stream()
                .map(a -> a.getAuthority()).toList()));
        return ResponseEntity.ok(body);
    }

    private ResponseEntity<Map<String, Object>> fail(String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("message", message);
        return ResponseEntity.badRequest().body(body);
    }

    private ResponseEntity<Map<String, Object>> fail401() {
        Map<String, Object> body = new HashMap<>();
        body.put("success", false);
        body.put("message", "未认证，请先登录");
        return ResponseEntity.status(401).body(body);
    }
}
