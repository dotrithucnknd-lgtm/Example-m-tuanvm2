package com.cereal_management.controller;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/notifications")
    public String notifications(
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) NotificationType type,
            Model model
    ) {
        model.addAttribute(
                "notifications",
                notificationService.getNotifications(fromDate, toDate, type)
        );

        model.addAttribute("types", NotificationType.values());

        return "notifications";
    }

    /**
     * Endpoint test để tạo các notification mẫu GET /notifications/test-create
     */
    @GetMapping("/notifications/test-create")
    @ResponseBody
    public String createTestNotifications() {
        try {
            // Tạo notification hệ thống
            Notification noti1 = notificationService.createNotification(
                    "Thông báo hệ thống",
                    "Hệ thống đã được cập nhật thành công. Tất cả các tính năng đang hoạt động bình thường.",
                    NotificationType.SYSTEM
            );

            // Tạo notification quản lý
            Notification noti2 = notificationService.createNotification(
                    "Thông báo từ quản lý",
                    "Vui lòng kiểm tra lại tồn kho cuối tháng. Báo cáo cần được gửi trước ngày 30.",
                    NotificationType.MANAGEMENT
            );

            // Tạo notification cảnh báo khẩn
            Notification noti3 = notificationService.createNotification(
                    "Cảnh báo khẩn cấp",
                    "Phát hiện độ ẩm cao trong kho A. Vui lòng kiểm tra ngay lập tức để tránh hư hỏng hàng hóa.",
                    NotificationType.CRITICAL
            );

            // Tạo notification cảnh báo thời tiết (mô phỏng)
            Notification noti4 = notificationService.createWeatherAlert(
                    85.5,
                    "Mưa lớn"
            );

            // Tạo thêm một số notification khác
            Notification noti5 = notificationService.createNotification(
                    "Nhắc nhở bảo trì",
                    "Đã đến lúc bảo trì định kỳ hệ thống làm mát. Vui lòng liên hệ bộ phận kỹ thuật.",
                    NotificationType.SYSTEM
            );

            Notification noti6 = notificationService.createNotification(
                    "Cảnh báo độ ẩm",
                    "Độ ẩm hiện tại là 75% và có mưa nhẹ. Điều kiện này có thể ảnh hưởng đến chất lượng hàng hóa trong kho. Vui lòng kiểm tra và thực hiện các biện pháp bảo quản phù hợp.",
                    NotificationType.CRITICAL
            );

            return String.format(
                    "Đã tạo thành công %d notifications:\n"
                    + "1. %s (ID: %d)\n"
                    + "2. %s (ID: %d)\n"
                    + "3. %s (ID: %d)\n"
                    + "4. %s (ID: %d)\n"
                    + "5. %s (ID: %d)\n"
                    + "6. %s (ID: %d)\n\n"
                    + "Truy cập /notifications để xem danh sách.",
                    6,
                    noti1.getTitle(), noti1.getId(),
                    noti2.getTitle(), noti2.getId(),
                    noti3.getTitle(), noti3.getId(),
                    noti4.getTitle(), noti4.getId(),
                    noti5.getTitle(), noti5.getId(),
                    noti6.getTitle(), noti6.getId()
            );
        } catch (Exception e) {
            return "Lỗi khi tạo notifications: " + e.getMessage();
        }
    }
}
