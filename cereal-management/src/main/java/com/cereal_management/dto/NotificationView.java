package com.cereal_management.dto;

import com.cereal_management.model.Notification;

public class NotificationView {
    private final Notification notification;

    public NotificationView(Notification notification) {
        this.notification = notification;
    }

    public Notification getNotification() {
        return notification;
    }
}
