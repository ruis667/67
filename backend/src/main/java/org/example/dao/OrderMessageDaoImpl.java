package org.example.dao;

import org.example.domain.OrderMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class OrderMessageDaoImpl implements OrderMessageDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String SELECT = "SELECT m.id, m.order_id, m.sender_id, m.sender_name, m.sender_role, m.content, "
            + "DATE_FORMAT(m.created_at, '%Y-%m-%d %H:%i:%s') AS created_at "
            + "FROM order_messages m WHERE m.order_id = ? ORDER BY m.id";

    @Override
    public List<OrderMessage> findByOrderId(int orderId) {
        return jdbcTemplate.query(SELECT, (rs, rowNum) -> {
            OrderMessage m = new OrderMessage();
            m.setId(rs.getInt("id"));
            m.setOrderId(rs.getInt("order_id"));
            m.setSenderId(rs.getInt("sender_id"));
            m.setSenderName(rs.getString("sender_name"));
            m.setSenderRole(rs.getString("sender_role"));
            m.setContent(rs.getString("content"));
            m.setCreatedAt(rs.getString("created_at"));
            return m;
        }, orderId);
    }

    @Override
    public int insert(OrderMessage m) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int rows = jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO order_messages (order_id, sender_id, sender_name, sender_role, content) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, m.getOrderId());
            ps.setInt(2, m.getSenderId());
            ps.setString(3, m.getSenderName());
            ps.setString(4, m.getSenderRole());
            ps.setString(5, m.getContent());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            m.setId(key.intValue());
        }
        return rows;
    }

    @Override
    public void markRead(int orderId, int userId, int lastReadId) {
        // 已有记录就只往后推，不能把已读位置往回退。
        // 写法要保持 MySQL 5.7 兼容：不能用 8.0.19 才支持的行别名（VALUES (...) AS 别名），
        // 这里把新位置作为参数再传一次，5.7 / 8.0 都能执行。
        jdbcTemplate.update(
                "INSERT INTO order_message_reads (order_id, user_id, last_read_id) VALUES (?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE last_read_id = GREATEST(last_read_id, ?)",
                orderId, userId, lastReadId, lastReadId);
    }

    @Override
    public List<Map<String, Object>> countUnread(int userId, String visibleSql, List<Object> args) {
        List<Object> params = new ArrayList<>();
        params.add(userId);     // 别人发的消息才算未读
        params.add(userId);     // 我在这个订单里的已读位置
        params.addAll(args);
        String sql = "SELECT o.id AS order_id, COUNT(m.id) AS cnt "
                + "FROM orders o "
                + "JOIN order_messages m ON m.order_id = o.id AND m.sender_id <> ? "
                + "LEFT JOIN order_message_reads r ON r.order_id = o.id AND r.user_id = ? "
                + "WHERE " + visibleSql + " AND (r.last_read_id IS NULL OR m.id > r.last_read_id) "
                + "GROUP BY o.id";
        return jdbcTemplate.queryForList(sql, params.toArray());
    }
}
