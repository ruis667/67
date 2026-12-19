package org.example;

import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("RBAC：角色 × 权限矩阵（403 越权拦截）")
class RbacTest extends ApiTestSupport {

    private static final String DISH_JSON =
            "{\"name\":\"测试菜\",\"category\":\"荤菜\",\"price\":9.9,\"description\":\"测试\",\"status\":\"ON_SALE\"}";

    @Test
    @DisplayName("CUSTOMER 不能新增菜品（403）")
    void customerCannotCreateDish() throws Exception {
        String token = token("customer");
        MvcResult r = mockMvc.perform(withToken(post("/dishes"), token)
                .contentType(MediaType.APPLICATION_JSON).content(DISH_JSON)).andReturn();
        assertEquals(403, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("CUSTOMER 不能看用户列表（403）")
    void customerCannotListUsers() throws Exception {
        assertEquals(403, getJson("/users", token("customer")).getResponse().getStatus());
    }

    @Test
    @DisplayName("CUSTOMER 不能接单（403）")
    void customerCannotAccept() throws Exception {
        String customerToken = token("customer");
        String orderId = createOrder(customerToken, anyOnSaleDishId(), 1);
        MvcResult r = mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), customerToken)).andReturn();
        assertEquals(403, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("MERCHANT 不能新增菜品（403）")
    void merchantCannotCreateDish() throws Exception {
        MvcResult r = mockMvc.perform(withToken(post("/dishes"), token("merchant"))
                .contentType(MediaType.APPLICATION_JSON).content(DISH_JSON)).andReturn();
        assertEquals(403, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("MERCHANT 可以看全部订单（200）")
    void merchantCanListAllOrders() throws Exception {
        assertEquals(200, getJson("/orders", token("merchant")).getResponse().getStatus());
    }

    @Test
    @DisplayName("MERCHANT 不能管理用户（403）")
    void merchantCannotManageUsers() throws Exception {
        assertEquals(403, getJson("/users", token("merchant")).getResponse().getStatus());
    }

    @Test
    @DisplayName("ADMIN 可以看用户列表和角色矩阵（200）")
    void adminCanListUsers() throws Exception {
        String token = token("admin");
        assertEquals(200, getJson("/users", token).getResponse().getStatus());
        assertEquals(200, getJson("/users/roles", token).getResponse().getStatus());
    }

    @Test
    @DisplayName("ADMIN 可以新增菜品（200）")
    void adminCanCreateDish() throws Exception {
        MvcResult r = mockMvc.perform(withToken(post("/dishes"), token("admin"))
                .contentType(MediaType.APPLICATION_JSON).content(DISH_JSON)).andReturn();
        assertEquals(200, r.getResponse().getStatus());
    }
}
