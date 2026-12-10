package org.example.dao;

import org.example.domain.User;
import org.example.dto.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class UserDaoImpl implements UserDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final RowMapper<User> ROW = new BeanPropertyRowMapper<>(User.class);

    @Override
    public int save(User user) {
        return jdbcTemplate.update(
                "INSERT INTO users (username, password, nickname, role) VALUES (?, ?, ?, ?)",
                user.getUsername(), user.getPassword(), user.getNickname(), user.getRole());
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
    public PageResult<User> page(String keyword, String role, int page, int size) {
        List<Object> args = new ArrayList<>();
        StringBuilder w = new StringBuilder(" WHERE 1=1");
        if (keyword != null && !keyword.isBlank()) {
            w.append(" AND (username LIKE ? OR nickname LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (role != null && !role.isBlank()) {
            w.append(" AND role = ?");
            args.add(role.trim());
        }

        Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users" + w, Long.class, args.toArray());

        List<Object> params = new ArrayList<>(args);
        params.add(size);
        params.add((long) (page - 1) * size);
        List<User> items = jdbcTemplate.query(
                "SELECT * FROM users" + w + " ORDER BY id LIMIT ? OFFSET ?", ROW, params.toArray());
        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }

    @Override
    public int updateRole(int id, String role) {
        return jdbcTemplate.update("UPDATE users SET role = ? WHERE id = ?", role, id);
    }
}
