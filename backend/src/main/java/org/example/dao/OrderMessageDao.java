package org.example.dao;

import org.example.domain.OrderMessage;

import java.util.List;
import java.util.Map;

/**
 * 订单留言的数据访问：留言表 order_messages + 已读位置表 order_message_reads。
 */
public interface OrderMessageDao {

    /** 某个订单的全部留言，按时间正序 */
    List<OrderMessage> findByOrderId(int orderId);

    int insert(OrderMessage message);

    /** 记录「某人在某个订单里已经读到第几条」，重复调用只向后推进 */
    void markRead(int orderId, int userId, int lastReadId);

    /**
     * 当前用户所有可见订单的未读数（别人发的、且晚于我已读位置的消息）。
     * visibleSql 是调用方拼好的可见范围条件（如 "o.user_id = ?"），args 是其中 ? 对应的参数。
     */
    List<Map<String, Object>> countUnread(int userId, String visibleSql, List<Object> args);
}
