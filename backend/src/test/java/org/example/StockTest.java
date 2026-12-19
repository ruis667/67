package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * 库存与售罄：下单扣库存、库存不足拒绝、取消 / 驳回回补库存、不限量不受影响。
 */
@DisplayName("库存与售罄：下单扣减、不足拒绝、取消 / 驳回回补")
class StockTest extends ApiTestSupport {

    /** 直接插一条有库存限制的测试菜品，避免依赖种子数据的具体数字 */
    private int newDish(int stock) {
        String name = randomName("库存测试菜");
        jdbcTemplate.update(
                "INSERT INTO dishes (name, category, price, description, status, stock) VALUES (?, ?, ?, ?, ?, ?)",
                name, "测试", 10.00, "库存测试用", "ON_SALE", stock);
        return jdbcTemplate.queryForObject("SELECT id FROM dishes WHERE name = ?", Integer.class, name);
    }

    private int stock(int dishId) {
        return jdbcTemplate.queryForObject("SELECT stock FROM dishes WHERE id = ?", Integer.class, dishId);
    }

    private MvcResult order(String token, int dishId, int quantity) throws Exception {
        return mockMvc.perform(withToken(post("/orders"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":" + dishId + ",\"quantity\":" + quantity + "}],\"address\":\"测试地址\"}"))
                .andReturn();
    }

    @Test
    @DisplayName("下单 2 份，库存减少 2")
    void orderingDeductsStock() throws Exception {
        int dishId = newDish(5);

        MvcResult r = order(customerToken(), dishId, 2);

        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertEquals(3, stock(dishId));
    }

    @Test
    @DisplayName("库存只有 1 份却买 2 份 → 409，库存不变")
    void insufficientStockIsRejected() throws Exception {
        int dishId = newDish(1);

        MvcResult r = order(customerToken(), dishId, 2);

        assertEquals(409, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertEquals(1, stock(dishId));
    }

    @Test
    @DisplayName("库存为 0（售罄）的菜不能下单，也不出现在「只看在售」列表里")
    void soldOutDishCannotBeOrdered() throws Exception {
        int dishId = newDish(0);
        String token = customerToken();

        MvcResult r = order(token, dishId, 1);

        assertEquals(400, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        JsonNode page = json(getJson("/dishes?onSaleOnly=true&size=50", token));
        for (JsonNode d : page.get("items")) {
            assertNotEquals(dishId, d.get("id").asInt(), "售罄的菜不应出现在在售列表");
        }
    }

    @Test
    @DisplayName("顾客取消待接单订单后，库存恢复")
    void cancelRestoresStock() throws Exception {
        int dishId = newDish(5);
        String token = customerToken();
        String orderId = createOrder(token, dishId, 2);
        assertEquals(3, stock(dishId));

        MvcResult r = mockMvc.perform(withToken(post("/orders/" + orderId + "/cancel"), token)).andReturn();

        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertEquals(5, stock(dishId));
    }

    @Test
    @DisplayName("商家驳回订单后，库存恢复")
    void rejectRestoresStock() throws Exception {
        int dishId = newDish(4);
        String orderId = createOrder(customerToken(), dishId, 3);
        assertEquals(1, stock(dishId));

        MvcResult r = mockMvc.perform(withToken(post("/orders/" + orderId + "/reject"), token("merchant"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"菜品售罄\"}"))
                .andReturn();

        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertEquals(4, stock(dishId));
    }

    @Test
    @DisplayName("不限量（stock = -1）的菜：下单和取消都不改变库存")
    void unlimitedStockNeverChanges() throws Exception {
        int dishId = newDish(-1);
        String token = customerToken();
        String orderId = createOrder(token, dishId, 3);
        assertEquals(-1, stock(dishId));

        mockMvc.perform(withToken(post("/orders/" + orderId + "/cancel"), token)).andReturn();

        assertEquals(-1, stock(dishId));
    }

    @Test
    @DisplayName("一单里后面的菜库存不足 → 整单失败，前面已扣的库存会回滚")
    void failedOrderRollsBackEarlierDeductions() throws Exception {
        int okDish = newDish(5);
        int shortDish = newDish(1);
        String body = "{\"items\":[{\"dishId\":" + okDish + ",\"quantity\":2},{\"dishId\":" + shortDish + ",\"quantity\":2}],\"address\":\"测试地址\"}";

        MvcResult r = mockMvc.perform(withToken(post("/orders"), customerToken())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();

        assertEquals(409, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertEquals(5, stock(okDish), "整单失败后，已扣的库存必须还回去");
        assertEquals(1, stock(shortDish));
    }

    @Test
    @DisplayName("管理员修改菜品时没传 stock → 保持原库存；新增菜品没传 stock → 默认不限量")
    void adminUpdateKeepsStockWhenOmitted() throws Exception {
        int dishId = newDish(7);
        String admin = token("admin");

        MvcResult update = mockMvc.perform(withToken(put("/dishes/" + dishId), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"库存测试改名\",\"category\":\"测试\",\"price\":12.00,\"description\":\"改价\",\"status\":\"ON_SALE\"}"))
                .andReturn();

        assertEquals(200, update.getResponse().getStatus(), update.getResponse().getContentAsString());
        assertEquals(7, stock(dishId));

        MvcResult create = mockMvc.perform(withToken(post("/dishes"), admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + randomName("不限量菜") + "\",\"category\":\"测试\",\"price\":5.00,\"description\":\"不限量\"}"))
                .andReturn();

        assertEquals(200, create.getResponse().getStatus(), create.getResponse().getContentAsString());
        JsonNode created = json(create);
        if (created.has("data")) {           // 菜品接口返回 {success, message, data}
            created = created.get("data");
        }
        assertEquals(-1, created.get("stock").asInt());
        assertTrue(created.get("unlimitedStock").asBoolean());
    }

    private String customerToken() throws Exception {
        return token("customer");
    }
}
