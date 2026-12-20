package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DisplayName("认证：注册 / 登录 / 退出（旧 token 失效）")
class AuthTest extends ApiTestSupport {

    @Test
    @DisplayName("注册新用户 → 登录拿到 token → 用 token 访问 /auth/current")
    void registerLoginAndCurrent() throws Exception {
        String username = registerCustomer();
        String token = token(username);
        assertNotNull(token);

        MvcResult r = getJson("/auth/current", token);
        assertEquals(200, r.getResponse().getStatus());
        JsonNode body = json(r);
        assertEquals(username, body.get("username").asText());
        assertEquals("CUSTOMER", body.get("role").asText());
        assertTrue(body.get("permissions").toString().contains("order:create"));
    }

    @Test
    @DisplayName("重复注册同一个用户名 → 400，提示用户名已存在")
    void duplicateUsername() throws Exception {
        String username = registerCustomer();
        // 密码必须合法（含字母和数字）：否则会先被密码规则拦下，测不到“用户名已存在”这一步
        MvcResult r = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"abc123\"}"))
                .andReturn();
        assertEquals(400, r.getResponse().getStatus());
        JsonNode body = json(r);
        assertFalse(body.get("success").asBoolean());
        assertTrue(body.get("message").asText().contains("用户名已存在"),
                "应当因为用户名重复而失败，实际提示：" + body.get("message").asText());
    }

    @Test
    @DisplayName("注册时密码太短 → 400（后端校验，不依赖前端）")
    void shortPasswordRejected() throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + randomName("stu") + "\",\"password\":\"123\"}"))
                .andReturn();
        assertEquals(400, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("密码错误 → 400")
    void wrongPassword() throws Exception {
        String username = registerCustomer();
        MvcResult r = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"wrong-pass\"}"))
                .andReturn();
        assertEquals(400, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("不带 token 访问受保护接口 → 401")
    void noToken() throws Exception {
        assertEquals(401, mockMvc.perform(get("/dishes")).andReturn().getResponse().getStatus());
        assertEquals(401, mockMvc.perform(get("/auth/current")).andReturn().getResponse().getStatus());
    }

    @Test
    @DisplayName("⭐ 退出登录后，拿退出前的旧 token 再调接口 → 401")
    void logoutRevokesOldToken() throws Exception {
        String username = registerCustomer();
        String token = token(username);

        // 退出前：能访问
        assertEquals(200, getJson("/dishes", token).getResponse().getStatus());

        // 退出：把 jti 加入黑名单
        MvcResult logout = mockMvc.perform(withToken(post("/auth/logout"), token)).andReturn();
        assertEquals(200, logout.getResponse().getStatus());
        assertTrue(json(logout).get("success").asBoolean());

        // 退出后：同一枚 token 必须 401
        MvcResult after = getJson("/dishes", token);
        assertEquals(401, after.getResponse().getStatus(), "退出后的旧 token 仍然能访问，注销没有生效");
    }

    @Test
    @DisplayName("伪造的 token → 401")
    void tamperedToken() throws Exception {
        String token = token(registerCustomer()) + "x";
        assertEquals(401, getJson("/dishes", token).getResponse().getStatus());
    }
}
