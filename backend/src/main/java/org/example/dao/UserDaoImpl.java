package org.example.dao;

import org.example.domain.User;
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
public class UserDaoImpl implements UserDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final RowMapper<User> ROW = new BeanPropertyRowMapper<>(User.class);

    @Override
    public int save(User user) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int rows = jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO users (username, password, nickname, enabled) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getNickname());
            ps.setBoolean(4, user.isEnabled());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            user.setId(key.intValue());
        }
        return rows;
    }

    @Override
    public int update(User user) {
        return jdbcTemplate.update(
                "UPDATE users SET nickname = ?, enabled = ? WHERE id = ?",
                user.getNickname(), user.isEnabled(), user.getId());
    }

    @Override
    public int deleteById(int id) {
        return jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
    }

    @Override
    public int setEnabled(int id, boolean enabled) {
        return jdbcTemplate.update("UPDATE users SET enabled = ? WHERE id = ?", enabled, id);
    }

    @Override
    public User findByUsername(String username) {
        try {
            return jdbcTemplate.queryForObject("SELECT * FROM users WHERE username = ?", ROW, username);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public User findById(int id) {
        try {
            return jdbcTemplate.queryForObject("SELECT * FROM users WHERE id = ?", ROW, id);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public PageResult<User> page(String keyword, String roleCode, Boolean enabled, int page, int size) {
        List<Object> args = new ArrayList<>();
        StringBuilder w = new StringBuilder(" WHERE 1=1");
        if (keyword != null && !keyword.isBlank()) {
            w.append(" AND (u.username LIKE ? OR u.nickname LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (roleCode != null && !roleCode.isBlank()) {
            w.append(" AND EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id "
                    + "WHERE ur.user_id = u.id AND r.code = ?)");
            args.add(roleCode.trim());
        }
        if (enabled != null) {
            w.append(" AND u.enabled = ?");
            args.add(enabled);
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users u" + w, Long.class, args.toArray());

        List<Object> params = new ArrayList<>(args);
        params.add(size);
        params.add((long) (page - 1) * size);
        List<User> items = jdbcTemplate.query(
                "SELECT u.* FROM users u" + w + " ORDER BY u.id LIMIT ? OFFSET ?", ROW, params.toArray());
        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }
}
