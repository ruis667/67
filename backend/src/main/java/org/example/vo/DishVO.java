package org.example.vo;

import org.example.domain.Dish;

import java.math.BigDecimal;

/**
 * 菜品响应对象。unlimitedStock / soldOut / onSale 是给前端直接使用的派生属性，
 * 由实体的判断方法计算得到，和原来的接口返回字段一致。
 */
public record DishVO(Integer id,
                      String name,
                      String category,
                      BigDecimal price,
                      String description,
                      String status,
                      Integer stock,
                      boolean unlimitedStock,
                      boolean soldOut,
                      boolean onSale) {

    public static DishVO from(Dish dish) {
        return new DishVO(dish.getId(), dish.getName(), dish.getCategory(), dish.getPrice(),
                dish.getDescription(), dish.getStatus(), dish.getStock(),
                dish.isUnlimitedStock(), dish.isSoldOut(), dish.isOnSale());
    }
}
