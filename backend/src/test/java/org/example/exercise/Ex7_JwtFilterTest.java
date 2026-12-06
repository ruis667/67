package org.example.exercise;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("练习7：JwtAuthenticationFilter")
class Ex7_JwtFilterTest extends TestSupport {

    private int status(org.springframework.test.web.servlet.RequestBuilder rb) throws Exception {
        return mockMvc.perform(rb).andReturn().getResponse().getStatus();
    }

    @Test
    @DisplayName("携带正确的 token 访问 /books 返回 200")
    void validTokenCanAccess() throws Exception {
        String token = registerAndLogin();
        assertEquals(200, status(get("/books").header("Authorization", "Bearer " + token)));
    }

    @Test
    @DisplayName("token 被篡改，返回 401")
    void tamperedTokenRejected() throws Exception {
        String token = registerAndLogin() + "x";
        assertEquals(401, status(get("/books").header("Authorization", "Bearer " + token)));
    }

    @Test
    @DisplayName("忘了写 \"Bearer \" 前缀，返回 401")
    void missingBearerPrefix() throws Exception {
        String token = registerAndLogin();
        assertEquals(401, status(get("/books").header("Authorization", token)));
    }

    @Test
    @DisplayName("权限生效：普通用户有 book:delete 权限，可以删除（不是 403）")
    void userCanDelete() throws Exception {
        String token = registerAndLogin();
        int s = status(delete("/books/999").header("Authorization", "Bearer " + token));
        assertNotEquals(401, s);
        assertNotEquals(403, s, "过滤器中要把 userDetails.getAuthorities() 传给 Authentication");
    }

    @Test
    @DisplayName("权限生效：普通用户没有 ROLE_ADMIN，新增图书返回 403")
    void userCannotAddBook() throws Exception {
        String token = registerAndLogin();
        int s = status(post("/books").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":100,\"type\":\"t\",\"name\":\"n\",\"description\":\"d\"}"));
        assertEquals(403, s);
    }
}
