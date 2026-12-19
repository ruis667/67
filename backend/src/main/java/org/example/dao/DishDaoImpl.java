package org.example.dao;

import org.example.domain.Dish;
import org.example.dto.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Repository
public class DishDaoImpl implements DishDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final RowMapper<Dish> ROW = new BeanPropertyRowMapper<>(Dish.class);

    /** 分页 + 关键字 + 类别 + 是否只在售 —— 条件用参数拼，杜绝 SQL 注入 */
    private String where(String keyword, String category, boolean onlyOnSale, List<Object> args) {
        StringBuilder w = new StringBuilder(" WHERE 1=1");
        if (keyword != null && !keyword.isBlank()) {
            w.append(" AND (name LIKE ? OR description LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (category != null && !category.isBlank()) {
            w.append(" AND category = ?");
            args.add(category.trim());
        }
        if (onlyOnSale) {
            w.append(" AND status = 'ON_SALE' AND stock <> 0");
        }
        return w.toString();
    }

    @Override
    public long count(String keyword, String category, boolean onlyOnSale) {
        List<Object> args = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM dishes" + where(keyword, category, onlyOnSale, args);
        Long n = jdbcTemplate.queryForObject(sql, Long.class, args.toArray());
        return n == null ? 0 : n;
    }

    @Override
    public PageResult<Dish> page(String keyword, String category, boolean onlyOnSale, int page, int size) {
        List<Object> args = new ArrayList<>();
        String w = where(keyword, category, onlyOnSale, args);
        long total = count(keyword, category, onlyOnSale);
        String sql = "SELECT * FROM dishes" + w + " ORDER BY id DESC LIMIT ? OFFSET ?";
        List<Object> params = new ArrayList<>(args);
        params.add(size);
        params.add((long) (page - 1) * size);
        List<Dish> items = jdbcTemplate.query(sql, ROW, params.toArray());
        return new PageResult<>(items, total, page, size);
    }

    @Override
    public Dish findById(int id) {
        try {
            return jdbcTemplate.queryForObject("SELECT * FROM dishes WHERE id = ?", ROW, id);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public int insert(Dish dish) {
        return jdbcTemplate.update(
                "INSERT INTO dishes (name, category, price, description, status, stock) VALUES (?, ?, ?, ?, ?, ?)",
                dish.getName(), dish.getCategory(), dish.getPrice(), dish.getDescription(),
                dish.getStatus() == null ? "ON_SALE" : dish.getStatus(), stockOf(dish));
    }

    @Override
    public int update(Dish dish) {
        return jdbcTemplate.update(
                "UPDATE dishes SET name = ?, category = ?, price = ?, description = ?, status = ?, stock = ? WHERE id = ?",
                dish.getName(), dish.getCategory(), dish.getPrice(), dish.getDescription(),
                dish.getStatus(), stockOf(dish), dish.getId());
    }

    @Override
    public int delete(int id) {
        return jdbcTemplate.update("DELETE FROM dishes WHERE id = ?", id);
    }

    @Override
    public int deductStock(int id, int quantity) {
        return jdbcTemplate.update(
                "UPDATE dishes SET stock = stock - ? WHERE id = ? AND stock >= ?",
                quantity, id, quantity);
    }

    @Override
    public int restoreStock(int id, int quantity) {
        return jdbcTemplate.update(
                "UPDATE dishes SET stock = stock + ? WHERE id = ? AND stock >= 0",
                quantity, id);
    }

    /** 没传 stock 时按不限量处理 */
    private int stockOf(Dish dish) {
        return dish.getStock() == null ? Dish.UNLIMITED_STOCK : dish.getStock();
    }

    /** 供单元测试 / 演示脚本用：直接数一下在售菜品 */
    public BigDecimal maxPrice() {
        return jdbcTemplate.queryForObject("SELECT COALESCE(MAX(price),0) FROM dishes", BigDecimal.class);
    }
}
