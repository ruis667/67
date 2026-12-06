package org.example.dao;

import org.example.domain.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class UserDaoImpl implements UserDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public int save(User user) {
        String insertSql = "insert into users (username, password, email) values(?,?,?)";
        Object[] param = {user.getUsername(), user.getPassword(), user.getEmail()};
        return jdbcTemplate.update(insertSql, param);
    }

    @Override
    public User findByUsername(String username) {
        RowMapper<User> rowMapper = new BeanPropertyRowMapper<User>(User.class);
        String querySql = "select * from users where username = ?";
        try {
            User user = jdbcTemplate.queryForObject(querySql, rowMapper, username);
            return user;
        } catch (Exception e) {
            return null;
        }
    }
}

