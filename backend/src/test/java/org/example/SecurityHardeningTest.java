package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * 严格审核时容易漏掉的三类安全 / 健壮性场景：
 *   1. 账号被禁用后，之前签发的旧 token 要立刻失效；
 *   2. 没预料到的异常不能把 Java 堆栈返回给前端（统一 500 + 固定提示）；
 *   3. 403 / 404 / 405 等错误也走统一返回格式，方便前端提示。
 */
@DisplayName("安全加固：禁用账号旧 token / 兜底异常 / 统一错误格式")
@Import(SecurityHardeningTest.BoomEndpoint.class)
class SecurityHardeningTest extends ApiTestSupport {

    /** 只在测试环境里存在的“会抛异常”的接口，用来触发兜底处理 */
    @TestConfiguration
    static class BoomEndpoint {
        @org.springframework.web.bind.annotation.RestController
        static class BoomController {
            @org.springframework.web.bind.annotation.GetMapping("/__test/boom")
            public String boom() {
                throw new IllegalStateException("内部细节：数据库连接串 abc-def-ghi");
            }
        }
    }

    @Test
    @DisplayName("⭐ 账号被管理员禁用后，禁用前签发的旧 token 立即失效 → 401")
    void disabledUsersOldTokenRejectedImmediately() throws Exception {
        String username = registerCustomer();
        String token = token(username);

        // 禁用前：可以正常访问
        assertEquals(200, getJson("/auth/current", token).getResponse().getStatus());

        // 管理员禁用该账号
        MvcResult disable = mockMvc.perform(withToken(put("/users/" + userId(username) + "/enabled"), token("admin"))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andReturn();
        assertEquals(200, disable.getResponse().getStatus());

        // 禁用后：旧 token 必须立刻 401，而不是等到 24 小时后自然过期
        MvcResult after = getJson("/auth/current", token);
        assertEquals(401, after.getResponse().getStatus(), "账号已禁用，旧 token 仍然有效");
    }

    @Test
    @DisplayName("被禁用的账号不能登录 → 400")
    void disabledAccountCannotLogin() throws Exception {
        String username = registerCustomer();
        jdbcTemplate.update("UPDATE users SET enabled = 0 WHERE username = ?", username);

        MvcResult r = mockMvc.perform(post("/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn();
        assertEquals(400, r.getResponse().getStatus());
        assertFalse(json(r).get("success").asBoolean());
    }

    @Test
    @DisplayName("没有预料到的异常 → 500，返回固定提示，不暴露内部信息")
    void unexpectedExceptionReturnsGeneric500() throws Exception {
        MvcResult r = getJson("/__test/boom", token("admin"));

        assertEquals(500, r.getResponse().getStatus());
        JsonNode body = json(r);
        assertFalse(body.get("success").asBoolean());
        assertEquals("服务器内部错误，请稍后重试", body.get("message").asText());
        String raw = r.getResponse().getContentAsString();
        assertFalse(raw.contains("abc-def-ghi"), "响应里不能出现异常信息中的内部细节");
        assertFalse(raw.contains("IllegalStateException"), "响应里不能出现 Java 异常类名");
        assertFalse(raw.contains("at org.example"), "响应里不能出现堆栈");
    }

    @Test
    @DisplayName("已登录但权限不足 → 403，统一格式并带提示")
    void accessDeniedUsesUnifiedFormat() throws Exception {
        // 顾客没有 user:read 权限
        MvcResult r = getJson("/users", token("customer"));

        assertEquals(403, r.getResponse().getStatus());
        JsonNode body = json(r);
        assertFalse(body.get("success").asBoolean());
        assertEquals(403, body.get("code").asInt());
        assertFalse(body.get("message").asText().isBlank());
    }

    @Test
    @DisplayName("请求不存在的路径 / 不支持的方法 → 404 / 405，统一格式")
    void routeErrorsUseUnifiedFormat() throws Exception {
        String token = token("admin");

        MvcResult notFound = getJson("/__no/such/api", token);
        assertEquals(404, notFound.getResponse().getStatus());
        assertFalse(json(notFound).get("success").asBoolean());

        // /dishes 只有 GET / POST，用 DELETE 调集合地址应返回 405
        MvcResult methodNotAllowed = mockMvc.perform(withToken(delete("/dishes"), token)).andReturn();
        assertEquals(405, methodNotAllowed.getResponse().getStatus());
        assertFalse(json(methodNotAllowed).get("success").asBoolean());
    }
}
