package com.cereal_management.controller;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpServletRequest;

import com.cereal_management.model.AuditLog;
import com.cereal_management.service.AuditLogService;

@Controller
@PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
public class AuditLogController {

    private static final int PAGE_SIZE = 10;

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
            @RequestParam(defaultValue = "0") int page,
            Model model,
            HttpServletRequest request
    ) {
        List<AuditLog> filteredAuditLogs = auditLogService.getAuditLogs(
                logDate,
                fromDate,
                toDate,
                userId,
                action,
                entityName,
                warningOnly
        );
        long warningCount = filteredAuditLogs.stream().filter(this::isWarningActive).count();
        int safePage = Math.max(page, 0);
        int totalItems = filteredAuditLogs.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / PAGE_SIZE));
        if (safePage >= totalPages) {
            safePage = totalPages - 1;
        }

        int fromIndex = safePage * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, totalItems);
        List<AuditLog> auditLogs = fromIndex >= totalItems
                ? Collections.emptyList()
                : filteredAuditLogs.subList(fromIndex, toIndex);

        model.addAttribute("auditLogs", auditLogs);
        model.addAttribute("warningCount", warningCount);
        model.addAttribute("logDate", logDate);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("userId", userId);
        model.addAttribute("action", action);
        model.addAttribute("entityName", entityName);
        model.addAttribute("warningOnly", warningOnly);
        model.addAttribute("currentPage", safePage);
        model.addAttribute("pageSize", PAGE_SIZE);
        model.addAttribute("totalItems", totalItems);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("hasPrevious", safePage > 0);
        model.addAttribute("hasNext", safePage + 1 < totalPages);
        model.addAttribute("currentUrl", buildCurrentUrl(request));
        return "audit-logs";
    }

    @PostMapping({"/audit-logs/{auditId}/ignore", "/settings/audit-logs/{auditId}/ignore"})
    public String ignoreWarning(
            @PathVariable("auditId") Long auditId,
            @RequestParam(value = "redirectTo", required = false) String redirectTo
    ) {
        auditLogService.ignoreWarningForCurrentUser(auditId);
        return "redirect:" + safeRedirect(redirectTo);
    }

    @GetMapping({"/audit-logs/export", "/settings/audit-logs/export"})
    public ResponseEntity<byte[]> exportAuditLogsToExcel(
            @RequestParam(required = false) LocalDate logDate,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityName,
            @RequestParam(defaultValue = "false") boolean warningOnly
    ) throws IOException {
        List<AuditLog> logs = auditLogService.getAuditLogs(logDate, fromDate, toDate, userId, action, entityName, warningOnly)
                .stream()
                .filter(this::isImportExportLog)
                .toList();

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("AuditLog_XuatNhap");
            String[] headers = {
                    "STT",
                    "Thoi gian",
                    "User ID",
                    "Hanh dong",
                    "Thuc the",
                    "Entity ID",
                    "IP",
                    "Gia tri cu",
                    "Gia tri moi",
                    "Warning"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }

            DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
            int rowIndex = 1;
            for (AuditLog log : logs) {
                Row row = sheet.createRow(rowIndex);
                row.createCell(0).setCellValue(rowIndex);
                row.createCell(1).setCellValue(log.getCreatedAt() == null ? "" : log.getCreatedAt().format(dateTimeFormatter));
                row.createCell(2).setCellValue(log.getUserId() == null ? "" : log.getUserId().toString());
                row.createCell(3).setCellValue(safe(log.getAction()));
                row.createCell(4).setCellValue(safe(log.getEntityName()));
                row.createCell(5).setCellValue(log.getEntityId() == null ? "" : log.getEntityId().toString());
                row.createCell(6).setCellValue(safe(log.getIpAddress()));
                row.createCell(7).setCellValue(safe(log.getOldValue()));
                row.createCell(8).setCellValue(safe(log.getNewValue()));
                row.createCell(9).setCellValue(warningLabel(log));
                rowIndex++;
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            String fileName = buildFileName(fromDate, toDate, logDate);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    ))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .body(outputStream.toByteArray());
        }
    }

    private boolean hasWarning(AuditLog log) {
        String oldValue = log.getOldValue() == null ? "" : log.getOldValue().toLowerCase();
        String newValue = log.getNewValue() == null ? "" : log.getNewValue().toLowerCase();
        return oldValue.contains("warning=") || newValue.contains("warning=");
    }

    private boolean isWarningActive(AuditLog log) {
        return hasWarning(log) && !Boolean.TRUE.equals(log.getWarningIgnored());
    }

    private String warningLabel(AuditLog log) {
        if (!hasWarning(log)) {
            return "NO";
        }
        return Boolean.TRUE.equals(log.getWarningIgnored()) ? "IGNORED" : "YES";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private boolean isImportExportLog(AuditLog log) {
        if (log.getEntityName() == null) {
            return false;
        }
        String entity = log.getEntityName().toUpperCase(Locale.ROOT);
        return "IMPORT_ORDER".equals(entity) || "EXPORT_ORDER".equals(entity);
    }

    private String buildFileName(LocalDate fromDate, LocalDate toDate, LocalDate logDate) {
        DateTimeFormatter fileDate = DateTimeFormatter.ofPattern("yyyyMMdd");
        if (logDate != null) {
            return "audit-log-" + logDate.format(fileDate) + ".xlsx";
        }
        if (fromDate != null || toDate != null) {
            String from = fromDate == null ? "start" : fromDate.format(fileDate);
            String to = toDate == null ? "end" : toDate.format(fileDate);
            return "audit-log-" + from + "-to-" + to + ".xlsx";
        }
        return "audit-log-all.xlsx";
    }

    private String buildCurrentUrl(HttpServletRequest request) {
        if (request == null) {
            return "/audit-logs";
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
            return "/audit-logs";
        }
        String trimmed = redirectTo.trim();
        if (!trimmed.startsWith("/") || trimmed.startsWith("//")) {
            return "/audit-logs";
        }
        return trimmed;
    }
}
