package org.example.dao;

import org.example.domain.User;
import org.example.dto.PageResult;

public interface UserDao {

    User findByUsername(String username);

    User findById(int id);

    int save(User user);

    PageResult<User> page(String keyword, String role, int page, int size);

    int updateRole(int id, String role);
}
