package com.cereal_management.controller;

import java.time.LocalDate;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.cereal_management.service.AuditLogService;

@Controller
@PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping({"/audit-logs", "/settings/audit-logs"})
    public String listAuditLogs(
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityName,
            Model model
    ) {
        model.addAttribute(
                "auditLogs",
                auditLogService.getAuditLogs(fromDate, toDate, userId, action, entityName)
        );
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("userId", userId);
        model.addAttribute("action", action);
        model.addAttribute("entityName", entityName);
        return "audit-logs";
    }
}
