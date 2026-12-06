package org.example.service;

import org.example.dao.BookDao;
import org.example.domain.Book;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BookServiceImpl implements BookService {
    @Autowired
    private BookDao bookDao;

    @Override
    public boolean save(Book book) {
        int rowsAffected = bookDao.save(book);
        if (rowsAffected > 0) {
            return true;
        } else {
            System.err.println("WARN: BookDao save returned 0 rows affected. Book: " + book);
            return false;
        }
    }

    @Override
    public boolean update(Book book) {
        int rowsAffected = bookDao.update(book);
        if (rowsAffected > 0) {
            return true;
        } else {
            System.err.println("WARN: BookDao update returned 0 rows affected. Book: " + book);
            return false;
        }
    }

    @Override
    public List<Book> getAll() {
        return bookDao.getAll();
    }

    @Override
    public boolean delete(Book book) {
        int rowsAffected = bookDao.delete(book);
        if (rowsAffected > 0) {
            return true;
        } else {
            System.err.println("WARN: BookDao delete returned 0 rows affected. Book: " + book);
            return false;
        }
    }

    @Override
    public List<Book> getByName(String name){
        return bookDao.getByName(name);
    }
}
