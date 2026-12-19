package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 外卖配送地址：下单必须填写配送地址，商家可以按地址搜索订单。
 */
@DisplayName("配送地址：下单必填，商家可按地址搜索")
class DeliveryAddressTest extends ApiTestSupport {

    /** 下一单，addressJson 为空串表示请求体里不带 address 字段 */
    private MvcResult orderWithAddress(String token, String addressJson) throws Exception {
        String body = "{\"items\":[{\"dishId\":" + anyOnSaleDishId() + ",\"quantity\":1}]" + addressJson + "}";
        return mockMvc.perform(withToken(post("/orders"), token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    private int orderCount() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders", Integer.class);
    }

    /** 兼容带不带 {code,message,data} 外层的返回体 */
    private JsonNode data(MvcResult r) throws Exception {
        JsonNode node = json(r);
        return node.has("data") && node.get("data").isObject() ? node.get("data") : node;
    }

    @Test
    @DisplayName("不填配送地址：400，且不生成订单")
    void missingAddressRejected() throws Exception {
        int before = orderCount();
        MvcResult r = orderWithAddress(token("customer"), "");
        assertEquals(400, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertTrue(json(r).get("message").asText().contains("请填写配送地址"),
                json(r).get("message").asText());
        assertEquals(before, orderCount(), "缺少配送地址时不能生成订单");
    }

    @Test
    @DisplayName("配送地址全是空格：400")
    void blankAddressRejected() throws Exception {
        MvcResult r = orderWithAddress(token("customer"), ",\"address\":\"   \"");
        assertEquals(400, r.getResponse().getStatus(), r.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("配送地址超过 200 个字符：400")
    void tooLongAddressRejected() throws Exception {
        MvcResult r = orderWithAddress(token("customer"), ",\"address\":\"" + "a".repeat(201) + "\"");
        assertEquals(400, r.getResponse().getStatus(), r.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("填写配送地址：下单成功，订单详情返回该地址，商家可按地址搜到这一单")
    void addressSavedAndSearchable() throws Exception {
        String marker = "配送测试_" + randomName("楼");
        MvcResult created = orderWithAddress(token("customer"), ",\"address\":\"" + marker + "\"");
        assertEquals(200, created.getResponse().getStatus(), created.getResponse().getContentAsString());
        JsonNode order = data(created);
        assertEquals(marker, order.get("address").asText());

        String orderId = order.get("id").asText();
        MvcResult detail = getJson("/orders/" + orderId, token("customer"));
        assertEquals(200, detail.getResponse().getStatus());
        assertEquals(marker, data(detail).get("address").asText());

        MvcResult searched = getJson("/orders?keyword=" + marker, token("merchant"));
        assertEquals(200, searched.getResponse().getStatus());
        JsonNode items = data(searched).get("items");
        boolean found = false;
        for (JsonNode item : items) {
            found |= orderId.equals(item.get("id").asText());
        }
        assertTrue(found, "商家应能按配送地址搜索到订单");
    }
}
