package org.example.dao;

import org.example.domain.User;

public interface UserDao {
    int save(User user);
    User findByUsername(String username);
}

