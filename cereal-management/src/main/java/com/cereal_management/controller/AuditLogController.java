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
            @RequestParam(required = false) LocalDate logDate,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityName,
            @RequestParam(defaultValue = "false") boolean warningOnly,
            Model model
    ) {
        model.addAttribute(
                "auditLogs",
                auditLogService.getAuditLogs(logDate, fromDate, toDate, userId, action, entityName, warningOnly)
        );
        model.addAttribute("logDate", logDate);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("userId", userId);
        model.addAttribute("action", action);
        model.addAttribute("entityName", entityName);
        model.addAttribute("warningOnly", warningOnly);
        return "audit-logs";
    }
}
