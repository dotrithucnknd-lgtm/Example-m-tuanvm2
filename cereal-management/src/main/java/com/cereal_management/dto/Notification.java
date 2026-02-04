package com.cereal_management.dto;

import java.time.LocalDateTime;

import com.cereal_management.model.NotificationType;

public class Notification {

    private String title;
    private String message;
    private NotificationType type;
    private LocalDateTime createdAt;

    public Notification(String title, String message, NotificationType type, LocalDateTime createdAt) {
        this.title = title;
        this.message = message;
        this.type = type;
        this.createdAt = createdAt;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public NotificationType getType() {
        return type;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
