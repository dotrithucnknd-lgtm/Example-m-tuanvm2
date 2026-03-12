package com.cereal_management.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.dto.ExportDetailTimelineItem;
import com.cereal_management.dto.ExportDocumentHubItem;
import com.cereal_management.dto.ExportListRowView;
import com.cereal_management.model.AuditLog;
import com.cereal_management.model.ExportComplianceIssue;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportSavedView;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.User;
import com.cereal_management.repository.ExportComplianceIssueRepository;
import com.cereal_management.repository.ExportSavedViewRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ExportListFeatureService;
import com.cereal_management.service.ExportOrderService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/exports")
public class ExportListController {

    private static final String DEFAULT_SORT = "createdDate";
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ExportOrderService exportOrderService;
    private final ExportListFeatureService exportListFeatureService;
    private final ExportComplianceIssueRepository exportComplianceIssueRepository;
    private final ExportSavedViewRepository exportSavedViewRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public ExportListController(
            ExportOrderService exportOrderService,
            ExportListFeatureService exportListFeatureService,
            ExportComplianceIssueRepository exportComplianceIssueRepository,
            ExportSavedViewRepository exportSavedViewRepository,
            UserRepository userRepository,
            AuditLogService auditLogService
    ) {
        this.exportOrderService = exportOrderService;
        this.exportListFeatureService = exportListFeatureService;
        this.exportComplianceIssueRepository = exportComplianceIssueRepository;
        this.exportSavedViewRepository = exportSavedViewRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String listExports(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ExportStatus status,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Boolean missingDoc,
            @RequestParam(required = false) Boolean overdueSla,
            @RequestParam(required = false) Long savedViewId,
            @RequestParam(required = false) String viewRole,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = DEFAULT_SORT) String sortField,
            @RequestParam(defaultValue = "desc") String sortDir,
            Authentication authentication,
            Model model
    ) {
        String roleForView = viewRole == null || viewRole.isBlank()
                ? resolveViewRole(authentication)
                : viewRole.trim().toUpperCase(Locale.ROOT);

        if (savedViewId != null && authentication != null) {
            ExportSavedView savedView = exportSavedViewRepository.findByIdAndUsername(savedViewId, authentication.getName())
                    .orElse(null);
            if (savedView != null) {
                status = parseStatus(savedView.getStatusFilter());
                riskLevel = savedView.getRiskLevelFilter();
                country = savedView.getCountryFilter();
                missingDoc = savedView.getMissingDocFilter();
                overdueSla = savedView.getOverdueSlaFilter();
            }
        }

        String safeSortField = resolveSortField(sortField);
        Sort sort = "asc".equalsIgnoreCase(sortDir)
                ? Sort.by(safeSortField).ascending()
                : Sort.by(safeSortField).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<ExportListRowView> exportPage = exportListFeatureService.search(
                keyword,
                status,
                riskLevel,
                country,
                missingDoc,
                overdueSla,
                pageable
        );

        model.addAttribute("exportPage", exportPage);
        model.addAttribute("rows", exportPage.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("riskLevel", riskLevel);
        model.addAttribute("country", country);
        model.addAttribute("missingDoc", missingDoc);
        model.addAttribute("overdueSla", overdueSla);
        model.addAttribute("statuses", ExportStatus.values());
        model.addAttribute("statusLabels", buildStatusLabels());
        model.addAttribute("sortField", safeSortField);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("size", size);
        model.addAttribute("viewRole", roleForView);
        model.addAttribute("savedViews", exportListFeatureService.getSavedViews(authentication.getName(), roleForView));
        model.addAttribute("assignableUsers", userRepository.findAll());
        model.addAttribute("title", "Danh sách đơn xuất");

        return "export-list";
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String viewDetails(@PathVariable Long id, Model model) {
        ExportOrder exportOrder = exportOrderService.findById(id);
        List<ExportComplianceIssue> complianceIssues = exportComplianceIssueRepository.findByExportOrderIdOrderByCreatedAtDesc(id);
        List<ExportComplianceIssue> openIssues = complianceIssues.stream()
                .filter(issue -> "OPEN".equalsIgnoreCase(issue.getStatus()))
                .toList();

        List<Long> assigneeIds = complianceIssues.stream()
                .map(ExportComplianceIssue::getAssigneeUserId)
                .filter(userId -> userId != null)
                .distinct()
                .toList();
        Map<Long, String> issueAssigneeNames = assigneeIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(assigneeIds).stream()
                .collect(Collectors.toMap(User::getUserId, User::getUsername));

        LocalDateTime deadline = openIssues.stream()
                .map(ExportComplianceIssue::getSlaDueAt)
                .filter(value -> value != null)
                .min(Comparator.naturalOrder())
                .orElse(null);
        String ownerName = exportOrder.getAssignedTo() == null
                ? "Chưa phân công"
                : userRepository.findById(exportOrder.getAssignedTo())
                .map(User::getUsername)
                .orElse("Không rõ");
        List<AuditLog> auditLogs = auditLogService.getEntityLogs("EXPORT_ORDER", id, 30);

        model.addAttribute("exportOrder", exportOrder);
        model.addAttribute("detailItems", exportOrderService.findItemsByOrderId(id));
        model.addAttribute("complianceIssues", complianceIssues);
        model.addAttribute("issueAssigneeNames", issueAssigneeNames);
        model.addAttribute("kpiRiskScore", calculateRiskScore(complianceIssues));
        model.addAttribute("kpiOwner", ownerName);
        model.addAttribute("kpiDeadline", deadline);
        model.addAttribute("statusLabel", statusLabel(exportOrder.getStatus()));
        model.addAttribute("timelineItems", buildTimeline(exportOrder, complianceIssues));
        model.addAttribute("documentHubItems", buildDocumentHub(exportOrder, complianceIssues));
        model.addAttribute("auditLogs", auditLogs);
        model.addAttribute("canApprove", exportOrder.getStatus() == ExportStatus.DRAFT);
        model.addAttribute("canComplete", exportOrder.getStatus() == ExportStatus.APPROVED);
        model.addAttribute("canEdit", exportOrder.getStatus() == ExportStatus.DRAFT);
        model.addAttribute(
                "isCompleted",
                exportOrder.getStatus() == ExportStatus.COMPLETED || exportOrder.getStatus() == ExportStatus.SHIPPED
        );
        return "export-detail";
    }

    /**
     * Gửi đơn DRAFT cho quy trình duyệt.
     */
    @PostMapping("/{id}/submit-approval")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String submitForApproval(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            boolean canApproveImmediately = hasManagerOrAdmin(authentication.getAuthorities());
            ExportOrder updatedOrder = exportOrderService.submitForApproval(id, canApproveImmediately);
            String message = canApproveImmediately
                    ? "Đơn xuất đã được duyệt."
                    : "Đơn xuất đã gửi cho quản lý duyệt.";
            redirectAttributes.addFlashAttribute("successMessage", message);
            try {
                String action = canApproveImmediately ? "APPROVE" : "SUBMIT_APPROVAL";
                String oldValue = "status=" + beforeOrder.getStatus();
                String newValue = "status=" + updatedOrder.getStatus();
                auditLogService.createForCurrentUser(
                        action,
                        "EXPORT_ORDER",
                        id,
                        oldValue,
                        newValue,
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
                // Không chặn luồng nghiệp vụ nếu ghi audit lỗi.
            }
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exports/" + id;
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String completeOrder(@PathVariable Long id, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            ExportOrder updatedOrder = exportOrderService.completeOrder(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đơn xuất đã hoàn tất.");
            try {
                auditLogService.createForCurrentUser(
                        "COMPLETE",
                        "EXPORT_ORDER",
                        id,
                        "status=" + beforeOrder.getStatus(),
                        "status=" + updatedOrder.getStatus(),
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
                // Không chặn luồng nghiệp vụ nếu ghi audit lỗi.
            }
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exports";
    }

    @PostMapping("/saved-views")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String saveView(
            @RequestParam String viewName,
            @RequestParam String viewRole,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ExportStatus status,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Boolean missingDoc,
            @RequestParam(required = false) Boolean overdueSla,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            exportListFeatureService.saveView(
                    authentication.getName(),
                    viewRole,
                    viewName,
                    status,
                    riskLevel,
                    country,
                    missingDoc,
                    overdueSla
            );
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu bộ lọc.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exports?keyword=" + safe(keyword)
                + "&status=" + safe(status == null ? null : status.name())
                + "&riskLevel=" + safe(riskLevel)
                + "&country=" + safe(country)
                + "&missingDoc=" + safe(Boolean.TRUE.equals(missingDoc) ? "true" : null)
                + "&overdueSla=" + safe(Boolean.TRUE.equals(overdueSla) ? "true" : null)
                + "&viewRole=" + safe(viewRole);
    }

    @PostMapping("/bulk-action")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String bulkAction(
            @RequestParam String action,
            @RequestParam(name = "selectedIds", required = false) List<Long> selectedIds,
            @RequestParam(required = false) Long assigneeUserId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            int affected;
            switch (action) {
                case "ASSIGN":
                    affected = exportListFeatureService.bulkAssign(selectedIds, assigneeUserId);
                    redirectAttributes.addFlashAttribute("successMessage", "Đã gán người xử lý cho " + affected + " đơn.");
                    break;
                case "RELEASE":
                    affected = exportListFeatureService.bulkRelease(selectedIds);
                    redirectAttributes.addFlashAttribute("successMessage", "Đã mở khóa " + affected + " đơn bị chặn.");
                    break;
                case "REGENERATE_DOCS":
                    affected = exportListFeatureService.bulkRegenerateDocs(selectedIds);
                    redirectAttributes.addFlashAttribute("successMessage", "Đã xếp hàng tái tạo chứng từ cho " + affected + " đơn.");
                    break;
                default:
                    redirectAttributes.addFlashAttribute("errorMessage", "Hành động không hỗ trợ: " + action);
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exports";
    }

    @GetMapping("/export-file")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public ResponseEntity<String> exportFile(
            @RequestParam(defaultValue = "csv") String format,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ExportStatus status,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Boolean missingDoc,
            @RequestParam(required = false) Boolean overdueSla
    ) {
        String csv = exportListFeatureService.exportCsv(keyword, status, riskLevel, country, missingDoc, overdueSla);
        String lower = format == null ? "csv" : format.toLowerCase(Locale.ROOT);
        String filename = "danh-sach-xuat-" + System.currentTimeMillis() + ("xls".equals(lower) ? ".xls" : ".csv");
        MediaType mediaType = "xls".equals(lower)
                ? MediaType.parseMediaType("application/vnd.ms-excel")
                : MediaType.parseMediaType("text/csv");
        String fileContent = "xls".equals(lower) ? csv.replace(",", "\t") : csv;
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(fileContent);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String approveOrder(@PathVariable Long id, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            ExportOrder updatedOrder = exportOrderService.approveOrder(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đơn xuất đã được duyệt.");
            try {
                auditLogService.createForCurrentUser(
                        "APPROVE",
                        "EXPORT_ORDER",
                        id,
                        "status=" + beforeOrder.getStatus(),
                        "status=" + updatedOrder.getStatus(),
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
                // Không chặn luồng nghiệp vụ nếu ghi audit lỗi.
            }
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exports";
    }

    private String resolveSortField(String sortField) {
        if ("status".equals(sortField) || "exportCode".equals(sortField) || "createdDate".equals(sortField)) {
            return sortField;
        }
        return DEFAULT_SORT;
    }

    private int calculateRiskScore(List<ExportComplianceIssue> issues) {
        if (issues == null || issues.isEmpty()) {
            return 10;
        }

        int score = 0;
        for (ExportComplianceIssue issue : issues) {
            if (issue == null) {
                continue;
            }
            boolean open = "OPEN".equalsIgnoreCase(issue.getStatus());
            score += open ? 18 : 8;

            String reasonCode = toUpper(issue.getReasonCode());
            if (reasonCode.contains("SANCTIONS")) {
                score += 35;
            } else if (reasonCode.contains("LICENSE")) {
                score += 28;
            } else if (reasonCode.contains("DOC_MISSING") || reasonCode.contains("DOCUMENT")) {
                score += 18;
            } else {
                score += 12;
            }

            if (open && issue.getSlaDueAt() != null && issue.getSlaDueAt().isBefore(LocalDateTime.now())) {
                score += 15;
            }
        }
        return Math.min(score, 100);
    }

    private List<ExportDetailTimelineItem> buildTimeline(ExportOrder exportOrder, List<ExportComplianceIssue> issues) {
        List<ExportDetailTimelineItem> timeline = new ArrayList<>();

        if (exportOrder.getCreatedDate() != null) {
            timeline.add(new ExportDetailTimelineItem(
                    exportOrder.getCreatedDate(),
                    "Khởi tạo đơn xuất",
                    "Đơn " + safeDisplay(exportOrder.getExportCode()) + " được tạo bởi " + safeDisplay(exportOrder.getCreatedBy())
            ));
        }

        if (issues != null) {
            for (ExportComplianceIssue issue : issues) {
                LocalDateTime eventTime = issue.getCreatedAt() == null ? exportOrder.getCreatedDate() : issue.getCreatedAt();
                String detail = safeDisplay(issue.getReasonCode()) + " - "
                        + safeDisplay(issue.getReasonMessage()) + " ("
                        + checkTypeLabel(issue.getCheckType()) + "), trạng thái "
                        + issueStatusLabel(issue.getStatus()) + ", SLA "
                        + formatDateTime(issue.getSlaDueAt()) + ".";
                timeline.add(new ExportDetailTimelineItem(
                        eventTime,
                        "Phát sinh ngoại lệ tuân thủ",
                        detail
                ));
            }
        }

        LocalDateTime statusTime = timeline.stream()
                .map(ExportDetailTimelineItem::getTimestamp)
                .filter(value -> value != null)
                .max(Comparator.naturalOrder())
                .orElse(exportOrder.getCreatedDate());

        timeline.add(new ExportDetailTimelineItem(
                statusTime,
                "Trạng thái hiện tại: " + statusLabel(exportOrder.getStatus()),
                "Người phụ trách: " + (exportOrder.getAssignedTo() == null ? "Chưa phân công" : "Đã phân công")
        ));

        timeline.sort(Comparator.comparing(
                ExportDetailTimelineItem::getTimestamp,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return timeline;
    }

    private List<ExportDocumentHubItem> buildDocumentHub(ExportOrder exportOrder, List<ExportComplianceIssue> issues) {
        boolean blocked = exportOrder.getStatus() == ExportStatus.BLOCKED;
        boolean finalized = exportOrder.getStatus() == ExportStatus.APPROVED
                || exportOrder.getStatus() == ExportStatus.COMPLETED
                || exportOrder.getStatus() == ExportStatus.SHIPPED;
        boolean hasMissingDoc = issues != null && issues.stream()
                .anyMatch(issue -> containsAny(issue.getReasonCode(), "DOC_MISSING", "DOCUMENT"));

        LocalDateTime updatedAt = exportOrder.getCreatedDate();
        if (issues != null) {
            updatedAt = issues.stream()
                    .map(ExportComplianceIssue::getCreatedAt)
                    .filter(value -> value != null)
                    .max(Comparator.naturalOrder())
                    .orElse(updatedAt);
        }

        Map<String, String> documents = new LinkedHashMap<>();
        documents.put("Hóa đơn thương mại (Commercial Invoice)", "COMMERCIAL_INVOICE");
        documents.put("Phiếu đóng gói (Packing List)", "PACKING_LIST");
        documents.put("Giấy chứng nhận xuất xứ (COO)", "COO");
        documents.put("Chỉ dẫn giao hàng của chủ hàng (SLI)", "SLI");
        documents.put("EEI / AES", "EEI_AES");

        List<ExportDocumentHubItem> items = new ArrayList<>();
        for (Map.Entry<String, String> entry : documents.entrySet()) {
            String documentCode = entry.getValue();
            String status = "Bản nháp";
            if (blocked) {
                status = hasMissingDoc ? "Thiếu hồ sơ" : "Đang chờ xử lý";
            } else if (finalized) {
                status = "Đã xác nhận";
            }
            String version = finalized ? "v1.0" : "v0.1";
            String history = blocked
                    ? "Có thay đổi do xử lý ngoại lệ tuân thủ."
                    : finalized
                    ? "Đã xác thực trong bước duyệt lô xuất."
                    : "Khởi tạo tự động từ biểu mẫu đơn xuất.";

            items.add(new ExportDocumentHubItem(
                    entry.getKey(),
                    version,
                    statusForDocument(status, documentCode, hasMissingDoc),
                    updatedAt,
                    history
            ));
        }
        return items;
    }

    private String statusForDocument(String baseStatus, String documentCode, boolean hasMissingDoc) {
        if (!hasMissingDoc) {
            return baseStatus;
        }
        if ("COMMERCIAL_INVOICE".equals(documentCode) || "PACKING_LIST".equals(documentCode) || "COO".equals(documentCode)) {
            return "Thiếu hồ sơ";
        }
        return baseStatus;
    }

    private String statusLabel(ExportStatus status) {
        if (status == null) {
            return "Không rõ";
        }
        return switch (status) {
            case DRAFT -> "Bản nháp";
            case SCREENING -> "Sàng lọc";
            case LICENSE_CHECK -> "Kiểm tra giấy phép";
            case CUSTOMS_FILING -> "Khai báo hải quan";
            case BLOCKED -> "Bị chặn";
            case PENDING_APPROVAL -> "Chờ duyệt";
            case APPROVED -> "Đã duyệt";
            case SHIPPED -> "Đã giao";
            case COMPLETED -> "Hoàn tất";
        };
    }

    private String issueStatusLabel(String status) {
        String normalized = toUpper(status);
        return switch (normalized) {
            case "OPEN" -> "đang mở";
            case "RESOLVED" -> "đã xử lý";
            default -> normalized.isBlank() ? "không rõ" : normalized.toLowerCase(Locale.ROOT);
        };
    }

    private String checkTypeLabel(String checkType) {
        String normalized = toUpper(checkType);
        return switch (normalized) {
            case "SANCTIONS" -> "Sàng lọc cấm vận";
            case "LICENSE" -> "Giấy phép xuất khẩu";
            case "CUSTOMS_FILING" -> "Khai báo hải quan";
            default -> normalized.isBlank() ? "Không xác định" : normalized;
        };
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DATE_TIME_FORMAT);
    }

    private boolean containsAny(String value, String... needles) {
        String normalized = toUpper(value);
        for (String needle : needles) {
            if (normalized.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String toUpper(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private String safeDisplay(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private Map<String, String> buildStatusLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        for (ExportStatus status : ExportStatus.values()) {
            labels.put(status.name(), statusLabel(status));
        }
        return labels;
J    }

    private boolean hasManagerOrAdmin(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream().anyMatch(auth ->
                "ROLE_ADMIN".equals(auth.getAuthority())
                        || "ROLE_WAREHOUSE_MANAGER".equals(auth.getAuthority())
                        || "ADMIN".equals(auth.getAuthority())
                        || "WAREHOUSE_MANAGER".equals(auth.getAuthority()));
    }

    private String resolveViewRole(Authentication authentication) {
        if (authentication == null) {
            return "OPS";
        }
        boolean manager = authentication.getAuthorities().stream()
                .anyMatch(role -> "ROLE_WAREHOUSE_MANAGER".equals(role.getAuthority()) || "WAREHOUSE_MANAGER".equals(role.getAuthority()));
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(role -> "ROLE_ADMIN".equals(role.getAuthority()) || "ADMIN".equals(role.getAuthority()));
        if (admin) {
            return "COMPLIANCE";
        }
        if (manager) {
            return "MANAGER";
        }
        return "OPS";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private ExportStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return ExportStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
