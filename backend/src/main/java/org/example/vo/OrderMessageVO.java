package org.example.vo;

import org.example.domain.OrderMessage;

/** 订单留言响应对象；mine 表示这条留言是不是当前用户发的 */
public record OrderMessageVO(Integer id,
                             Integer orderId,
                             Integer senderId,
                             String senderName,
                             String senderRole,
                             String content,
                             String createdAt,
                             boolean mine) {

    public static OrderMessageVO from(OrderMessage m) {
        return new OrderMessageVO(m.getId(), m.getOrderId(), m.getSenderId(), m.getSenderName(),
                m.getSenderRole(), m.getContent(), m.getCreatedAt(), m.isMine());
    }
}
