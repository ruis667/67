package org.example.dao;

import org.example.domain.Book;

import java.util.List;

public interface BookDao {
    public List<Book> getAll();
    public int save(Book book);
    public int update(Book book);
    public int delete(Book book);
    public List<Book> getByName(String name);
}
