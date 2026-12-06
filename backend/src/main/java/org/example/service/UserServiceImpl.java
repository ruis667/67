package org.example.service;

import org.example.dao.UserDao;
import org.example.domain.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户业务：练习2
 */
@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserDao userDao;

    // =====================================================================
    // 练习2-1：注入密码加密器
    // ---------------------------------------------------------------------
    // 注入练习1-1 中定义的 PasswordEncoder（只需要在下面这行上面加一个注解）。
    // 注意：不要在这里 new BCryptPasswordEncoder()。
    // 思考：如果注册时用的加密器和登录时 Spring Security 用的不是同一个，会发生什么？
    // =====================================================================
    // TODO 练习2-1
    @Autowired
    private PasswordEncoder passwordEncoder;

    // =====================================================================
    // 练习2-2：注册
    // ---------------------------------------------------------------------
    // 步骤：
    //   1. 用 userDao 查询用户名是否已存在，已存在就返回 false
    //   2. 用 passwordEncoder 把明文密码加密，再设置回 user
    //   3. 调用 userDao 保存用户，影响行数 > 0 表示成功
    //
    // 自测：注册后去 MySQL 里查 users 表，password 列应该是以 $2a$ 开头的一长串，
    //      而不是你输入的明文。
    // =====================================================================
    @Override
    public boolean register(User user) {
        // 1. 用户名已存在 → 注册失败
        if (userDao.findByUsername(user.getUsername()) != null) {
            return false;
        }
        // 2. 明文密码加密后再入库（BCrypt 自带随机盐，$2a$10$...）
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        // 3. 影响行数 > 0 才算成功
        return userDao.save(user) > 0;
    }

    @Override
    public User findByUsername(String username) {
        return userDao.findByUsername(username);
    }

    // =====================================================================
    // 练习2-3：校验密码
    // ---------------------------------------------------------------------
    // 判断明文密码 rawPassword 和数据库中的密文 encodedPassword 是否匹配。
    // 思考：能不能先把 rawPassword 再加密一次，然后用 equals 和 encodedPassword 比较？为什么？
    // =====================================================================
    @Override
    public boolean validatePassword(String rawPassword, String encodedPassword) {
        // 不能把明文再 encode 一次然后 equals：BCrypt 每次加盐的结果都不一样。
        // matches() 会从密文里取出盐，再用同样的参数重新散列明文来比对。
        return rawPassword != null
                && encodedPassword != null
                && passwordEncoder.matches(rawPassword, encodedPassword);
    }
}
