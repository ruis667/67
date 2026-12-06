package org.example.exercise;

import org.example.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("练习2：UserServiceImpl 注册 + 密码加密")
class Ex2_RegisterTest extends TestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("注册成功返回 200")
    void registerSuccess() throws Exception {
        MvcResult r = register(randomUsername(), "123456");
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertTrue(json(r).get("success").asBoolean());
    }

    @Test
    @DisplayName("数据库里保存的是 BCrypt 密文，而不是明文")
    void passwordIsEncodedInDatabase() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        String saved = jdbcTemplate.queryForObject(
                "select password from users where username = ?", String.class, username);
        assertNotEquals("123456", saved, "密码被明文存进数据库了！");
        assertTrue(saved.startsWith("$2"), "BCrypt 密文应该以 $2a$ / $2b$ 开头，实际是：" + saved);
    }

    @Test
    @DisplayName("重复注册同一个用户名应该失败（400）")
    void duplicateUsernameFails() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        MvcResult r = register(username, "abcdef");
        assertEquals(400, r.getResponse().getStatus());
        assertFalse(json(r).get("success").asBoolean());
    }

    @Test
    @DisplayName("validatePassword 能正确比对明文和密文")
    void validatePassword() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        String encoded = userService.findByUsername(username).getPassword();
        assertTrue(userService.validatePassword("123456", encoded));
        assertFalse(userService.validatePassword("654321", encoded));
    }
}
