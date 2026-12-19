package org.example.service;

import org.example.dao.DishDao;
import org.example.domain.Dish;
import org.example.dto.PageResult;
import org.example.exception.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;

@Service
public class DishService {

    @Autowired
    private DishDao dishDao;

    private static final Set<String> STATUS = Set.of("ON_SALE", "OFF_SALE");

    public PageResult<Dish> page(String keyword, String category, boolean onlyOnSale, int page, int size) {
        page = Math.max(1, page);
        size = Math.min(Math.max(1, size), 50);
        return dishDao.page(keyword, category, onlyOnSale, page, size);
    }

    public Dish get(int id) {
        Dish dish = dishDao.findById(id);
        if (dish == null) {
            throw ApiException.notFound("菜品不存在");
        }
        return dish;
    }

    public Dish create(Dish dish) {
        validate(dish);
        if (dish.getStatus() == null || dish.getStatus().isBlank()) {
            dish.setStatus("ON_SALE");
        }
        if (dish.getStock() == null) {
            dish.setStock(Dish.UNLIMITED_STOCK);      // 新增菜品默认不限量
        }
        dishDao.insert(dish);
        return dish;
    }

    public Dish update(int id, Dish dish) {
        Dish existing = get(id);       // 不存在先 404
        dish.setId(id);
        validate(dish);
        if (dish.getStatus() == null || dish.getStatus().isBlank()) {
            dish.setStatus("ON_SALE");
        }
        if (dish.getStock() == null) {
            dish.setStock(existing.getStock());       // 没传库存就保持原值，避免被误改成不限量
        }
        dishDao.update(dish);
        return dish;
    }

    public void delete(int id) {
        get(id);
        dishDao.delete(id);
    }

    /** 后端兜底校验：前端校验只管体验，真正说了算的是这里 */
    private void validate(Dish dish) {
        if (dish == null) {
            throw ApiException.badRequest("菜品信息不能为空");
        }
        if (dish.getName() == null || dish.getName().isBlank()) {
            throw ApiException.badRequest("菜品名称不能为空");
        }
        if (dish.getName().length() > 100) {
            throw ApiException.badRequest("菜品名称不能超过 100 个字符");
        }
        if (dish.getCategory() == null || dish.getCategory().isBlank()) {
            throw ApiException.badRequest("菜品类别不能为空");
        }
        if (dish.getPrice() == null || dish.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("价格必须大于 0");
        }
        if (dish.getPrice().compareTo(new BigDecimal("9999")) > 0) {
            throw ApiException.badRequest("价格不合理（上限 9999）");
        }
        if (dish.getStatus() != null && !dish.getStatus().isBlank() && !STATUS.contains(dish.getStatus())) {
            throw ApiException.badRequest("菜品状态只能是 ON_SALE 或 OFF_SALE");
        }
    }
}
