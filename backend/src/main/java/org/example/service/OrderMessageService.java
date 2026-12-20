package org.example.service;

import org.example.dao.OrderDao;
import org.example.dao.OrderMessageDao;
import org.example.dao.RbacDao;
import org.example.dao.UserDao;
import org.example.domain.Order;
import org.example.domain.OrderMessage;
import org.example.domain.User;
import org.example.exception.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单留言（客服）：围绕一笔订单的三方沟通。
 *
 * 谁能看、谁能发：这笔订单的顾客本人、接了这单的外卖员，或者拥有 order:read:all 的商家/管理员；
 * 其他人一律 403（和订单详情的归属校验保持一致）。
 * 未读 = 别人发的、且晚于「我最后读到的位置」的留言；打开留言窗口即视为已读。
 */
@Service
public class OrderMessageService {

    public static final int MAX_CONTENT = 500;

    @Autowired
    private OrderDao orderDao;

    @Autowired
    private OrderMessageDao messageDao;

    @Autowired
    private UserDao userDao;

    @Autowired
    private RbacDao rbacDao;

    /** 某个订单的全部留言；打开即把我的已读位置推进到最后一条 */
    public List<OrderMessage> list(int orderId, int currentUserId, boolean staff) {
        checkAccess(orderId, currentUserId, staff);
        List<OrderMessage> list = messageDao.findByOrderId(orderId);
        for (OrderMessage m : list) {
            m.setMine(m.getSenderId() != null && m.getSenderId() == currentUserId);
        }
        if (!list.isEmpty()) {
            messageDao.markRead(orderId, currentUserId, list.get(list.size() - 1).getId());
        }
        return list;
    }

    /** 在某个订单下留言 */
    public OrderMessage send(int orderId, String content, int currentUserId, boolean staff) {
        checkAccess(orderId, currentUserId, staff);
        if (content == null || content.isBlank()) {
            throw ApiException.badRequest("留言内容不能为空");
        }
        String text = content.trim();
        if (text.length() > MAX_CONTENT) {
            throw ApiException.badRequest("留言不能超过 " + MAX_CONTENT + " 个字符");
        }
        User sender = userDao.findById(currentUserId);
        OrderMessage message = new OrderMessage();
        message.setOrderId(orderId);
        message.setSenderId(currentUserId);
        message.setSenderName(displayName(sender));
        message.setSenderRole(currentRole(currentUserId));
        message.setContent(text);
        messageDao.insert(message);
        // 发言不推进「已读位置」：否则会把对方更早发来、我还没看的消息一并标记成已读。
        // 自己发的消息本来就不计入自己的未读数（未读只统计别人发的）。
        return message;
    }

    private String displayName(User user) {
        if (user == null) {
            return "";
        }
        if (user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname().trim();
        }
        return user.getUsername();
    }

    /** 当前用户名下所有订单的未读留言数：key = 订单 id，value = 未读条数 */
    public Map<Integer, Integer> unreadCount(int currentUserId, boolean staff) {
        String visibleSql;
        List<Object> args = new ArrayList<>();
        if (staff) {
            visibleSql = "1 = 1";
        } else {
            // 我下的单，或我接的配送单
            visibleSql = "(o.user_id = ? OR o.rider_id = ?)";
            args.add(currentUserId);
            args.add(currentUserId);
        }
        Map<Integer, Integer> result = new LinkedHashMap<>();
        for (Map<String, Object> row : messageDao.countUnread(currentUserId, visibleSql, args)) {
            Number orderId = (Number) row.get("order_id");
            Number cnt = (Number) row.get("cnt");
            result.put(orderId.intValue(), cnt.intValue());
        }
        return result;
    }

    private void checkAccess(int orderId, int currentUserId, boolean staff) {
        Order order = orderDao.findById(orderId);
        if (order == null) {
            throw ApiException.notFound("订单不存在");
        }
        if (!staff && order.getUserId() != currentUserId
                && (order.getRiderId() == null || order.getRiderId() != currentUserId)) {
            throw ApiException.forbidden("无权查看别人的订单留言");
        }
    }

    /** 发消息时的角色：取用户的第一个角色码，没有角色记为 CUSTOMER */
    private String currentRole(int userId) {
        List<String> roles = rbacDao.findRoleCodesByUserId(userId);
        return roles == null || roles.isEmpty() ? "CUSTOMER" : roles.get(0);
    }
}
