package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.repository.NotificationRepository;

@Service
public class NotificationService {

    private static final String WEATHER_ALERT_TITLE = "Canh bao thoi tiet";

    private final NotificationRepository notificationRepository;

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

    @Transactional
    public Notification createNotification(String title, String content, NotificationType type) {
        Notification notification = new Notification(title, content, type);
        return notificationRepository.save(notification);
    }

    @Transactional
    public Notification createWeatherAlert(double humidity, String weatherCondition) {
        String content = String.format(
                "Canh bao: Do am hien tai la %.1f%% va co %s. "
                        + "Dieu kien nay co the anh huong den chat luong hang hoa trong kho. "
                        + "Vui long kiem tra va thuc hien cac bien phap bao quan phu hop.",
                humidity, weatherCondition
        );
        return createNotification(WEATHER_ALERT_TITLE, content, NotificationType.CRITICAL);
    }

    public boolean hasRecentWeatherAlert(LocalDateTime since) {
        return notificationRepository.existsByTypeAndTitleAndCreatedAtAfter(
                NotificationType.CRITICAL,
                WEATHER_ALERT_TITLE,
                since
        );
    }
}
