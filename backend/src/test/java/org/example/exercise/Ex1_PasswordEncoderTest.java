package org.example.exercise;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("练习1：PasswordEncoder 与 AuthenticationManager")
class Ex1_PasswordEncoderTest extends TestSupport {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Test
    @DisplayName("容器中的 PasswordEncoder 应该是 BCryptPasswordEncoder")
    void passwordEncoderIsBCrypt() {
        assertInstanceOf(BCryptPasswordEncoder.class, passwordEncoder);
    }

    @Test
    @DisplayName("同一个密码加密两次，结果不同（加盐），但都能 matches 成功")
    void bcryptUsesSalt() {
        String a = passwordEncoder.encode("123456");
        String b = passwordEncoder.encode("123456");
        assertNotEquals("123456", a, "密码不能明文保存");
        assertNotEquals(a, b, "BCrypt 每次会随机加盐，两次结果应该不同");
        assertTrue(passwordEncoder.matches("123456", a));
        assertFalse(passwordEncoder.matches("wrong", a));
    }

    @Test
    @DisplayName("AuthenticationManager 已注册为 Bean")
    void authenticationManagerExists() {
        assertNotNull(authenticationManager);
    }
}
