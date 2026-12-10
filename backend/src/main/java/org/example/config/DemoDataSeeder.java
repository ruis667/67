package org.example.config;

import org.example.domain.User;
import org.example.security.RolePermissions;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 演示账号初始化：admin / canteen / customer，初始密码都是 123456（BCrypt 加密后入库）。
 *
 * 为什么不用 SQL 里写死密文？BCrypt 带随机盐，密文没法手写；
 * 由代码调 PasswordEncoder 生成，才能保证「文档写的密码」真的能登录。
 * 只在该用户名不存在时插入，不会覆盖已有账号。
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    @Autowired
    private UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        seed("admin", "系统管理员", RolePermissions.ADMIN);
        seed("canteen", "食堂阿姨", RolePermissions.CANTEEN);
        seed("customer", "同学小张", RolePermissions.CUSTOMER);
    }

    private void seed(String username, String nickname, String role) {
        if (userService.findByUsername(username) != null) {
            return;
        }
        User user = new User(username, "123456", nickname, role);
        userService.createDemoUser(user);
    }
}
