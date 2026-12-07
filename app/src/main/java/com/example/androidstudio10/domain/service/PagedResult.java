package com.example.androidstudio10.domain.service;

import java.util.List;

/**
 * Kết quả phân trang cho danh sách sách (FR-02.1: tối đa 20 đầu sách mỗi trang).
 */
public class PagedResult<T> {
    private final List<T> items;
    private final int page;
    private final int totalPages;
    private final int totalItems;

    public PagedResult(List<T> items, int page, int totalPages, int totalItems) {
        this.items = items;
        this.page = page;
        this.totalPages = totalPages;
        this.totalItems = totalItems;
    }

    public List<T> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public int getTotalItems() {
        return totalItems;
    }
}
