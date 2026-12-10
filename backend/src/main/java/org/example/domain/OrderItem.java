package org.example.domain;

import java.math.BigDecimal;

/**
 * 订单明细：下单时把菜名和单价「快照」下来，
 * 这样管理员事后改菜品价格，也不会影响已经下过的历史订单。
 */
public class OrderItem {

    private Integer id;
    private Integer orderId;
    private Integer dishId;
    private String dishName;
    private BigDecimal price;
    private int quantity;

    public OrderItem() {
    }

    public OrderItem(Integer dishId, String dishName, BigDecimal price, int quantity) {
        this.dishId = dishId;
        this.dishName = dishName;
        this.price = price;
        this.quantity = quantity;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getDishId() {
        return dishId;
    }

    public void setDishId(Integer dishId) {
        this.dishId = dishId;
    }

    public String getDishName() {
        return dishName;
    }

    public void setDishName(String dishName) {
        this.dishName = dishName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /** 小计 = 单价 × 数量（给前端展示用） */
    public BigDecimal getSubtotal() {
        return price == null ? BigDecimal.ZERO : price.multiply(BigDecimal.valueOf(quantity));
    }
}
