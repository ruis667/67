package org.example.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 测试基类：准备三个演示账号（admin / merchant / customer），密码统一 abc123，
 * 角色通过 user_roles 关联（和线上同一套 RBAC 表）。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    public static final String PASSWORD = "abc123";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    protected final ObjectMapper om = new ObjectMapper();

    @BeforeEach
    void ensureDemoAccounts() {
        ensureUser("admin", "ADMIN");
        ensureUser("merchant", "MERCHANT");
        ensureUser("customer", "CUSTOMER");
    }

    protected void ensureUser(String username, String roleCode) {
        String encoded = passwordEncoder.encode(PASSWORD);
        Integer id = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE username = ?", Integer.class, username);
        if (id == null) {
            jdbcTemplate.update(
                    "INSERT INTO users (username, password, nickname, enabled) VALUES (?, ?, ?, 1)",
                    username, encoded, username);
            id = jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Integer.class, username);
        } else {
            jdbcTemplate.update("UPDATE users SET password = ?, enabled = 1 WHERE id = ?", encoded, id);
        }
        Integer roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM roles WHERE code = ?", Integer.class, roleCode);
        jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
        jdbcTemplate.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", id, roleId);
    }

    protected String randomName(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    protected String registerCustomer() throws Exception {
        String username = randomName("stu");
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\",\"nickname\":\"测试同学\"}"));
        return username;
    }

    protected String token(String username) throws Exception {
        return token(username, PASSWORD);
    }

    protected String token(String username, String password) throws Exception {
        MvcResult r = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andReturn();
        JsonNode body = json(r);
        if (body.get("token") == null) {
            throw new AssertionError("登录失败：" + body);
        }
        return body.get("token").asText();
    }

    /** 2xx 响应会被 ApiResponseAdvice 包成 {code,message,data}，这里自动取 data，方便断言业务字段 */
    protected JsonNode json(MvcResult result) throws Exception {
        JsonNode node = om.readTree(result.getResponse().getContentAsString());
        if (node.has("code") && node.get("code").asInt() == 0 && node.hasNonNull("data")) {
            return node.get("data");
        }
        return node;
    }

    protected MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder builder, String token) {
        return builder.header("Authorization", "Bearer " + token);
    }

    protected int userId(String username) {
        Integer id = jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Integer.class, username);
        return id == null ? -1 : id;
    }

    protected int anyOnSaleDishId() {
        Integer id = jdbcTemplate.queryForObject(
                "SELECT id FROM dishes WHERE status = 'ON_SALE' ORDER BY id LIMIT 1", Integer.class);
        return id == null ? -1 : id;
    }

    protected int offSaleDishId() {
        Integer id = jdbcTemplate.queryForObject(
                "SELECT id FROM dishes WHERE status = 'OFF_SALE' ORDER BY id LIMIT 1", Integer.class);
        return id == null ? -1 : id;
    }

    protected String createOrder(String token, int dishId, int quantity) throws Exception {
        MvcResult r = mockMvc.perform(withToken(post("/orders"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":" + dishId + ",\"quantity\":" + quantity + "}],\"remark\":\"少放辣\",\"address\":\"测试地址 1 号楼 101\"}"))
                .andReturn();
        return json(r).get("id").asText();
    }

    protected MvcResult getJson(String url, String token) throws Exception {
        return mockMvc.perform(withToken(get(url), token)).andReturn();
    }
}
