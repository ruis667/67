package org.example.config;

import org.example.domain.User;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 演示账号初始化：admin / merchant / customer，初始密码 abc123（满足「≥6 位且含字母和数字」）。
 * 密码由 PasswordEncoder 生成，保证 README 里写的密码真能登录；只在该用户名不存在时插入。
 * 角色来自 data.sql 里的 roles 表，通过 user_roles 关联。
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    @Autowired
    private UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        seed("admin", "系统管理员", "ADMIN");
        seed("merchant", "商家店长", "MERCHANT");
        seed("customer", "顾客小张", "CUSTOMER");
    }

    private void seed(String username, String nickname, String roleCode) {
        if (userService.findByUsername(username) != null) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword("abc123");
        user.setNickname(nickname);
        userService.createDemoUser(user, roleCode);
    }
}
