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

/**
 * 外卖员：注册为外卖员、接配送单、确认送达、参与订单留言，以及越权拦截。
 */
@DisplayName("外卖员：注册、接配送单、确认送达、订单留言")
class RiderTest extends ApiTestSupport {

    /** 注册一个外卖员，返回用户名 */
    private String newRider() throws Exception {
        String username = randomName("rider");
        MvcResult r = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD
                        + "\",\"nickname\":\"外卖小哥\",\"registerAs\":\"RIDER\"}")).andReturn();
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return username;
    }

    /** 顾客下一单并由商家接单，得到一笔「备餐中」的可配送订单 */
    private String acceptedOrder() throws Exception {
        String orderId = createOrder(token("customer"), anyOnSaleDishId(), 1);
        MvcResult r = mockMvc.perform(withToken(post("/orders/" + orderId + "/accept"), token("merchant"))).andReturn();
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return orderId;
    }

    private JsonNode deliverable(String token) throws Exception {
        MvcResult r = getJson("/orders/deliverable", token);
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return json(r);
    }

    private boolean contains(JsonNode orders, String orderId) {
        for (JsonNode o : orders) {
            if (orderId.equals(o.get("id").asText())) {
                return true;
            }
        }
        return false;
    }

    private MvcResult grab(String token, String orderId) throws Exception {
        return mockMvc.perform(withToken(post("/orders/" + orderId + "/grab"), token)).andReturn();
    }

    @Test
    @DisplayName("注册时选择外卖员 → 角色为 RIDER，有接单权限但不能下单")
    void registerAsRider() throws Exception {
        String username = newRider();
        String token = token(username);

        MvcResult me = getJson("/auth/current", token);
        JsonNode user = json(me);
        assertEquals("RIDER", user.get("roles").get(0).asText());
        JsonNode perms = user.get("permissions");
        boolean canGrab = false;
        boolean canOrder = false;
        for (JsonNode p : perms) {
            if ("order:grab".equals(p.asText())) canGrab = true;
            if ("order:create".equals(p.asText())) canOrder = true;
        }
        assertTrue(canGrab, "外卖员应拥有接单权限");
        assertFalse(canOrder, "外卖员不能下单");
        assertNotNull(user.get("id"));

        assertEquals(200, getJson("/orders/deliverable", token).getResponse().getStatus());

        MvcResult order = mockMvc.perform(withToken(post("/orders"), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[{\"dishId\":" + anyOnSaleDishId() + ",\"quantity\":1}],\"address\":\"测试地址\"}")).andReturn();
        assertEquals(403, order.getResponse().getStatus(), "外卖员没有下单权限");
    }

    @Test
    @DisplayName("不选身份注册仍是顾客；想通过注册成为管理员 → 400")
    void registerRoleIsRestricted() throws Exception {
        String username = registerCustomer();
        JsonNode roles = json(getJson("/auth/current", token(username))).get("roles");
        assertEquals("CUSTOMER", roles.get(0).asText());

        MvcResult r = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + randomName("boss") + "\",\"password\":\"" + PASSWORD + "\",\"registerAs\":\"ADMIN\"}")).andReturn();
        assertEquals(400, r.getResponse().getStatus(), r.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("外卖员接下配送单后，订单出现在「我的配送」，顾客能看到外卖员")
    void grabAssignsRider() throws Exception {
        String orderId = acceptedOrder();
        String rider = newRider();
        String token = token(rider);

        assertTrue(contains(deliverable(token).get("available"), orderId), "商家接单后应出现在可接列表");

        MvcResult r = grab(token, orderId);
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertEquals(userId(rider), json(r).get("riderId").asInt());
        assertEquals("外卖小哥", json(r).get("riderName").asText());

        JsonNode board = deliverable(token);
        assertFalse(contains(board.get("available"), orderId), "接走后不再出现在可接列表");
        assertTrue(contains(board.get("mine"), orderId), "应出现在我的配送");

        JsonNode mine = json(getJson("/orders/my?size=50", token("customer"))).get("items");
        assertTrue(contains(mine, orderId));
        for (JsonNode o : mine) {
            if (orderId.equals(o.get("id").asText())) {
                assertEquals("外卖小哥", o.get("riderName").asText(), "顾客能看到是谁在送");
            }
        }
    }

    @Test
    @DisplayName("同一笔配送单只能被一个外卖员接走，第二个人 → 409")
    void onlyOneRiderCanGrab() throws Exception {
        String orderId = acceptedOrder();
        assertEquals(200, grab(token(newRider()), orderId).getResponse().getStatus());

        MvcResult second = grab(token(newRider()), orderId);

        assertEquals(409, second.getResponse().getStatus(), second.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("商家还没接单的订单不能接配送 → 409")
    void cannotGrabPendingOrder() throws Exception {
        String orderId = createOrder(token("customer"), anyOnSaleDishId(), 1);

        MvcResult r = grab(token(newRider()), orderId);

        assertEquals(409, r.getResponse().getStatus(), r.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("外卖员确认送达后订单完成；别的配送单不能替他确认")
    void deliverCompletesOrder() throws Exception {
        String orderId = acceptedOrder();
        String token = token(newRider());
        grab(token, orderId);

        MvcResult other = mockMvc.perform(withToken(post("/orders/" + orderId + "/deliver"), token(newRider()))).andReturn();
        assertEquals(403, other.getResponse().getStatus(), "不是自己接的单不能确认送达");

        MvcResult r = mockMvc.perform(withToken(post("/orders/" + orderId + "/deliver"), token)).andReturn();
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        assertEquals("COMPLETED", json(r).get("status").asText());

        MvcResult again = mockMvc.perform(withToken(post("/orders/" + orderId + "/deliver"), token)).andReturn();
        assertEquals(409, again.getResponse().getStatus(), "已完成的订单不能重复确认");
    }

    @Test
    @DisplayName("接单后订单留言里自动出现通知；外卖员能在这笔订单下留言，别的订单不行")
    void riderJoinsOrderChat() throws Exception {
        String orderId = acceptedOrder();
        String rider = newRider();
        String token = token(rider);
        grab(token, orderId);

        JsonNode messages = json(getJson("/orders/" + orderId + "/messages", token));
        boolean hasNotice = false;
        for (JsonNode m : messages) {
            if ("SYSTEM".equals(m.get("senderRole").asText()) && m.get("content").asText().contains("已接单")) {
                hasNotice = true;
            }
        }
        assertTrue(hasNotice, "接单后应有一条系统通知");

        MvcResult say = mockMvc.perform(withToken(post("/orders/" + orderId + "/messages"), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"已到店取餐，预计 15 分钟送达\"}")).andReturn();
        assertEquals(200, say.getResponse().getStatus(), say.getResponse().getContentAsString());
        assertEquals("RIDER", json(say).get("senderRole").asText());

        String otherOrder = acceptedOrder();
        MvcResult stranger = getJson("/orders/" + otherOrder + "/messages", token);
        assertEquals(403, stranger.getResponse().getStatus(), "没接的单不能看留言");
    }

    @Test
    @DisplayName("顾客在订单下留言后，接单的外卖员看到 1 条未读")
    void riderSeesUnreadFromCustomer() throws Exception {
        String orderId = acceptedOrder();
        String rider = newRider();
        String token = token(rider);
        grab(token, orderId);

        mockMvc.perform(withToken(post("/orders/" + orderId + "/messages"), token("customer"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"放在门口就行\"}")).andReturn();

        JsonNode map = json(getJson("/orders/messages/unread", token));
        assertEquals(1, map.get(orderId).asInt());
        assertFalse(json(getJson("/orders/messages/unread", token(newRider()))).has(orderId),
                "别的订单不应计入一个无关外卖员的未读");
    }

    @Test
    @DisplayName("接单的外卖员可以查看订单详情，没接单的外卖员 → 403")
    void riderCanReadOwnOrderDetail() throws Exception {
        String orderId = acceptedOrder();
        String token = token(newRider());
        grab(token, orderId);

        assertEquals(200, getJson("/orders/" + orderId, token).getResponse().getStatus());
        assertEquals(403, getJson("/orders/" + orderId, token(newRider())).getResponse().getStatus());
    }

    @Test
    @DisplayName("顾客和商家没有接配送单的权限 → 403")
    void customerAndMerchantCannotGrab() throws Exception {
        String orderId = acceptedOrder();

        assertEquals(403, grab(token("customer"), orderId).getResponse().getStatus());
        assertEquals(403, grab(token("merchant"), orderId).getResponse().getStatus());
        assertEquals(403, getJson("/orders/deliverable", token("customer")).getResponse().getStatus());
    }
}
