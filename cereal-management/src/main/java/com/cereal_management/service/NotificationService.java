package com.cereal_management.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;

@Service
public class NotificationService {

    public List<Notification> getDefaultNotifications() {
        List<Notification> notifications = new ArrayList<>();

        //System message
        notifications.add(
                new Notification(
                        "System Update",
                        "The system will be maintained at 23:00 tonight.",
                        NotificationType.SYSTEM
                )
        );

        //Management message
        notifications.add(
                new Notification(
                        "Inventory Check Required",
                        "Please complete warehouse B inventory check before 5 PM.",
                        NotificationType.MANAGEMENT
                )
        );

        //Critical alert
        notifications.add(
                new Notification(
                        "High Temperature Alert",
                        "Warehouse C temperature exceeded 35°C. Immediate action required.",
                        NotificationType.CRITICAL
                )
        );

        return notifications;
    }
}
