package com.cereal_management.dto;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationAssignment;

public class NotificationView {
    private final Notification notification;
    private final NotificationAssignment assignment;
    private final String senderName;
    private final String receiverName;

    public NotificationView(
            Notification notification,
            NotificationAssignment assignment,
            String senderName,
            String receiverName
    ) {
        this.notification = notification;
        this.assignment = assignment;
        this.senderName = senderName;
        this.receiverName = receiverName;
    }

    public Notification getNotification() {
        return notification;
    }

    public NotificationAssignment getAssignment() {
        return assignment;
    }

    public String getSenderName() {
        return senderName;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public boolean isAssignment() {
        return assignment != null;
    }
}
