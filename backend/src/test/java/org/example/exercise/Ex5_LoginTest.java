package org.example.exercise;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("练习5：AuthController 登录")
class Ex5_LoginTest extends TestSupport {

    @Test
    @DisplayName("用户名密码正确，登录成功（200）")
    void loginSuccess() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        MvcResult r = login(username, "123456");
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertTrue(json(r).get("success").asBoolean());
    }

    @Test
    @DisplayName("密码错误，登录失败（400）")
    void wrongPassword() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        MvcResult r = login(username, "wrong-password");
        assertEquals(400, r.getResponse().getStatus());
        assertFalse(json(r).get("success").asBoolean());
    }

    @Test
    @DisplayName("用户不存在，登录失败（400）")
    void unknownUser() throws Exception {
        MvcResult r = login("no_such_user_abc", "123456");
        assertEquals(400, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("登录成功后返回 token 字段（需要先完成练习6）")
    void loginReturnsToken() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        JsonNode body = json(login(username, "123456"));
        assertTrue(body.hasNonNull("token"), "返回结果中没有 token：" + body);
        assertEquals(3, body.get("token").asText().split("\\.").length, "JWT 应该由 . 分隔成三段");
    }
}
