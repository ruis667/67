package org.example.dao;

import org.example.domain.Dish;
import org.example.dto.PageResult;

public interface DishDao {

    Dish findById(int id);

    long count(String keyword, String category, boolean onlyOnSale);

    PageResult<Dish> page(String keyword, String category, boolean onlyOnSale, int page, int size);

    int insert(Dish dish);

    int update(Dish dish);

    int delete(int id);

    /**
     * 下单扣库存：stock = stock - quantity，只有剩余库存足够时才扣成功。
     *
     * @return 受影响行数；0 表示库存不足（或菜品不存在）
     */
    int deductStock(int id, int quantity);

    /**
     * 取消 / 驳回时把库存加回去。不限量（stock = -1）的菜品不动。
     *
     * @return 受影响行数；0 表示不限量（或菜品不存在），属正常情况
     */
    int restoreStock(int id, int quantity);
}
