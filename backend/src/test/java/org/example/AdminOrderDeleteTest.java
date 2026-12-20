package org.example;

import org.example.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 管理员删除订单：让「订单」具备完整的增删改查（下单 / 查询 / 状态流转与取消 / 删除）。
 * 规则：
 *   - 只有拥有 order:delete 权限的角色（默认仅管理员）可以删除，其他人 → 403；
 *   - 只能删除已结束的订单（已完成 / 已驳回 / 已取消），进行中的 → 409；
 *   - 订单不存在 → 404；
 *   - 明细、留言、已读记录随订单一起删除，不留孤儿数据。
 */
@DisplayName("管理员删除订单：权限 / 已结束才能删 / 级联清理")
class AdminOrderDeleteTest extends ApiTestSupport {

    @org.junit.jupiter.api.BeforeEach
    void ensureRider() {
        ensureUser("rider", "RIDER");
    }

    /** 顾客下一单并取消，得到一笔「已取消」的订单，返回订单号 */
    private int cancelledOrder(String customer) throws Exception {
        String token = token(customer);
        String id = createOrder(token, anyOnSaleDishId(), 1);
        MvcResult cancel = mockMvc.perform(withToken(post("/orders/" + id + "/cancel"), token)).andReturn();
        assertEquals(200, cancel.getResponse().getStatus(), "取消订单应当成功");
        return Integer.parseInt(id);
    }

    /** 统计与某笔订单相关的全部数据行数 */
    private int rowsOf(int orderId) {
        Integer n = jdbcTemplate.queryForObject(
                "SELECT (SELECT COUNT(*) FROM orders WHERE id = ?)"
                        + " + (SELECT COUNT(*) FROM order_items WHERE order_id = ?)"
                        + " + (SELECT COUNT(*) FROM order_messages WHERE order_id = ?)"
                        + " + (SELECT COUNT(*) FROM order_message_reads WHERE order_id = ?)", Integer.class,
                orderId, orderId, orderId, orderId);
        return n == null ? 0 : n;
    }

    @Test
    @DisplayName("⭐ 管理员删除已取消的订单 → 200，之后再查 → 404，明细与留言一并清除")
    void adminDeletesCancelledOrder() throws Exception {
        String customer = registerCustomer();
        String token = token(customer);
        int orderId = cancelledOrder(customer);

        // 在订单下留一条留言，验证删除时留言也会被清掉
        mockMvc.perform(withToken(post("/orders/" + orderId + "/messages"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"这单不要了\"}"))
                .andReturn();
        assertTrue(rowsOf(orderId) >= 3, "删除前应至少有订单、明细、留言三行数据");

        MvcResult del = mockMvc.perform(withToken(delete("/orders/" + orderId), token("admin"))).andReturn();
        assertEquals(200, del.getResponse().getStatus());
        assertTrue(json(del).get("success").asBoolean());

        // 删除后：再查这笔订单 → 404
        assertEquals(404, getJson("/orders/" + orderId, token("admin")).getResponse().getStatus());
        assertEquals(0, rowsOf(orderId), "订单及其明细、留言、已读记录应全部删除");
    }

    @Test
    @DisplayName("已完成、已驳回的订单同样可以删除")
    void finishedOrdersCanBeDeleted() throws Exception {
        String customer = registerCustomer();
        String token = token(customer);
        String admin = token("admin");

        // 已完成：商家接单 → 外卖员接单 → 确认送达
        String completedId = createOrder(token, anyOnSaleDishId(), 1);
        assertEquals(200, mockMvc.perform(withToken(post("/orders/" + completedId + "/accept"), token("merchant"))).andReturn().getResponse().getStatus());
        assertEquals(200, mockMvc.perform(withToken(post("/orders/" + completedId + "/grab"), token("rider"))).andReturn().getResponse().getStatus());
        assertEquals(200, mockMvc.perform(withToken(post("/orders/" + completedId + "/deliver"), token("rider"))).andReturn().getResponse().getStatus());

        // 已驳回：商家驳回
        String rejectedId = createOrder(token, anyOnSaleDishId(), 1);
        assertEquals(200, mockMvc.perform(withToken(post("/orders/" + rejectedId + "/reject"), token("merchant"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"菜品售罄\"}")).andReturn().getResponse().getStatus());

        assertEquals(200, mockMvc.perform(withToken(delete("/orders/" + completedId), admin)).andReturn().getResponse().getStatus());
        assertEquals(200, mockMvc.perform(withToken(delete("/orders/" + rejectedId), admin)).andReturn().getResponse().getStatus());
        assertEquals(0, rowsOf(Integer.parseInt(completedId)));
        assertEquals(0, rowsOf(Integer.parseInt(rejectedId)));
    }

    @Test
    @DisplayName("进行中的订单（待接单 / 备餐中）不能删除 → 409，订单仍然存在")
    void inProgressOrderCannotBeDeleted() throws Exception {
        String customer = registerCustomer();
        String token = token(customer);
        String admin = token("admin");

        // 待接单
        String pendingId = createOrder(token, anyOnSaleDishId(), 1);
        MvcResult r1 = mockMvc.perform(withToken(delete("/orders/" + pendingId), admin)).andReturn();
        assertEquals(409, r1.getResponse().getStatus());
        assertTrue(json(r1).get("message").asText().contains("进行中"));
        assertEquals(200, getJson("/orders/" + pendingId, admin).getResponse().getStatus(), "订单不应被删除");

        // 备餐中（已接单）
        assertEquals(200, mockMvc.perform(withToken(post("/orders/" + pendingId + "/accept"), token("merchant"))).andReturn().getResponse().getStatus());
        MvcResult r2 = mockMvc.perform(withToken(delete("/orders/" + pendingId), admin)).andReturn();
        assertEquals(409, r2.getResponse().getStatus());
        assertEquals(200, getJson("/orders/" + pendingId, admin).getResponse().getStatus(), "订单不应被删除");
    }

    @Test
    @DisplayName("商家、顾客没有删除权限 → 403，订单不受影响")
    void onlyAdminCanDelete() throws Exception {
        String customer = registerCustomer();
        int orderId = cancelledOrder(customer);

        for (String who : new String[]{"merchant", "customer", "rider"}) {
            MvcResult r = mockMvc.perform(withToken(delete("/orders/" + orderId), token(who))).andReturn();
            assertEquals(403, r.getResponse().getStatus(), who + " 不应能删除订单");
        }
        assertTrue(rowsOf(orderId) > 0, "订单不应被删除");
    }

    @Test
    @DisplayName("删除不存在的订单 → 404")
    void deleteMissingOrder() throws Exception {
        MvcResult r = mockMvc.perform(withToken(delete("/orders/99999999"), token("admin"))).andReturn();
        assertEquals(404, r.getResponse().getStatus());
        assertFalse(json(r).get("success").asBoolean());
    }

    @Test
    @DisplayName("权限表：order:delete 已登记且只授予管理员角色")
    void orderDeletePermissionGrantedToAdminOnly() {
        Integer granted = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_permissions rp JOIN permissions p ON p.id = rp.permission_id"
                        + " JOIN roles r ON r.id = rp.role_id WHERE p.code = 'order:delete'", Integer.class);
        assertEquals(1, granted == null ? 0 : granted, "order:delete 默认只能授予一个角色");
        Integer adminHas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role_permissions rp JOIN permissions p ON p.id = rp.permission_id"
                        + " JOIN roles r ON r.id = rp.role_id WHERE p.code = 'order:delete' AND r.code = 'ADMIN'", Integer.class);
        assertEquals(1, adminHas == null ? 0 : adminHas, "管理员应拥有 order:delete");
    }
}
