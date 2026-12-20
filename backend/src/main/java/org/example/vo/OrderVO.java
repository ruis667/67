package org.example.vo;

import org.example.domain.Order;

import java.math.BigDecimal;
import java.util.List;

/** 订单响应对象（列表、详情、状态流转接口共用） */
public record OrderVO(Integer id,
                      String orderNo,
                      Integer userId,
                      String userName,
                      String status,
                      BigDecimal totalAmount,
                      String remark,
                      String address,
                      String rejectReason,
                      Integer riderId,
                      String riderName,
                      String createdAt,
                      List<OrderItemVO> items) {

    public static OrderVO from(Order order) {
        List<OrderItemVO> items = order.getItems() == null ? null
                : order.getItems().stream().map(OrderItemVO::from).toList();
        return new OrderVO(order.getId(), order.getOrderNo(), order.getUserId(), order.getUserName(),
                order.getStatus(), order.getTotalAmount(), order.getRemark(), order.getAddress(),
                order.getRejectReason(), order.getRiderId(), order.getRiderName(), order.getCreatedAt(), items);
    }
}
