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

        notifications.add(
                new Notification(
                        "Low Stock Alert",
                        "Product 'Rice A' is running low in stock.",
                        NotificationType.WARNING
                )
        );

        notifications.add(
                new Notification(
                        "New Import Order",
                        "A new import order has been successfully created.",
                        NotificationType.SUCCESS
                )
        );

        return notifications;
    }
}
