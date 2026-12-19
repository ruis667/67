package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@DisplayName("核心业务：下单 → 接单 → 完成 / 驳回 / 取消（状态机）")
class OrderFlowTest extends ApiTestSupport {

    private String customerToken() throws Exception {
        return token("customer");
    }

    @Test
    @DisplayName("下单：总价由后端按数据库价格算，不信任前端")
    void totalIsComputedByServer() throws Exception {
        int dishId = anyOnSaleDishId();
        BigDecimal price = jdbcTemplate.queryForObject("SELECT price FROM dishes WHERE id = ?", BigDecimal.class, dishId);
        String token = customerToken();

        MvcResult r = mockMvc.perform(withToken(post("/orders"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":" + dishId + ",\"quantity\":2}],\"remark\":\"少放辣\",\"address\":\"测试地址 1 号楼 101\"}"))
                .andReturn();
        JsonNode body = json(r);
        assertEquals(200, r.getResponse().getStatus(), body.toString());
        assertEquals("PENDING", body.get("status").asText());
        assertEquals(0, price.multiply(BigDecimal.valueOf(2)).compareTo(body.get("totalAmount").decimalValue()));
        assertEquals(2, body.get("items").get(0).get("quantity").asInt());
        assertNotNull(body.get("orderNo").asText());
    }

    @Test
    @DisplayName("完整流程：PENDING → ACCEPTED（商家接单）→ COMPLETED（送达）")
    void fullFlow() throws Exception {
        String token = customerToken();
        String orderId = createOrder(token, anyOnSaleDishId(), 1);
        String merchant = token("merchant");

        MvcResult accept = mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), merchant)).andReturn();
        assertEquals(200, accept.getResponse().getStatus());
        assertEquals("ACCEPTED", json(accept).get("status").asText());

        MvcResult complete = mockMvc.perform(withToken(post("/orders/" + orderId + "/complete"), merchant)).andReturn();
        assertEquals(200, complete.getResponse().getStatus());
        assertEquals("COMPLETED", json(complete).get("status").asText());
    }

    @Test
    @DisplayName("驳回必须填原因：不填 400，填了变成 REJECTED 且原因入库")
    void rejectRequiresReason() throws Exception {
        String orderId = createOrder(customerToken(), anyOnSaleDishId(), 1);
        String merchant = token("merchant");

        MvcResult noReason = mockMvc.perform(withToken(post("/orders/" + orderId + "/reject"), merchant)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andReturn();
        assertEquals(400, noReason.getResponse().getStatus());

        MvcResult ok = mockMvc.perform(withToken(post("/orders/" + orderId + "/reject"), merchant)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"今天没有这道菜了\"}")).andReturn();
        assertEquals(200, ok.getResponse().getStatus());
        assertEquals("REJECTED", json(ok).get("status").asText());
        assertEquals("今天没有这道菜了", json(ok).get("rejectReason").asText());
    }

    @Test
    @DisplayName("非法状态跳转：待接单不能直接完成（409）")
    void cannotCompletePending() throws Exception {
        String orderId = createOrder(customerToken(), anyOnSaleDishId(), 1);
        MvcResult r = mockMvc.perform(withToken(post("/orders/" + orderId + "/complete"), token("merchant"))).andReturn();
        assertEquals(409, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("非法状态跳转：已完成的单不能再接单（409）")
    void cannotAcceptCompleted() throws Exception {
        String orderId = createOrder(customerToken(), anyOnSaleDishId(), 1);
        String merchant = token("merchant");
        mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), merchant)).andReturn();
        mockMvc.perform(withToken(post("/orders/" + orderId + "/complete"), merchant)).andReturn();

        MvcResult again = mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), merchant)).andReturn();
        assertEquals(409, again.getResponse().getStatus());
    }

    @Test
    @DisplayName("顾客只能取消「待接单」的订单；已接单后取消 → 409")
    void cancelRules() throws Exception {
        String token = customerToken();
        String pending = createOrder(token, anyOnSaleDishId(), 1);
        MvcResult ok = mockMvc.perform(withToken(post("/orders/" + pending + "/cancel"), token)).andReturn();
        assertEquals(200, ok.getResponse().getStatus());
        assertEquals("CANCELLED", json(ok).get("status").asText());

        String accepted = createOrder(token, anyOnSaleDishId(), 1);
        mockMvc.perform(withToken(post("/orders/" + accepted + "/accept"), token("merchant"))).andReturn();
        MvcResult conflict = mockMvc.perform(withToken(post("/orders/" + accepted + "/cancel"), token)).andReturn();
        assertEquals(409, conflict.getResponse().getStatus());
    }

    @Test
    @DisplayName("非法输入：空明细 / 数量为 0 / 数量超 99 / 菜品不存在 / 菜品已下架 → 400")
    void invalidInputs() throws Exception {
        String token = customerToken();
        int dishId = anyOnSaleDishId();

        assertEquals(400, postOrder(token, "{\"items\":[]}").getResponse().getStatus());
        assertEquals(400, postOrder(token, "{\"items\":[{\"dishId\":" + dishId + ",\"quantity\":0}]}").getResponse().getStatus());
        assertEquals(400, postOrder(token, "{\"items\":[{\"dishId\":" + dishId + ",\"quantity\":100}]}").getResponse().getStatus());
        assertEquals(400, postOrder(token, "{\"items\":[{\"dishId\":999999,\"quantity\":1}]}").getResponse().getStatus());
        assertEquals(400, postOrder(token, "{\"items\":[{\"dishId\":" + offSaleDishId() + ",\"quantity\":1}]}").getResponse().getStatus());
    }

    @Test
    @DisplayName("订单不存在 → 404")
    void orderNotFound() throws Exception {
        assertEquals(404, getJson("/orders/999999", token("customer")).getResponse().getStatus());
    }

    private MvcResult postOrder(String token, String body) throws Exception {
        return mockMvc.perform(withToken(post("/orders"), token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    @Test
    @DisplayName("分页参数非法（page=0）不会崩，自动按第 1 页处理")
    void pageZeroFallsBack() throws Exception {
        assertEquals(200, getJson("/orders/my?page=0&size=0", token("customer")).getResponse().getStatus());
    }

    @Test
    @DisplayName("状态筛选参数非法 → 400")
    void invalidStatusFilter() throws Exception {
        assertEquals(400, getJson("/orders/my?status=NOT_A_STATUS", token("customer")).getResponse().getStatus());
    }

    @Test
    @DisplayName("GET /dishes 未登录 → 401")
    void dishesRequireLogin() throws Exception {
        assertEquals(401, mockMvc.perform(get("/dishes")).andReturn().getResponse().getStatus());
    }
}
