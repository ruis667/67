package org.example.exercise;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@DisplayName("练习8：获取当前登录用户")
class Ex8_CurrentUserTest extends TestSupport {

    @Test
    @DisplayName("携带 token 访问 /auth/current，返回当前用户名")
    void currentUser() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        String token = json(login(username, "123456")).get("token").asText();

        MvcResult r = mockMvc.perform(get("/auth/current").header("Authorization", "Bearer " + token)).andReturn();
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        JsonNode body = json(r);
        assertEquals(username, body.get("username").asText());
    }

    @Test
    @DisplayName("不带 token 访问 /auth/current，返回 401")
    void currentUserWithoutToken() throws Exception {
        assertEquals(401, mockMvc.perform(get("/auth/current")).andReturn().getResponse().getStatus());
    }
}
