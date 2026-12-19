package org.example.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 下单请求：{ "items": [{"dishId": 1, "quantity": 2}], "address": "3 号楼 502", "remark": "少放辣" }
 * 这里的注解由 @Valid 触发，Controller 不需要手写一堆 if。
 */
public class OrderCreateRequest {

    @NotEmpty(message = "请至少选择一道菜")
    @Size(max = 20, message = "一单最多 20 种菜品")
    @Valid
    private List<Item> items;

    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;

    @NotBlank(message = "请填写配送地址")
    @Size(max = 200, message = "配送地址不能超过 200 个字符")
    private String address;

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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public static class Item {

        @NotNull(message = "菜品 ID 不能为空")
        private Integer dishId;

        @Min(value = 1, message = "菜品数量至少 1 份")
        @Max(value = 99, message = "单个菜品最多 99 份")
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
