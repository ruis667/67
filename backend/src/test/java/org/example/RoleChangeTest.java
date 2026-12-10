package org.example;

import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@DisplayName("RBAC：管理员改角色 → 旧 token 下次请求即时生效")
class RoleChangeTest extends ApiTestSupport {

    private MvcResult changeRole(String adminToken, int uid, String role) throws Exception {
        return mockMvc.perform(withToken(put("/users/" + uid + "/role"), adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"" + role + "\"}")).andReturn();
    }

    @Test
    @DisplayName("⭐ CUSTOMER 被改成 CANTEEN：不重新登录，旧 token 立刻能接单")
    void upgradeTakesEffectImmediately() throws Exception {
        String username = registerCustomer();
        String studentToken = token(username);
        int uid = userId(username);
        String admin = token("admin");

        String orderId = createOrder(studentToken, anyOnSaleDishId(), 1);

        // 改之前：没有 order:accept 权限
        MvcResult before = mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), studentToken)).andReturn();
        assertEquals(403, before.getResponse().getStatus());

        // 管理员改角色
        MvcResult changed = changeRole(admin, uid, "CANTEEN");
        assertEquals(200, changed.getResponse().getStatus());

        // 同一枚旧 token，再请求 → 马上就有权限了（过滤器每次重新加载用户权限）
        MvcResult after = mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), studentToken)).andReturn();
        assertEquals(200, after.getResponse().getStatus(), "改角色后旧 token 没生效，说明权限没有每次重新加载");
    }

    @Test
    @DisplayName("⭐ CANTEEN 被降回 CUSTOMER：旧 token 立刻失去接单权限（403）")
    void downgradeTakesEffectImmediately() throws Exception {
        String username = registerCustomer();
        int uid = userId(username);
        String admin = token("admin");

        changeRole(admin, uid, "CANTEEN");
        String token = this.token(username);   // 改完角色后登录，拿到的就是 CANTEEN 身份

        String orderId = createOrder(token("customer"), anyOnSaleDishId(), 1);
        assertEquals(200, mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), token)).andReturn().getResponse().getStatus());

        changeRole(admin, uid, "CUSTOMER");

        String order2 = createOrder(token("customer"), anyOnSaleDishId(), 1);
        MvcResult denied = mockMvc.perform(withToken(post("/orders/" + order2 + "/accept"), token)).andReturn();
        assertEquals(403, denied.getResponse().getStatus());
    }

    @Test
    @DisplayName("改成不存在的角色 → 400")
    void invalidRoleRejected() throws Exception {
        String username = registerCustomer();
        MvcResult r = changeRole(token("admin"), userId(username), "SUPER_USER");
        assertEquals(400, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("普通用户不能给自己改角色（403）")
    void cannotChangeOwnRole() throws Exception {
        String username = registerCustomer();
        String token = token(username);
        MvcResult r = changeRole(token, userId(username), "ADMIN");
        assertEquals(403, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("register 接口不能自己指定角色（永远注册成 CUSTOMER）")
    void registerIgnoresRoleField() throws Exception {
        String username = randomName("hack");
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"123456\",\"role\":\"ADMIN\"}"));
        String role = jdbcTemplate.queryForObject("SELECT role FROM users WHERE username = ?", String.class, username);
        assertEquals("CUSTOMER", role);
    }
}
