package org.example.service;

import org.example.dao.UserDao;
import org.example.domain.User;
import org.example.dto.PageResult;
import org.example.exception.ApiException;
import org.example.security.RolePermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserDao userDao;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public User findByUsername(String username) {
        return userDao.findByUsername(username);
    }

    public User findById(int id) {
        User user = userDao.findById(id);
        if (user == null) {
            throw ApiException.notFound("用户不存在");
        }
        return user;
    }

    /**
     * 注册：新用户一律是 CUSTOMER。
     * 想当食堂员工 / 管理员，只能由管理员在「用户管理」里改角色（防止自己给自己提权）。
     */
    public boolean register(User user) {
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw ApiException.badRequest("用户名不能为空");
        }
        if (user.getUsername().length() < 3 || user.getUsername().length() > 20) {
            throw ApiException.badRequest("用户名长度必须是 3~20 个字符");
        }
        if (user.getPassword() == null || user.getPassword().length() < 6 || user.getPassword().length() > 20) {
            throw ApiException.badRequest("密码长度必须是 6~20 个字符");
        }
        if (userDao.findByUsername(user.getUsername()) != null) {
            return false;
        }
        user.setRole(RolePermissions.CUSTOMER);
        if (user.getNickname() == null || user.getNickname().isBlank()) {
            user.setNickname(user.getUsername());
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userDao.save(user) > 0;
    }

    public boolean validatePassword(String rawPassword, String encodedPassword) {
        return rawPassword != null && encodedPassword != null && passwordEncoder.matches(rawPassword, encodedPassword);
    }

    /** 演示账号初始化专用：指定角色建号（不经过注册接口的角色限制） */
    public void createDemoUser(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userDao.save(user);
    }

    public PageResult<User> page(String keyword, String role, int page, int size) {
        if (role != null && !role.isBlank() && !RolePermissions.isValidRole(role)) {
            throw ApiException.badRequest("角色不合法：" + role);
        }
        return userDao.page(keyword, role, Math.max(1, page), Math.min(Math.max(1, size), 50));
    }

    /** 管理员改角色：下一次请求就会按新角色加载权限（即时生效） */
    public User updateRole(int userId, String role) {
        if (!RolePermissions.isValidRole(role)) {
            throw ApiException.badRequest("角色只能是 CUSTOMER / CANTEEN / ADMIN");
        }
        User user = findById(userId);
        userDao.updateRole(userId, role);
        user.setRole(role);
        return user;
    }
}
