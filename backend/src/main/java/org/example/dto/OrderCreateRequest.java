package org.example.dto;

import java.util.List;

/**
 * 下单请求：{ "items": [{"dishId": 1, "quantity": 2}], "remark": "少放辣" }
 */
public class OrderCreateRequest {

    private List<Item> items;
    private String remark;

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public static class Item {
        private Integer dishId;
        private int quantity;

        public Integer getDishId() {
            return dishId;
        }

        public void setDishId(Integer dishId) {
            this.dishId = dishId;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }
    }
}
