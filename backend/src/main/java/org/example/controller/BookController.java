package org.example.controller;

import org.example.domain.Book;
import org.example.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/books")
//@CrossOrigin(origins = "${bms.cors.allowedOrigins}")
public class BookController{

    @Autowired
    private BookService bookService;

    @PostMapping
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String save(@RequestBody Book book){
        boolean result = bookService.save(book);
        if(result) {
            System.out.println("book saved ==> "+ book);
            return "{'module':'book save success'}";
        }
        else {
            System.out.println("Fail to save book ==> "+ book);
            return "{'module':'book save failed'}";
        }
    }

    @GetMapping
    public List<Book> getAll(){
        System.out.println("book getAll is running ...");
        return bookService.getAll();
    }

    @GetMapping("/name")
    public List<Book> getByName(@RequestParam String name){
        System.out.println("book getByName is running ... name: " + name);
        return bookService.getByName(name);
    }

    @PutMapping("/{id}")
    public String update(@PathVariable int id, @RequestBody Book book) {
        book.setId(id);
        boolean result = bookService.update(book);
        if (result) {
            System.out.println("book updated ==> " + book);
            return "{'module':'book update success'}";
        } else {
            System.out.println("Fail to update book ==> " + book);
            return "{'module':'book update failed'}";
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('book:delete')")
    public String delete(@PathVariable int id){
        Book book = new Book();
        book.setId(id);
        boolean result = bookService.delete(book);
        if(result) {
            System.out.println("book deleted ==> "+ book);
            return "{'module':'book delete success'}";
        }
        else {
            System.out.println("Fail to delete book ==> "+ book);
            return "{'module':'book delete failed'}";
        }
    }
}














