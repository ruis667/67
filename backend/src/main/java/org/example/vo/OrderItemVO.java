package org.example.vo;

import org.example.domain.OrderItem;

import java.math.BigDecimal;

/** 订单明细响应对象；subtotal（小计 = 单价 × 数量）与原实体一致 */
public record OrderItemVO(Integer id,
                          Integer orderId,
                          Integer dishId,
                          String dishName,
                          BigDecimal price,
                          int quantity,
                          BigDecimal subtotal) {

    public static OrderItemVO from(OrderItem item) {
        return new OrderItemVO(item.getId(), item.getOrderId(), item.getDishId(), item.getDishName(),
                item.getPrice(), item.getQuantity(), item.getSubtotal());
    }
}
