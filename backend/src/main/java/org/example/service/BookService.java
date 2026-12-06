package org.example.service;

import org.example.domain.Book;

import java.util.List;

public interface BookService {
    public boolean save(Book book);
    public List<Book> getAll();
    public boolean update(Book book);
    public boolean delete(Book book);
    public List<Book> getByName(String name);
}
