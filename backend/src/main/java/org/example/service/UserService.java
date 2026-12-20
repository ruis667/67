package org.example.service;

import org.example.dao.RbacDao;
import org.example.dao.UserDao;
import org.example.domain.Role;
import org.example.domain.User;
import org.example.dto.PageResult;
import org.example.exception.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    /** 注册后的默认角色（最低权限） */
    public static final String DEFAULT_ROLE = "CUSTOMER";
    /** 注册时可自选的另一个角色：外卖员 */
    public static final String RIDER_ROLE = "RIDER";

    @Autowired
    private UserDao userDao;

    @Autowired
    private RbacDao rbacDao;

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
        fill(user);
        return user;
    }

    /** 认证用：带上角色与权限（权限来自数据库，不写死） */
    public User loadWithAuthorities(String username) {
        User user = userDao.findByUsername(username);
        if (user == null) {
            return null;
        }
        fill(user);
        return user;
    }

    private void fill(User user) {
        user.setRoles(rbacDao.findRoleCodesByUserId(user.getId()));
        user.setPermissions(rbacDao.findPermissionCodesByUserId(user.getId()));
    }

    @Transactional
    public boolean register(User user) {
        checkUsername(user.getUsername());
        checkPassword(user.getPassword());
        // 注册只能选「顾客」或「外卖员」；想当商家/管理员必须由管理员在后台分配
        String role = DEFAULT_ROLE;
        if (user.getRegisterAs() != null && !user.getRegisterAs().isBlank()) {
            if (!RIDER_ROLE.equalsIgnoreCase(user.getRegisterAs().trim())) {
                throw ApiException.badRequest("注册只能选择「顾客」或「外卖员」");
            }
            role = RIDER_ROLE;
        }
        if (userDao.findByUsername(user.getUsername()) != null) {
            return false;
        }
        if (user.getNickname() == null || user.getNickname().isBlank()) {
            user.setNickname(user.getUsername());
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userDao.save(user);
        // 新用户只能是顾客或外卖员，不能让注册接口自己指定成管理员
        assignRoles(user.getId(), List.of(role));
        return true;
    }

    /** 演示账号初始化专用 */
    public void createDemoUser(User user, String roleCode) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userDao.save(user);
        assignRoles(user.getId(), List.of(roleCode));
    }

    public PageResult<User> page(String keyword, String roleCode, Boolean enabled, int page, int size) {
        PageResult<User> result = userDao.page(keyword, roleCode, enabled, Math.max(1, page),
                Math.min(Math.max(1, size), 50));
        for (User u : result.getItems()) {
            fill(u);
        }
        return result;
    }

    @Transactional
    public User create(User user, List<String> roleCodes) {
        checkUsername(user.getUsername());
        checkPassword(user.getPassword());
        if (userDao.findByUsername(user.getUsername()) != null) {
            throw ApiException.badRequest("用户名已存在");
        }
        if (user.getNickname() == null || user.getNickname().isBlank()) {
            user.setNickname(user.getUsername());
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userDao.save(user);
        assignRoles(user.getId(), roleCodes == null || roleCodes.isEmpty() ? List.of(DEFAULT_ROLE) : roleCodes);
        return findById(user.getId());
    }

    public User update(int id, User patch) {
        User user = findById(id);
        if (patch.getNickname() != null) {
            user.setNickname(patch.getNickname());
        }
        user.setEnabled(patch.isEnabled());
        userDao.update(user);
        return findById(id);
    }

    @Transactional
    public void delete(int id, int operatorId) {
        if (id == operatorId) {
            throw ApiException.badRequest("不能删除自己");
        }
        if (userDao.findById(id) == null) {
            throw ApiException.notFound("用户不存在");
        }
        userDao.deleteById(id);
    }

    public User setEnabled(int id, boolean enabled, int operatorId) {
        if (id == operatorId && !enabled) {
            throw ApiException.badRequest("不能禁用自己");
        }
        if (userDao.findById(id) == null) {
            throw ApiException.notFound("用户不存在");
        }
        userDao.setEnabled(id, enabled);
        return findById(id);
    }

    /** 按角色 code 分配（覆盖式，支持多角色） */
    public User assignRoles(int userId, List<String> roleCodes) {
        if (userDao.findById(userId) == null) {
            throw ApiException.notFound("用户不存在");
        }
        if (roleCodes == null || roleCodes.isEmpty()) {
            throw ApiException.badRequest("至少保留一个角色");
        }
        List<Integer> ids = new ArrayList<>();
        for (String code : roleCodes) {
            Role role = rbacDao.findRoleByCode(code);
            if (role == null) {
                throw ApiException.badRequest("角色不存在：" + code);
            }
            ids.add(role.getId());
        }
        rbacDao.replaceUserRoles(userId, ids);
        return findById(userId);
    }

    private void checkUsername(String username) {
        if (username == null || username.isBlank()) {
            throw ApiException.badRequest("用户名不能为空");
        }
        if (username.length() < 3 || username.length() > 20) {
            throw ApiException.badRequest("用户名长度必须是 3~20 个字符");
        }
    }

    private void checkPassword(String password) {
        if (password == null || password.length() < 6 || password.length() > 20) {
            throw ApiException.badRequest("密码长度必须是 6~20 个字符");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw ApiException.badRequest("密码必须同时包含字母和数字");
        }
    }

    public boolean validatePassword(String rawPassword, String encodedPassword) {
        return rawPassword != null && encodedPassword != null && passwordEncoder.matches(rawPassword, encodedPassword);
    }
}
