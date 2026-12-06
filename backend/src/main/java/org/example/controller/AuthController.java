package org.example.controller;

import org.example.domain.User;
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

import java.util.HashMap;
import java.util.Map;

/**
 * 注册 / 登录 / 当前用户：练习5、练习8
 *
 * 注册接口已经写好，你只需要完成 UserServiceImpl.register()（练习2）。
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
        return fail("注册失败，用户名可能已存在");
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

        if (isBlank(username)) {
            return fail("用户名不能为空");
        }
        if (isBlank(password)) {
            return fail("密码不能为空");
        }

        // =================================================================
        // 练习5-1：使用 AuthenticationManager 校验用户名和密码
        // -----------------------------------------------------------------
        // 1. 把 username、password 包装成 UsernamePasswordAuthenticationToken
        // 2. 交给 authenticationManager.authenticate(...) 去认证
        // 3. 认证失败时会抛出 AuthenticationException，捕获它并
        //    return fail("用户名或密码错误");
        //
        // 思考：authenticate() 内部做了什么？
        //   它会调用你在练习3 写的 loadUserByUsername()，
        //   再用练习1 定义的 PasswordEncoder 比对密码。
        //   所以这里你不需要自己去查数据库、比对密码。
        // =================================================================
        // TODO 练习5-1
        try {
            // 两个参数的构造方法表示"待认证"，交给 AuthenticationManager 去校验
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password));
        } catch (AuthenticationException e) {
            // 用户名不存在 / 密码不对，Spring Security 都会抛 AuthenticationException
            return fail("用户名或密码错误");
        }

        // =================================================================
        // 练习5-2（完成练习6 之后再做）：生成 token 并返回给前端
        // -----------------------------------------------------------------
        // 1. 调用 jwtUtil.generateToken(username) 生成 token
        // 2. 把 token 放进返回结果中，key 必须叫 "token"
        // =================================================================
        // TODO 练习5-2
        String token = jwtUtil.generateToken(username);

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "登录成功");
        body.put("username", username);
        body.put("token", token);
        return ResponseEntity.ok(body);
    }

    /**
     * JWT 是无状态的：服务端没有保存 token，所以"登出"只需要前端把 token 删掉。
     * 思考：这样做有什么缺点？（见 docs/JWT自学指南.md 第 6 节）
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout() {
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "登出成功，请在客户端删除 token");
        return ResponseEntity.ok(body);
    }

    // =====================================================================
    // 练习8：获取当前登录用户
    // ---------------------------------------------------------------------
    // 这个接口需要登录才能访问（练习4 的配置已经保证了这一点）。
    // 如果请求能走到这里，说明 JWT 过滤器（练习7）已经把用户信息放进了
    // SecurityContextHolder。
    //
    // 要求：从 SecurityContextHolder 中取出 Authentication，
    //      返回 {"success": true, "username": 当前用户名, "authenticated": true}
    //
    // 思考：我们没有用 Session，服务器是怎么"记住"当前用户是谁的？
    // =====================================================================
    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentUser() {
        // TODO 练习8
        // 能走到这里说明 JWT 过滤器已经把认证信息放进了 SecurityContextHolder
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // 兜底：理论上未登录的请求已经在 SecurityFilterChain 那层被 401 拦下了
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            Map<String, Object> body = new HashMap<>();
            body.put("success", false);
            body.put("message", "未认证，请先登录");
            return ResponseEntity.status(401).body(body);
        }

        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("username", authentication.getName());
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
}
