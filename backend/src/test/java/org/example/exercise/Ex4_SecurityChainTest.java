package org.example.exercise;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@DisplayName("练习4：SecurityFilterChain 访问规则")
class Ex4_SecurityChainTest extends TestSupport {

    @Test
    @DisplayName("/auth/register 不需要登录就能访问")
    void registerIsPublic() throws Exception {
        MvcResult r = register(randomUsername(), "123456");
        assertNotEquals(401, r.getResponse().getStatus(), "注册接口被拦截了，检查 permitAll");
        assertNotEquals(403, r.getResponse().getStatus(), "注册接口返回 403，是不是忘了关闭 csrf？");
    }

    @Test
    @DisplayName("/auth/login 不需要登录就能访问")
    void loginIsPublic() throws Exception {
        MvcResult r = login("nobody", "whatever");
        assertNotEquals(401, r.getResponse().getStatus(), "登录接口被拦截了，检查 permitAll");
        assertNotEquals(403, r.getResponse().getStatus(), "登录接口返回 403，是不是忘了关闭 csrf？");
    }

    @Test
    @DisplayName("未登录访问 /books 返回 401")
    void booksRequireLogin() throws Exception {
        int status = mockMvc.perform(get("/books")).andReturn().getResponse().getStatus();
        assertEquals(401, status, "未登录访问受保护接口应该返回 401");
    }

    @Test
    @DisplayName("无状态：登录后服务器不应创建 Session（不返回 JSESSIONID）")
    void stateless() throws Exception {
        String username = randomUsername();
        register(username, "123456");
        MvcResult r = login(username, "123456");
        assertNull(r.getRequest().getSession(false), "使用 JWT 时应配置 SessionCreationPolicy.STATELESS，不要创建 Session");
        String setCookie = r.getResponse().getHeader("Set-Cookie");
        assertTrue(setCookie == null || !setCookie.contains("JSESSIONID"), "不应该返回 JSESSIONID");
    }
}
