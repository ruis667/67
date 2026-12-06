package org.example.dao;


import java.util.List;
import org.example.domain.Book;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class BookDaoImpl implements BookDao {
    @Autowired
    //使用配置类中的JDBC模板
    private JdbcTemplate jdbcTemplate;

    @Override
    public List<Book> getAll() {
        RowMapper<Book> rowMapper = new BeanPropertyRowMapper<Book>(Book.class);
        String queySql = "select * from books";
        List<Book> books = jdbcTemplate.query(queySql, rowMapper);
        if(books == null || books.size() == 0){
            System.out.println("Fail to find books");
            return null;
        }
        return books;
    }

    @Override
    public int save(Book book) {
        String insertSql = "insert into books values(?,?,?,?)";
        Object[] param = {book.getId(), book.getType(), book.getName(), book.getDescription()};
        return jdbcTemplate.update(insertSql, param);
    }

    @Override
    public int delete(Book book) {
        String deleteSql = "delete from books where id = ?";
        Object[] param = {book.getId()};
        return jdbcTemplate.update(deleteSql, param);
    }

    @Override
    public int update(Book book) {
        String updateSql = "UPDATE books SET name = ?, type = ?, description = ? WHERE id = ?";
        Object[] param = {book.getName(), book.getType(), book.getDescription(), book.getId()};
        return jdbcTemplate.update(updateSql, param);
    }

    @Override
    public List<Book> getByName(String name) {
        // 模糊搜索：使用 LIKE 和 % 通配符
        RowMapper<Book> rowMapper = new BeanPropertyRowMapper<Book>(Book.class);
        String querySql = "select * from books where name like ?";
        // 在关键词前后添加 % 实现模糊匹配
        String searchPattern = "%" + name + "%";
        List<Book> books = jdbcTemplate.query(querySql, rowMapper, searchPattern);
        if(books == null || books.size() == 0){
            System.out.println("Fail to find books by name: " + name);
            return null;
        }
        return books;
    }
}
