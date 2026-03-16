package com.cereal_management.controller;

import java.time.LocalDate;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.service.NotificationService;

@Controller
public class NotificationController {

    private final NotificationService notificationService;
    public NotificationController(
            NotificationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    @GetMapping({"/notifications", "/notification"})
    public String notifications(
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) NotificationType type,
            @RequestParam(required = false) String keyword,
            Model model
    ) {
        model.addAttribute(
                "notifications",
                notificationService.getNotificationViews(
                        fromDate, toDate, type, keyword
                )
        );
        model.addAttribute("types", NotificationType.values());
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("type", type);
        model.addAttribute("keyword", keyword);

        return "notifications";
    }

    @GetMapping("/notifications/test-create")
    @ResponseBody
    public String createTestNotifications() {
        try {
            Notification n1 = notificationService.createNotification(
                    "Thông báo hệ thống",
                    "Hệ thống đã được cập nhật thành công.",
                    NotificationType.SYSTEM
            );
            Notification n2 = notificationService.createNotification(
                    "Thông báo quản lý",
                    "Vui lòng kiểm tra tồn kho cuối tháng.",
                    NotificationType.MANAGEMENT
            );
            Notification n3 = notificationService.createNotification(
                    "Cảnh báo khẩn cấp",
                    "Phát hiện độ ẩm cao trong kho A.",
                    NotificationType.CRITICAL
            );

            return String.format(
                    "Đã tạo 3 thông báo mẫu: %d, %d, %d",
                    n1.getId(),
                    n2.getId(),
                    n3.getId()
            );
        } catch (Exception e) {
            return "Lỗi khi tạo notifications: " + e.getMessage();
        }
    }
}
