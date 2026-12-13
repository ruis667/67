package org.example;

import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DisplayName("越权：改/看别人的数据被拦截（403）")
class OwnershipTest extends ApiTestSupport {

    @Test
    @DisplayName("学生 A 的订单，学生 B 看不到（403）")
    void otherStudentCannotReadOrder() throws Exception {
        String tokenA = token(registerCustomer());
        String tokenB = token(registerCustomer());
        String orderId = createOrder(tokenA, anyOnSaleDishId(), 1);

        assertEquals(200, getJson("/orders/" + orderId, tokenA).getResponse().getStatus());
        assertEquals(403, getJson("/orders/" + orderId, tokenB).getResponse().getStatus());
    }

    @Test
    @DisplayName("学生 B 不能取消学生 A 的订单（403）")
    void otherStudentCannotCancelOrder() throws Exception {
        String tokenA = token(registerCustomer());
        String tokenB = token(registerCustomer());
        String orderId = createOrder(tokenA, anyOnSaleDishId(), 1);

        MvcResult r = mockMvc.perform(withToken(post("/orders/" + orderId + "/cancel"), tokenB)).andReturn();
        assertEquals(403, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("食堂 / 管理员可以看任意订单（200）")
    void staffCanReadAnyOrder() throws Exception {
        String orderId = createOrder(token(registerCustomer()), anyOnSaleDishId(), 1);
        assertEquals(200, getJson("/orders/" + orderId, token("canteen")).getResponse().getStatus());
        assertEquals(200, getJson("/orders/" + orderId, token("admin")).getResponse().getStatus());
    }

    @Test
    @DisplayName("学生看不到「全部订单」列表（403），只能看自己的")
    void customerCannotListAllOrders() throws Exception {
        assertEquals(403, getJson("/orders", token("customer")).getResponse().getStatus());
        assertEquals(200, getJson("/orders/my", token("customer")).getResponse().getStatus());
    }

    @Test
    @DisplayName("我的订单列表里不会混进别人的单")
    void myOrdersOnlyMine() throws Exception {
        String tokenA = token(registerCustomer());
        String tokenB = token(registerCustomer());
        createOrder(tokenA, anyOnSaleDishId(), 1);
        createOrder(tokenB, anyOnSaleDishId(), 1);

        String body = getJson("/orders/my?size=50", tokenA).getResponse().getContentAsString();
        String username = json(getJson("/auth/current", tokenA)).get("username").asText();
        assertEquals(true, body.contains(username) || body.contains("\"userId\":"), body);
        // A 的列表里每个订单的 userId 都必须是 A 自己
        int uid = userId(username);
        var arr = om.readTree(body).get("items");
        for (var node : arr) {
            assertEquals(uid, node.get("userId").asInt());
        }
    }

    @Test
    @DisplayName("不存在的用户 id 改角色 → 404")
    void changeRoleOfUnknownUser() throws Exception {
        MvcResult r = mockMvc.perform(withToken(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .put("/users/999999/roles"), token("admin"))
                .contentType("application/json").content("{\"roles\":[\"CANTEEN\"]}")).andReturn();
        assertEquals(404, r.getResponse().getStatus());
    }
}
