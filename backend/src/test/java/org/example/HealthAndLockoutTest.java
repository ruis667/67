package org.example;

import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DisplayName("运维与安全：健康检查、登录失败锁定")
class HealthAndLockoutTest extends ApiTestSupport {

    @Test
    @DisplayName("健康检查接口不需要登录")
    void healthIsPublic() throws Exception {
        MvcResult r = mockMvc.perform(get("/health")).andReturn();
        assertEquals(200, r.getResponse().getStatus());
        assertTrue(r.getResponse().getContentAsString().contains("UP"));
    }

    @Test
    @DisplayName("同一账号连续输错 5 次密码 → 第 6 次返回 429")
    void lockAfterFiveFailures() throws Exception {
        String username = registerCustomer();

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"" + username + "\",\"password\":\"wrong-" + i + "\"}"));
        }

        MvcResult locked = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn();
        assertEquals(429, locked.getResponse().getStatus(), "锁定后即使密码正确也应该先被拒绝");
        assertTrue(locked.getResponse().getContentAsString().contains("次数过多"));
    }

    @Test
    @DisplayName("登录成功会清零失败计数")
    void successResetsCounter() throws Exception {
        String username = registerCustomer();
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"" + username + "\",\"password\":\"bad-" + i + "\"}"));
        }
        MvcResult ok = mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        assertEquals(200, ok.getResponse().getStatus());
    }
}
