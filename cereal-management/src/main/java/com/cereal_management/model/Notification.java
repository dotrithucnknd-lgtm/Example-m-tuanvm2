package com.cereal_management.model;

import java.time.LocalDateTime;

public class Notification {

    private String title;
    private String message;
    private NotificationType type;
    private LocalDateTime createdAt;

    public Notification(String title, String message, NotificationType type) {
        this.title = title;
        this.message = message;
        this.type = type;
        this.createdAt = LocalDateTime.now();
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
