package org.example.dao;

import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.dto.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class OrderDaoImpl implements OrderDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final RowMapper<Order> ROW = new BeanPropertyRowMapper<>(Order.class);
    private static final RowMapper<OrderItem> ITEM_ROW = new BeanPropertyRowMapper<>(OrderItem.class);

    @Override
    public int insert(Order order) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int rows = jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO orders (order_no, user_id, status, total_amount, remark, address) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, order.getOrderNo());
            ps.setInt(2, order.getUserId());
            ps.setString(3, order.getStatus());
            ps.setBigDecimal(4, order.getTotalAmount());
            ps.setString(5, order.getRemark());
            ps.setString(6, order.getAddress());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            order.setId(key.intValue());
        }
        return rows;
    }

    @Override
    public void insertItems(List<OrderItem> items) {
        List<Object[]> batch = new ArrayList<>();
        for (OrderItem it : items) {
            batch.add(new Object[]{it.getOrderId(), it.getDishId(), it.getDishName(), it.getPrice(), it.getQuantity()});
        }
        jdbcTemplate.batchUpdate(
                "INSERT INTO order_items (order_id, dish_id, dish_name, price, quantity) VALUES (?, ?, ?, ?, ?)",
                batch);
    }

    @Override
    public Order findById(int id) {
        try {
            Order order = jdbcTemplate.queryForObject(
                    "SELECT o.*, u.username AS user_name, COALESCE(r.nickname, r.username) AS rider_name, "
                            + "DATE_FORMAT(o.created_at, '%Y-%m-%d %H:%i:%s') AS created_at_text "
                            + "FROM orders o JOIN users u ON u.id = o.user_id "
                            + "LEFT JOIN users r ON r.id = o.rider_id WHERE o.id = ?",
                    ROW_MAPPER, id);
            order.setItems(findItems(id));
            return order;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public List<OrderItem> findItems(int orderId) {
        return jdbcTemplate.query("SELECT * FROM order_items WHERE order_id = ? ORDER BY id", ITEM_ROW, orderId);
    }

    @Override
    public PageResult<Order> page(Integer userId, String status, String keyword, int page, int size) {
        List<Object> args = new ArrayList<>();
        StringBuilder w = new StringBuilder(" WHERE 1=1");
        if (userId != null) {
            w.append(" AND o.user_id = ?");
            args.add(userId);
        }
        if (status != null && !status.isBlank()) {
            w.append(" AND o.status = ?");
            args.add(status.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            w.append(" AND (o.order_no LIKE ? OR o.remark LIKE ? OR o.address LIKE ? OR u.username LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders o JOIN users u ON u.id = o.user_id" + w, Long.class, args.toArray());

        List<Object> params = new ArrayList<>(args);
        params.add(size);
        params.add((long) (page - 1) * size);
        List<Order> items = jdbcTemplate.query(
                "SELECT o.*, u.username AS user_name, COALESCE(r.nickname, r.username) AS rider_name, "
                        + "DATE_FORMAT(o.created_at, '%Y-%m-%d %H:%i:%s') AS created_at_text "
                        + "FROM orders o JOIN users u ON u.id = o.user_id "
                        + "LEFT JOIN users r ON r.id = o.rider_id" + w
                        + " ORDER BY o.id DESC LIMIT ? OFFSET ?",
                ROW_MAPPER, params.toArray());

        // 列表里带上明细，前端可以直接展开看点了什么
        for (Order o : items) {
            o.setItems(findItems(o.getId()));
        }
        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }

    @Override
    public int updateStatus(int id, String fromStatus, String toStatus, String rejectReason) {
        return jdbcTemplate.update(
                "UPDATE orders SET status = ?, reject_reason = ? WHERE id = ? AND status = ?",
                toStatus, rejectReason, id, fromStatus);
    }

    @Override
    public List<Order> findAccepted() {
        List<Order> items = jdbcTemplate.query(
                "SELECT o.*, u.username AS user_name, COALESCE(r.nickname, r.username) AS rider_name, "
                        + "DATE_FORMAT(o.created_at, '%Y-%m-%d %H:%i:%s') AS created_at_text "
                        + "FROM orders o LEFT JOIN users r ON r.id = o.rider_id "
                        + "JOIN users u ON u.id = o.user_id "
                        + "WHERE o.status = 'ACCEPTED' ORDER BY o.id ASC",
                ROW_MAPPER);
        for (Order o : items) {
            o.setItems(findItems(o.getId()));
        }
        return items;
    }

    @Override
    public int assignRider(int id, int riderId) {
        return jdbcTemplate.update(
                "UPDATE orders SET rider_id = ? WHERE id = ? AND status = 'ACCEPTED' AND rider_id IS NULL",
                riderId, id);
    }

    @Override
    public int deliverByRider(int id, int riderId) {
        return jdbcTemplate.update(
                "UPDATE orders SET status = 'COMPLETED' WHERE id = ? AND rider_id = ? AND status = 'ACCEPTED'",
                id, riderId);
    }

    @Override
    public int delete(int id) {
        // order_items / order_messages / order_message_reads 都声明了 ON DELETE CASCADE，数据库会一并删除
        return jdbcTemplate.update("DELETE FROM orders WHERE id = ?", id);
    }

    /** 订单列表 / 详情共用的行映射：带下单人、外卖员、明细 */
    private static final RowMapper<Order> ROW_MAPPER = (rs, rowNum) -> {
        Order o = new Order();
        o.setId(rs.getInt("id"));
        o.setOrderNo(rs.getString("order_no"));
        o.setUserId(rs.getInt("user_id"));
        o.setUserName(rs.getString("user_name"));
        o.setStatus(rs.getString("status"));
        o.setTotalAmount(rs.getBigDecimal("total_amount"));
        o.setRemark(rs.getString("remark"));
        o.setAddress(rs.getString("address"));
        o.setRejectReason(rs.getString("reject_reason"));
        int riderId = rs.getInt("rider_id");
        o.setRiderId(rs.wasNull() ? null : riderId);
        o.setRiderName(rs.getString("rider_name"));
        o.setCreatedAt(rs.getString("created_at_text"));
        return o;
    };
}
