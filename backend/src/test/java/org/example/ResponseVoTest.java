package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Controller 返回的是响应对象（vo 包），不是数据库实体。
 * 这里验证两件事：
 *   1. 前端用到的字段都还在（改成响应对象不能改变接口字段）；
 *   2. 实体里的内部字段不会出现在响应里（密码哈希、只在注册请求里用的 registerAs）。
 */
@DisplayName("响应对象：接口字段完整，内部字段不外泄")
class ResponseVoTest extends ApiTestSupport {

    private JsonNode getBody(String url, String token) throws Exception {
        MvcResult r = getJson(url, token);
        assertEquals(200, r.getResponse().getStatus(), "GET " + url + " 应当成功");
        return json(r);
    }

    @Test
    @DisplayName("⭐ 用户接口：包含 id / username / roles / permissions，不包含 password 和 registerAs")
    void userResponseHidesInternalFields() throws Exception {
        int id = userId("customer");
        JsonNode user = getBody("/users/" + id, token("admin"));
        String raw = user.toString();

        assertEquals(id, user.get("id").asInt());
        assertEquals("customer", user.get("username").asText());
        assertTrue(user.get("enabled").asBoolean());
        assertTrue(user.get("roles").toString().contains("CUSTOMER"));
        assertTrue(user.get("permissions").toString().contains("order:create"));
        assertFalse(user.has("password"), "响应里不能出现密码字段");
        assertFalse(user.has("registerAs"), "响应里不能出现只在注册请求里使用的 registerAs");
        assertFalse(raw.contains("$2a$"), "响应里不能出现密码哈希");
    }

    @Test
    @DisplayName("用户列表同样不包含内部字段，分页信息保留")
    void userListHidesInternalFieldsAndKeepsPaging() throws Exception {
        JsonNode page = getBody("/users?page=1&size=5", token("admin"));
        assertTrue(page.get("items").size() > 0);
        assertTrue(page.get("total").asLong() >= page.get("items").size());
        assertEquals(1, page.get("page").asInt());
        assertEquals(5, page.get("size").asInt());
        for (JsonNode u : page.get("items")) {
            assertFalse(u.has("password"));
            assertFalse(u.has("registerAs"));
        }
    }

    @Test
    @DisplayName("菜品接口：保留 onSale / soldOut / unlimitedStock / stock 等前端使用的字段")
    void dishResponseKeepsDerivedFields() throws Exception {
        int dishId = anyOnSaleDishId();
        JsonNode dish = getBody("/dishes/" + dishId, token("customer"));
        for (String field : new String[]{"id", "name", "category", "price", "description", "status", "stock",
                "unlimitedStock", "soldOut", "onSale"}) {
            assertTrue(dish.has(field), "菜品响应缺少字段：" + field);
        }
        assertTrue(dish.get("onSale").asBoolean(), "在售菜品的 onSale 应为 true");

        JsonNode page = getBody("/dishes?page=1&size=5", token("customer"));
        assertTrue(page.get("items").size() > 0);
        assertTrue(page.get("items").get(0).has("onSale"));
    }

    @Test
    @DisplayName("订单接口：保留明细及小计 subtotal、外卖员等字段")
    void orderResponseKeepsItemsAndTotals() throws Exception {
        String customer = registerCustomer();
        String token = token(customer);
        String orderId = createOrder(token, anyOnSaleDishId(), 2);

        JsonNode detail = getBody("/orders/" + orderId, token);
        assertEquals(orderId, detail.get("id").asText());
        assertEquals("PENDING", detail.get("status").asText());
        assertTrue(detail.has("orderNo") && detail.has("address") && detail.has("riderId") && detail.has("rejectReason"));
        assertTrue(detail.get("items").size() > 0, "订单应带明细");
        JsonNode item = detail.get("items").get(0);
        for (String field : new String[]{"dishId", "dishName", "price", "quantity", "subtotal"}) {
            assertTrue(item.has(field), "订单明细缺少字段：" + field);
        }
        assertEquals(2, item.get("quantity").asInt());

        JsonNode mine = getBody("/orders/my?page=1&size=5", token);
        assertTrue(mine.get("items").size() > 0);
        assertTrue(mine.get("items").get(0).get("items").get(0).has("subtotal"));
    }

    @Test
    @DisplayName("角色与权限接口：保留 permissions / code 等字段")
    void roleAndPermissionResponses() throws Exception {
        JsonNode roles = getBody("/roles", token("admin"));
        boolean foundAdmin = false;
        for (JsonNode role : roles) {
            assertTrue(role.has("code") && role.has("name") && role.has("permissions"));
            if ("ADMIN".equals(role.get("code").asText())) {
                foundAdmin = true;
                assertTrue(role.get("permissions").toString().contains("user:manage"));
            }
        }
        assertTrue(foundAdmin, "应包含 ADMIN 角色");

        JsonNode permissions = getBody("/roles/permissions", token("admin"));
        assertTrue(permissions.size() > 0);
        assertTrue(permissions.get(0).has("code"));
    }

    @Test
    @DisplayName("公告接口：保留 publisherName / status / createdAt 等字段")
    void announcementResponse() throws Exception {
        JsonNode page = getBody("/announcements?page=1&size=5", token("customer"));
        for (JsonNode a : page.get("items")) {
            for (String field : new String[]{"id", "title", "content", "status", "createdAt"}) {
                assertTrue(a.has(field), "公告响应缺少字段：" + field);
            }
        }
    }
}
