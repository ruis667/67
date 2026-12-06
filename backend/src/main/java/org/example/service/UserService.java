package org.example.service;

import org.example.domain.User;

public interface UserService {
    boolean register(User user);
    User findByUsername(String username);
    boolean validatePassword(String rawPassword, String encodedPassword);
}

