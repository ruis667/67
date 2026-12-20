package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.dao.OrderMessageDao;
import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 订单留言（客服）：顾客与商家围绕一笔订单沟通，归属校验，未读数。
 */
@DisplayName("订单留言：发留言、看留言、越权拦截、未读数")
class OrderMessageTest extends ApiTestSupport {

    @Autowired
    private OrderMessageDao messageDao;

    private MvcResult send(String token, String orderId, String content) throws Exception {
        return mockMvc.perform(withToken(post("/orders/" + orderId + "/messages"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\"}"))
                .andReturn();
    }

    private JsonNode list(String token, String orderId) throws Exception {
        MvcResult r = getJson("/orders/" + orderId + "/messages", token);
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return json(r);
    }

    private int unreadOf(String token, String orderId) throws Exception {
        MvcResult r = getJson("/orders/messages/unread", token);
        assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        JsonNode map = json(r);
        return map.has(orderId) ? map.get(orderId).asInt() : 0;
    }

    @Test
    @DisplayName("顾客和商家都能在自己有关的订单下留言，并按时间顺序看到全部留言")
    void customerAndMerchantCanChat() throws Exception {
        String customer = token("customer");
        String merchant = token("merchant");
        String orderId = createOrder(customer, anyOnSaleDishId(), 1);

        MvcResult c = send(customer, orderId, "请问还要多久送到？");
        assertEquals(200, c.getResponse().getStatus(), c.getResponse().getContentAsString());
        JsonNode cm = json(c);
        assertEquals("请问还要多久送到？", cm.get("content").asText());
        assertEquals("CUSTOMER", cm.get("senderRole").asText());

        MvcResult m = send(merchant, orderId, "正在备餐，大约 20 分钟");
        assertEquals(200, m.getResponse().getStatus(), m.getResponse().getContentAsString());
        assertEquals("MERCHANT", json(m).get("senderRole").asText());

        JsonNode all = list(customer, orderId);
        assertEquals(2, all.size());
        assertEquals("请问还要多久送到？", all.get(0).get("content").asText());
        assertEquals("正在备餐，大约 20 分钟", all.get(1).get("content").asText());
        // 昵称快照（演示库里是「商家店长」）
        assertFalse(all.get(1).get("senderName").asText().isBlank());
        assertEquals(userId("merchant"), all.get(1).get("senderId").asInt());
    }

    @Test
    @DisplayName("别的顾客不能看、也不能在这笔订单下留言 → 403")
    void strangerIsForbidden() throws Exception {
        String orderId = createOrder(token("customer"), anyOnSaleDishId(), 1);
        String stranger = token(registerCustomer());

        MvcResult view = getJson("/orders/" + orderId + "/messages", stranger);
        assertEquals(403, view.getResponse().getStatus(), view.getResponse().getContentAsString());

        MvcResult say = send(stranger, orderId, "我是来看热闹的");
        assertEquals(403, say.getResponse().getStatus(), say.getResponse().getContentAsString());

        assertEquals(0, list(token("customer"), orderId).size(), "被拒绝的留言不能入库");
    }

    @Test
    @DisplayName("留言内容为空或超过 500 个字符 → 400")
    void blankOrTooLongIsRejected() throws Exception {
        String customer = token("customer");
        String orderId = createOrder(customer, anyOnSaleDishId(), 1);

        MvcResult blank = send(customer, orderId, "   ");
        assertEquals(400, blank.getResponse().getStatus(), blank.getResponse().getContentAsString());

        MvcResult tooLong = send(customer, orderId, "长".repeat(501));
        assertEquals(400, tooLong.getResponse().getStatus(), tooLong.getResponse().getContentAsString());

        MvcResult edge = send(customer, orderId, "长".repeat(500));
        assertEquals(200, edge.getResponse().getStatus(), edge.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("订单不存在时看留言 / 发留言 → 404")
    void missingOrderIsNotFound() throws Exception {
        String customer = token("customer");

        assertEquals(404, getJson("/orders/999999/messages", customer).getResponse().getStatus());
        assertEquals(404, send(customer, "999999", "在吗").getResponse().getStatus());
    }

    @Test
    @DisplayName("未读数：别人发了 2 条我未读 2 条，打开留言后变为 0；自己发的不算未读")
    void unreadCountsOnlyOthersMessages() throws Exception {
        String customer = token("customer");
        String merchant = token("merchant");
        String orderId = createOrder(customer, anyOnSaleDishId(), 2);

        send(customer, orderId, "麻烦快一点");
        assertEquals(0, unreadOf(customer, orderId), "自己发的留言不算未读");
        assertEquals(1, unreadOf(merchant, orderId), "商家看到顾客的 1 条未读");

        send(merchant, orderId, "好的");
        send(merchant, orderId, "马上出发");
        assertEquals(2, unreadOf(customer, orderId));

        list(customer, orderId);
        assertEquals(0, unreadOf(customer, orderId), "打开留言窗口后应全部已读");
        assertEquals(1, unreadOf(merchant, orderId), "商家没打开窗口，顾客的留言仍未读");
    }

    @Test
    @DisplayName("商家的未读统计包含所有订单，顾客只能统计自己的订单")
    void unreadScopeFollowsVisibility() throws Exception {
        String customer = token("customer");
        String mine = createOrder(customer, anyOnSaleDishId(), 1);
        String other = createOrder(token(registerCustomer()), anyOnSaleDishId(), 1);
        String merchant = token("merchant");

        send(customer, mine, "麻烦快一点");
        send(token("customer"), mine, "不要辣");

        // 商家能看到所有订单：别的顾客的订单和我自己的订单各有 2 条未读
        send(merchant, other, "您的订单已受理");   // 让「另一笔订单」也有互动，不应计入我的未读
        JsonNode merchantMap = json(getJson("/orders/messages/unread", merchant));
        assertEquals(2, merchantMap.get(mine).asInt());
        assertEquals(0, merchantMap.path(other).asInt(), "商家自己发的留言不算商家的未读");

        // 顾客只统计自己的订单，而且自己发的不算
        JsonNode customerMap = json(getJson("/orders/messages/unread", customer));
        assertFalse(customerMap.has(mine), "自己发的留言不算未读");
        assertFalse(customerMap.has(other), "别人的订单不应该出现在我的未读统计里");
    }

    @Test
    @DisplayName("未登录不能看留言 → 401")
    void anonymousCannotRead() throws Exception {
        String orderId = createOrder(token("customer"), anyOnSaleDishId(), 1);

        MvcResult r = mockMvc.perform(get("/orders/" + orderId + "/messages")).andReturn();

        assertEquals(401, r.getResponse().getStatus());
    }

    @Test
    @DisplayName("已读位置只往后推进：重复打开留言不会丢失已读状态，也不会被更早的位置覆盖")
    void readPositionOnlyMovesForward() throws Exception {
        String customer = token("customer");
        String merchant = token("merchant");
        String orderId = createOrder(customer, anyOnSaleDishId(), 1);
        int merchantId = userId("merchant");

        send(customer, orderId, "麻烦快一点");
        list(merchant, orderId);                       // 第一次：写入商家的已读位置
        assertEquals(0, unreadOf(merchant, orderId));

        send(customer, orderId, "不要辣");
        assertEquals(1, unreadOf(merchant, orderId));
        list(merchant, orderId);                       // 第二次：已有记录，走「只往后推」的分支
        assertEquals(0, unreadOf(merchant, orderId));

        // 已读位置被更早的位置再次标记时，不能把已读状态改回去
        Integer before = jdbcTemplate.queryForObject(
                "SELECT last_read_id FROM order_message_reads WHERE order_id = ? AND user_id = ?",
                Integer.class, Integer.parseInt(orderId), merchantId);
        messageDao.markRead(Integer.parseInt(orderId), merchantId, 1);
        Integer after = jdbcTemplate.queryForObject(
                "SELECT last_read_id FROM order_message_reads WHERE order_id = ? AND user_id = ?",
                Integer.class, Integer.parseInt(orderId), merchantId);
        assertEquals(before, after, "已读位置不应倒退");
        assertEquals(0, unreadOf(merchant, orderId), "更早的已读位置不应使未读数变回大于 0");
    }
}
