package org.example.controller;

import org.example.domain.User;
import org.example.security.RolePermissions;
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
import java.util.List;
import java.util.Map;

/**
 * 认证：注册 / 登录 / 退出 / 当前用户。
 *
 * 退出登录 = 把当前 token 的 jti 记进黑名单，
 * 之后拿旧 token 再调任何接口都会 401（JWT 无状态，必须靠黑名单才能"真注销"）。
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

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody User user) {
        if (isBlank(user.getUsername())) {
            return fail("用户名不能为空");
        }
        if (isBlank(user.getPassword())) {
            return fail("密码不能为空");
        }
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

        if (isBlank(username) || isBlank(password)) {
            return fail("用户名和密码不能为空");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password));
        } catch (AuthenticationException e) {
            return fail("用户名或密码错误");
        }

        User user = userService.findByUsername(username);
        String role = user.getRole();
        String token = jwtUtil.generateToken(username, role);

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "登录成功");
        body.put("username", username);
        body.put("nickname", user.getNickname());
        body.put("role", role);
        body.put("token", token);
        body.put("permissions", new ArrayList<>(RolePermissions.of(role)));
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

        String username = authentication.getName();
        User user = userService.findByUsername(username);
        if (user == null) {
            return fail401();
        }

        List<String> permissions = new ArrayList<>();
        authentication.getAuthorities().forEach(a -> permissions.add(a.getAuthority()));

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("username", username);
        body.put("nickname", user.getNickname());
        body.put("role", user.getRole());
        body.put("permissions", permissions);
        body.put("authenticated", true);
        return ResponseEntity.ok(body);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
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
