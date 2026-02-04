package com.cereal_management.controller;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
}
