package com.cereal_management.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    // constructor thường – KHÔNG Lombok
    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public List<Notification> getNotifications(
            LocalDate fromDate,
            LocalDate toDate,
            NotificationType type
    ) {
        return notificationRepository.filter(fromDate, toDate, type);
    }
}
