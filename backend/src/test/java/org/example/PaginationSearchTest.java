package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DisplayName("分页与搜索")
class PaginationSearchTest extends ApiTestSupport {

    private void createDishes(String adminToken, String prefix, int count) throws Exception {
        for (int i = 1; i <= count; i++) {
            mockMvc.perform(withToken(post("/dishes"), adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + prefix + i + "\",\"category\":\"测试类\",\"price\":1.5,"
                            + "\"description\":\"分页测试菜品\",\"status\":\"ON_SALE\"}"));
        }
    }

    @Test
    @DisplayName("菜品分页：只按关键字取，每页 5 条，共 12 条 → 3 页")
    void dishPagination() throws Exception {
        String admin = token("admin");
        String prefix = "分页菜" + randomName("k");
        createDishes(admin, prefix, 12);

        MvcResult page1 = getJson("/dishes?keyword=" + prefix + "&page=1&size=5", admin);
        JsonNode body = json(page1);
        assertEquals(12, body.get("total").asInt());
        assertEquals(3, body.get("pages").asInt());
        assertEquals(5, body.get("items").size());

        JsonNode page3 = json(getJson("/dishes?keyword=" + prefix + "&page=3&size=5", admin));
        assertEquals(2, page3.get("items").size());
    }

    @Test
    @DisplayName("菜品搜索：关键字命中名字，不命中别的菜")
    void dishSearch() throws Exception {
        String admin = token("admin");
        String prefix = "独一味" + randomName("s");
        createDishes(admin, prefix, 3);

        JsonNode body = json(getJson("/dishes?keyword=" + prefix, admin));
        assertEquals(3, body.get("total").asInt());
        for (JsonNode item : body.get("items")) {
            assertTrue(item.get("name").asText().startsWith(prefix));
        }
    }

    @Test
    @DisplayName("onSaleOnly=true 时不返回下架菜品")
    void onSaleOnly() throws Exception {
        JsonNode body = json(getJson("/dishes?onSaleOnly=true&size=50", token("customer")));
        for (JsonNode item : body.get("items")) {
            assertEquals("ON_SALE", item.get("status").asText());
        }
        assertTrue(body.get("total").asInt() > 0);
    }

    @Test
    @DisplayName("订单分页：下 6 单，每页 4 条 → 第 1 页 4 条、第 2 页 2 条")
    void orderPagination() throws Exception {
        String token = token(registerCustomer());
        int dishId = anyOnSaleDishId();
        for (int i = 0; i < 6; i++) {
            createOrder(token, dishId, 1);
        }

        JsonNode p1 = json(getJson("/orders/my?page=1&size=4", token));
        assertEquals(6, p1.get("total").asInt());
        assertEquals(4, p1.get("items").size());
        assertEquals(2, p1.get("pages").asInt());

        JsonNode p2 = json(getJson("/orders/my?page=2&size=4", token));
        assertEquals(2, p2.get("items").size());
    }

    @Test
    @DisplayName("订单按状态筛选：只返回该状态的单")
    void orderStatusFilter() throws Exception {
        String token = token(registerCustomer());
        String orderId = createOrder(token, anyOnSaleDishId(), 1);
        mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), token("merchant")));

        JsonNode accepted = json(getJson("/orders/my?status=ACCEPTED&size=50", token));
        for (JsonNode item : accepted.get("items")) {
            assertEquals("ACCEPTED", item.get("status").asText());
        }

        JsonNode pending = json(getJson("/orders/my?status=PENDING&size=50", token));
        for (JsonNode item : pending.get("items")) {
            assertEquals("PENDING", item.get("status").asText());
        }
    }

    @Test
    @DisplayName("用户分页与按角色筛选（管理员）")
    void userPagination() throws Exception {
        String admin = token("admin");
        JsonNode body = json(getJson("/users?role=CUSTOMER&page=1&size=5", admin));
        assertTrue(body.get("total").asInt() >= 1);
        assertTrue(body.get("items").size() <= 5);
        for (JsonNode item : body.get("items")) {
            assertTrue(item.get("roles").toString().contains("CUSTOMER"));
        }
        assertTrue(body.get("items").get(0).get("password") == null, "用户列表不能返回密码字段");
    }
}
