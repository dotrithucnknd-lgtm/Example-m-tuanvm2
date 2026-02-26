package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationAssignment;
import com.cereal_management.model.NotificationType;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.NotificationService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class NotificationController {

    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public NotificationController(
            NotificationService notificationService,
            AuditLogService auditLogService
    ) {
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @GetMapping({"/notifications", "/notification"})
    public String notifications(
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) NotificationType type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean onlyAssignments,
            Model model
    ) {
        Long currentUserId = notificationService.getCurrentUserId().orElse(null);

        model.addAttribute(
                "notifications",
                notificationService.getNotificationViews(
                        fromDate, toDate, type, keyword, onlyAssignments, currentUserId
                )
        );
        model.addAttribute("types", NotificationType.values());
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("type", type);
        model.addAttribute("keyword", keyword);
        model.addAttribute("onlyAssignments", onlyAssignments);
        model.addAttribute("canAssign", notificationService.canAssignTask(currentUserId));
        model.addAttribute("assignableUsers", notificationService.getAssignableUsers(currentUserId));

        return "notifications";
    }

    @PostMapping("/notifications/assign")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public String assignNotification(
            @RequestParam Long receiverUserId,
            @RequestParam String title,
            @RequestParam String content,
            @RequestParam(required = false) LocalDate dueDate,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        Optional<Long> senderOpt = notificationService.getCurrentUserId();
        if (senderOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Không xác định được người gửi.");
            return "redirect:/notifications";
        }

        try {
            NotificationAssignment assignment = notificationService.createAssignmentNotification(
                    senderOpt.get(),
                    receiverUserId,
                    title,
                    content,
                    dueDate
            );

            String newValue = String.format(
                    "receiverUserId=%d; title=%s; dueDate=%s; taskStatus=%s",
                    receiverUserId,
                    title,
                    dueDate,
                    assignment.getTaskStatus()
            );
            auditLogService.createForCurrentUser(
                    "ASSIGN_NOTIFICATION",
                    "NOTIFICATION",
                    assignment.getNotificationId(),
                    null,
                    newValue,
                    request.getRemoteAddr()
            );

            redirectAttributes.addFlashAttribute("success", "Đã gửi thông báo phân việc thành công.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "Gửi thông báo thất bại: " + ex.getMessage());
        }
        return "redirect:/notifications";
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
