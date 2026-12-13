package org.example.dao;

import org.example.domain.User;
import org.example.dto.PageResult;

public interface UserDao {

    User findByUsername(String username);

    User findById(int id);

    /** 插入并回填自增 id */
    int save(User user);

    int update(User user);

    int deleteById(int id);

    int setEnabled(int id, boolean enabled);

    /** roleCode 为空表示不按角色筛选 */
    PageResult<User> page(String keyword, String roleCode, Boolean enabled, int page, int size);
}
