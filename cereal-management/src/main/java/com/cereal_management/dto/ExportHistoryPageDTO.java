package com.cereal_management.dto;

import java.util.List;

public class ExportHistoryPageDTO {

    private List<ExportHistoryItemDTO> items;
    private int page;
    private int size;
    private int totalPages;
    private long totalItems;

    public List<ExportHistoryItemDTO> getItems() {
        return items;
    }

    public void setItems(List<ExportHistoryItemDTO> items) {
        this.items = items;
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

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = totalItems;
    }
}
