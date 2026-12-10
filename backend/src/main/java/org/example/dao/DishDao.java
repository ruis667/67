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
}
