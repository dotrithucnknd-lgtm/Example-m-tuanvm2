package com.cereal_management.dto;

import java.time.LocalDateTime;

public class ExportDetailTimelineItem {

    private LocalDateTime timestamp;
    private String title;
    private String detail;

    public ExportDetailTimelineItem(LocalDateTime timestamp, String title, String detail) {
        this.timestamp = timestamp;
        this.title = title;
        this.detail = detail;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getTitle() {
        return title;
    }

    public String getDetail() {
        return detail;
    }
}

