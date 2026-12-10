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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 测试基类：提供三个演示账号（admin / canteen / customer）、
 * 登录拿 token、带 token 发请求、读 JSON 这些常用动作。
 *
 * 这三个账号的密码在测试里统一重置为 123456，避免 schema 里的种子数据被人改过。
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiTestSupport {

    public static final String PASSWORD = "123456";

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
        ensureUser("canteen", "CANTEEN");
        ensureUser("customer", "CUSTOMER");
    }

    protected void ensureUser(String username, String role) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        String encoded = passwordEncoder.encode(PASSWORD);
        if (count != null && count > 0) {
            jdbcTemplate.update("UPDATE users SET password = ?, role = ? WHERE username = ?", encoded, role, username);
        } else {
            jdbcTemplate.update(
                    "INSERT INTO users (username, password, nickname, role) VALUES (?, ?, ?, ?)",
                    username, encoded, username, role);
        }
    }

    /** 随机用户名，避免测试之间互相影响 */
    protected String randomName(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    /** 注册一个 CUSTOMER 并返回用户名 */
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

    protected JsonNode json(MvcResult result) throws Exception {
        return om.readTree(result.getResponse().getContentAsString());
    }

    protected MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder builder, String token) {
        return builder.header("Authorization", "Bearer " + token);
    }

    /** 取当前用户名下的用户 id（做越权测试要用） */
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
                        .content("{\"items\":[{\"dishId\":" + dishId + ",\"quantity\":" + quantity + "}],\"remark\":\"少放辣\"}"))
                .andReturn();
        return json(r).get("id").asText();
    }

    protected MvcResult getJson(String url, String token) throws Exception {
        return mockMvc.perform(withToken(get(url), token)).andReturn();
    }
}
