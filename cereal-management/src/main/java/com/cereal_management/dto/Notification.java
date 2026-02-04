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

    // getters
}
