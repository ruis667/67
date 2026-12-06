package org.example.exercise;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 测试公共工具（学生不需要修改这个文件）
 *
 * 注意：这些测试会连接 application.properties 里配置的 MySQL，
 * 运行前请先启动 MySQL，并执行 schema.sql 建好 users 和 books 表。
 * 测试会往 users 表里插入用户名以 "t_" 开头的测试用户，可以随时删除。
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class TestSupport {

    @Autowired
    protected MockMvc mockMvc;

    protected final ObjectMapper objectMapper = new ObjectMapper();

    /** 生成一个不重复的用户名，避免测试之间互相影响 */
    protected String randomUsername() {
        return "t_" + UUID.randomUUID().toString().substring(0, 8);
    }

    protected MvcResult register(String username, String password) throws Exception {
        String json = "{\"username\":\"" + username + "\",\"password\":\"" + password
                + "\",\"email\":\"" + username + "@test.com\"}";
        return mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andReturn();
    }

    protected MvcResult login(String username, String password) throws Exception {
        String json = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
        return mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andReturn();
    }

    protected JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    /** 注册一个新用户并登录，返回 token */
    protected String registerAndLogin() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        JsonNode body = json(login(username, "123456"));
        if (!body.hasNonNull("token")) {
            throw new AssertionError("登录接口没有返回 token 字段，请先完成练习 5 和练习 6。实际返回：" + body);
        }
        return body.get("token").asText();
    }
}
