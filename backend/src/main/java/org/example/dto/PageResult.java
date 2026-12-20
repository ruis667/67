package org.example.dto;

import java.util.List;

/**
 * 统一分页返回结构：前端拿 items 渲染表格，拿 total / pages 渲染分页控件。
 */
public class PageResult<T> {

    private List<T> items;
    private long total;
    private int page;
    private int size;
    private int pages;

    public PageResult() {
    }

    public PageResult(List<T> items, long total, int page, int size) {
        this.items = items;
        this.total = total;
        this.page = page;
        this.size = size;
        this.pages = size <= 0 ? 0 : (int) Math.ceil((double) total / size);
    }

    /** 把每一行从实体转换成响应对象，分页信息（总数、页码）原样保留 */
    public <R> PageResult<R> map(java.util.function.Function<T, R> mapper) {
        List<R> mapped;
        if (items == null) {
            mapped = null;
        } else {
            mapped = items.stream().map(mapper).toList();
        }
        return new PageResult<>(mapped, total, page, size);
    }

    public List<T> getItems() {
        return items;
    }

    public void setItems(List<T> items) {
        this.items = items;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public int getPages() {
        return pages;
    }

    public void setPages(int pages) {
        this.pages = pages;
    }
}
