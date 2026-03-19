package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.cereal_management.dto.NotificationView;
import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;

@Controller
public class NotificationController {

    private static final int PAGE_SIZE = 10;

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
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            HttpServletRequest request,
            Model model
    ) {
        notificationService.ensureAuditWarningDigest();
        List<NotificationView> allNotifications = notificationService.getNotificationViews(
                fromDate, toDate, type, keyword, status
        );
        int safePage = Math.max(page, 0);
        int totalItems = allNotifications.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / PAGE_SIZE));
        if (safePage >= totalPages) {
            safePage = totalPages - 1;
        }

        int fromIndex = safePage * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, totalItems);
        List<NotificationView> notifications = fromIndex >= totalItems
                ? Collections.emptyList()
                : allNotifications.subList(fromIndex, toIndex);

        model.addAttribute(
                "notifications",
                notifications
        );
        model.addAttribute("types", NotificationType.values());
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("type", type);
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", safePage);
        model.addAttribute("pageSize", PAGE_SIZE);
        model.addAttribute("totalItems", totalItems);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("hasPrevious", safePage > 0);
        model.addAttribute("hasNext", safePage + 1 < totalPages);
        model.addAttribute("currentUrl", buildCurrentUrl(request));

        return "notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(
            @PathVariable Long id,
            @RequestParam(value = "redirectTo", required = false) String redirectTo
    ) {
        notificationService.markRead(id);
        return "redirect:" + safeRedirect(redirectTo);
    }

    @PostMapping("/notifications/{id}/process")
    public String markProcessed(
            @PathVariable Long id,
            @RequestParam(value = "redirectTo", required = false) String redirectTo
    ) {
        notificationService.markProcessed(id);
        return "redirect:" + safeRedirect(redirectTo);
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

    private String buildCurrentUrl(HttpServletRequest request) {
        if (request == null) {
            return "/notifications";
        }
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        if (query == null || query.isBlank()) {
            return uri;
        }
        return uri + "?" + query;
    }

    private String safeRedirect(String redirectTo) {
        if (redirectTo == null || redirectTo.isBlank()) {
            return "/notifications";
        }
        String trimmed = redirectTo.trim();
        if (!trimmed.startsWith("/") || trimmed.startsWith("//")) {
            return "/notifications";
        }
        return trimmed;
    }
}
