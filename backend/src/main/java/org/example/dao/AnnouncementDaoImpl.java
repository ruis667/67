package org.example.dao;

import org.example.domain.Announcement;
import org.example.dto.PageResult;
import org.springframework.beans.factory.annotation.Autowired;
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
public class AnnouncementDaoImpl implements AnnouncementDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final RowMapper<Announcement> ROW = (rs, rowNum) -> {
        Announcement a = new Announcement();
        a.setId(rs.getInt("id"));
        a.setTitle(rs.getString("title"));
        a.setContent(rs.getString("content"));
        a.setPublisherId(rs.getInt("publisher_id"));
        a.setPublisherName(rs.getString("publisher_name"));
        a.setStatus(rs.getString("status"));
        a.setCreatedAt(rs.getString("created_at_text"));
        return a;
    };

    private static final String SELECT = "SELECT a.*, u.username AS publisher_name, "
            + "DATE_FORMAT(a.created_at, '%Y-%m-%d %H:%i:%s') AS created_at_text "
            + "FROM announcements a JOIN users u ON u.id = a.publisher_id";

    @Override
    public Announcement findById(int id) {
        try {
            return jdbcTemplate.queryForObject(SELECT + " WHERE a.id = ?", ROW, id);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public PageResult<Announcement> page(String keyword, boolean onlyPublished, int page, int size) {
        List<Object> args = new ArrayList<>();
        StringBuilder w = new StringBuilder(" WHERE 1=1");
        if (keyword != null && !keyword.isBlank()) {
            w.append(" AND (a.title LIKE ? OR a.content LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
        }
        if (onlyPublished) {
            w.append(" AND a.status = 'PUBLISHED'");
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM announcements a" + w, Long.class, args.toArray());

        List<Object> params = new ArrayList<>(args);
        params.add(size);
        params.add((long) (page - 1) * size);
        List<Announcement> items = jdbcTemplate.query(
                SELECT + w + " ORDER BY a.id DESC LIMIT ? OFFSET ?", ROW, params.toArray());
        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }

    @Override
    public int insert(Announcement a) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int rows = jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO announcements (title, content, publisher_id, status) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, a.getTitle());
            ps.setString(2, a.getContent());
            ps.setInt(3, a.getPublisherId());
            ps.setString(4, a.getStatus());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            a.setId(key.intValue());
        }
        return rows;
    }

    @Override
    public int update(Announcement a) {
        return jdbcTemplate.update(
                "UPDATE announcements SET title = ?, content = ?, status = ? WHERE id = ?",
                a.getTitle(), a.getContent(), a.getStatus(), a.getId());
    }

    @Override
    public int delete(int id) {
        return jdbcTemplate.update("DELETE FROM announcements WHERE id = ?", id);
    }
}
