package com.cereal_management.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.repository.NotificationRepository;

@Service
public class NotificationService {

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

    /**
     * Tạo notification mới
     * @param title Tiêu đề
     * @param content Nội dung
     * @param type Loại notification
     * @return Notification đã tạo
     */
    @Transactional
    public Notification createNotification(String title, String content, NotificationType type) {
        Notification notification = new Notification(title, content, type);
        return notificationRepository.save(notification);
    }

    /**
     * Tạo notification cảnh báo thời tiết
     * @param humidity Độ ẩm
     * @param weatherCondition Điều kiện thời tiết
     * @return Notification đã tạo
     */
    @Transactional
    public Notification createWeatherAlert(double humidity, String weatherCondition) {
        String title = "Cảnh báo thời tiết";
        String content = String.format(
            "Cảnh báo: Độ ẩm hiện tại là %.1f%% và có %s. " +
            "Điều kiện này có thể ảnh hưởng đến chất lượng hàng hóa trong kho. " +
            "Vui lòng kiểm tra và thực hiện các biện pháp bảo quản phù hợp.",
            humidity, weatherCondition
        );
        return createNotification(title, content, NotificationType.CRITICAL);
    }
}
