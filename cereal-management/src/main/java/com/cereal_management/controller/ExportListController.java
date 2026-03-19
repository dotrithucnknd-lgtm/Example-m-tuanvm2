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
import com.cereal_management.dto.ExportListRowView;
import com.cereal_management.model.AuditLog;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportSavedView;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.Partner;
import com.cereal_management.model.User;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.ExportSavedViewRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ExportListFeatureService;
import com.cereal_management.service.ExportOrderService;
import com.cereal_management.service.NotificationService;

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
    private final ExportSavedViewRepository exportSavedViewRepository;
    private final UserRepository userRepository;
    private final PartnerRepository partnerRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public ExportListController(
            ExportOrderService exportOrderService,
            ExportListFeatureService exportListFeatureService,
            ExportSavedViewRepository exportSavedViewRepository,
            UserRepository userRepository,
            PartnerRepository partnerRepository,
            AuditLogService auditLogService,
            NotificationService notificationService
    ) {
        this.exportOrderService = exportOrderService;
        this.exportListFeatureService = exportListFeatureService;
        this.exportSavedViewRepository = exportSavedViewRepository;
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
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
        model.addAttribute("statuses", allowedStatuses());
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
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String viewDetails(@PathVariable Long id, Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
        ExportOrder exportOrder = exportOrderService.findById(id);
        if (!canPartnerAccess(authentication, exportOrder)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bạn không có quyền xem đơn xuất này.");
            return "redirect:/export/create";
        }

        String ownerName = exportOrder.getAssignedTo() == null
                ? "Chưa phân công"
                : userRepository.findById(exportOrder.getAssignedTo())
                .map(User::getUsername)
                .orElse("Không rõ");
        List<AuditLog> auditLogs = auditLogService.getEntityLogs("EXPORT_ORDER", id, 30);

        model.addAttribute("exportOrder", exportOrder);
        model.addAttribute("detailItems", exportOrderService.findItemsByOrderId(id));
        model.addAttribute("kpiRiskScore", 10);
        model.addAttribute("kpiOwner", ownerName);
        model.addAttribute("kpiDeadline", null);
        model.addAttribute("statusLabel", statusLabel(exportOrder.getStatus()));
        model.addAttribute("timelineItems", buildTimeline(exportOrder));
        model.addAttribute("auditLogs", auditLogs);
        boolean isManager = hasRole(authentication, "WAREHOUSE_MANAGER");
        boolean isStaff = hasRole(authentication, "WAREHOUSE_STAFF");
        boolean isPartner = hasRole(authentication, "PARTNER");
        boolean isDraft = exportOrder.getStatus() == ExportStatus.DRAFT;
        boolean isPending = exportOrder.getStatus() == ExportStatus.PENDING_APPROVAL;
        boolean isPendingImport = exportOrder.getStatus() == ExportStatus.PENDING_IMPORT;
        boolean isApproved = exportOrder.getStatus() == ExportStatus.APPROVED;
        boolean isCompleted = exportOrder.getStatus() == ExportStatus.COMPLETED
                || exportOrder.getStatus() == ExportStatus.CANCELLED;

        boolean showSubmit = isDraft && (isStaff || isManager);
        boolean showApprove = isPending && isStaff;
        boolean showComplete = isApproved && isManager;
        boolean showCancel = !isCompleted && (isDraft || isPending || isPendingImport || isApproved)
                && (isManager || isStaff || isPartner);

        model.addAttribute("showSubmit", showSubmit);
        model.addAttribute("showApprove", showApprove);
        model.addAttribute("showComplete", showComplete);
        model.addAttribute("showCancel", showCancel);
        model.addAttribute("showActions", !isCompleted && (showSubmit || showApprove || showComplete || showCancel));
        model.addAttribute("isCompleted", isCompleted);
        return "export-detail";
    }

    /**
     * Gửi đơn DRAFT cho quy trình duyệt.
     */
    @PostMapping("/{id}/submit-approval")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String submitForApproval(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            ExportOrder updatedOrder = exportOrderService.submitForApproval(id, false);
            String message = updatedOrder.getStatus() == ExportStatus.PENDING_IMPORT
                    ? "Don xuat da chuyen sang cho nhap hang."
                    : "Don xuat da chuyen sang cho duyet.";
            redirectAttributes.addFlashAttribute("successMessage", message);
            try {
                String action = "SUBMIT_APPROVAL";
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
            notificationService.createJobFailureAlert(
                    "EXPORT_SUBMIT",
                    "Gửi duyệt đơn xuất thất bại (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_STAFF",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports/" + id;
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String completeOrder(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            String username = authentication == null ? null : authentication.getName();
            ExportOrder updatedOrder = exportOrderService.completeOrder(id, username);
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
            notificationService.createJobFailureAlert(
                    "EXPORT_COMPLETE",
                    "Hoàn tất đơn xuất thất bại (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_MANAGER",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports";
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String rejectOrder(
            @PathVariable Long id,
            @RequestParam(defaultValue = "CANCELLED") String target,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            ExportStatus targetStatus = parseStatus(target);
            ExportOrder updatedOrder = exportOrderService.rejectOrder(id, targetStatus);
            redirectAttributes.addFlashAttribute("successMessage", "Đơn xuất đã được từ chối.");
            try {
                auditLogService.createForCurrentUser(
                        "REJECT",
                        "EXPORT_ORDER",
                        id,
                        "status=" + beforeOrder.getStatus(),
                        "status=" + updatedOrder.getStatus(),
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
                // Không chặn luồng nghiệp vụ nếu ghi audit lỗi.
            }
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_REJECT",
                    "Từ chối đơn xuất thất bại (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_MANAGER",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports/" + id;
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String cancelOrder(@PathVariable Long id, Authentication authentication, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            if (!canPartnerAccess(authentication, beforeOrder)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Bạn không có quyền hủy đơn xuất này.");
                return "redirect:/export/create";
            }
            ExportOrder updatedOrder = exportOrderService.cancelOrder(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đơn xuất đã được hủy.");
            try {
                auditLogService.createForCurrentUser(
                        "CANCEL",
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
            notificationService.createJobFailureAlert(
                    "EXPORT_CANCEL",
                    "Hủy đơn xuất thất bại (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_MANAGER",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports/" + id;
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
                    redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái cho " + affected + " đơn.");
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
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String approveOrder(@PathVariable Long id, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            ExportOrder updatedOrder = exportOrderService.approveOrder(id);
            String message = updatedOrder.getStatus() == ExportStatus.PENDING_IMPORT
                    ? "Đơn xuất chuyển sang chờ nhập hàng."
                    : "Đơn xuất đã kiểm tra tồn kho, chuyển sang chờ xuất kho.";
            redirectAttributes.addFlashAttribute("successMessage", message);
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
            notificationService.createJobFailureAlert(
                    "EXPORT_APPROVE",
                    "Duyệt đơn xuất thất bại (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_MANAGER",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports";
    }

    private String resolveSortField(String sortField) {
        if ("status".equals(sortField) || "exportCode".equals(sortField) || "createdDate".equals(sortField)) {
            return sortField;
        }
        return DEFAULT_SORT;
    }

    private List<ExportDetailTimelineItem> buildTimeline(ExportOrder exportOrder) {
        List<ExportDetailTimelineItem> timeline = new ArrayList<>();

        if (exportOrder.getCreatedDate() != null) {
            timeline.add(new ExportDetailTimelineItem(
                    exportOrder.getCreatedDate(),
                    "Khởi tạo đơn xuất",
                    "Đơn " + safeDisplay(exportOrder.getExportCode()) + " được tạo bởi " + safeDisplay(exportOrder.getCreatedBy())
            ));
        }

        LocalDateTime statusTime = exportOrder.getCreatedDate();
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

    private String statusLabel(ExportStatus status) {
        if (status == null) {
            return "Không rõ";
        }
        return switch (status) {
            case DRAFT -> "Bản nháp";
            case PENDING_APPROVAL -> "Chờ duyệt";
            case PENDING_IMPORT -> "Cho nhap hang";
            case APPROVED -> "Chờ xuất kho";
            case READY_TO_SHIP -> "Chờ xuất kho";
            case IN_TRANSIT -> "Chờ xuất kho";
            case COMPLETED -> "Hoàn tất";
            case CANCELLED -> "Đã hủy";
        };
    }

    private Map<String, String> buildStatusLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        for (ExportStatus status : allowedStatuses()) {
            labels.put(status.name(), statusLabel(status));
        }
        return labels;
    }

    private List<ExportStatus> allowedStatuses() {
        return List.of(
                ExportStatus.DRAFT,
                ExportStatus.PENDING_APPROVAL,
                ExportStatus.PENDING_IMPORT,
                ExportStatus.APPROVED,
                ExportStatus.COMPLETED,
                ExportStatus.CANCELLED
        );
    }

    private boolean hasManagerOrAdmin(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream().anyMatch(auth ->
                "ROLE_WAREHOUSE_MANAGER".equals(auth.getAuthority())
                        || "WAREHOUSE_MANAGER".equals(auth.getAuthority()));
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null || role == null || role.isBlank()) {
            return false;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        return authentication.getAuthorities().stream().anyMatch(auth -> {
            String value = auth.getAuthority();
            if (value == null) {
                return false;
            }
            String raw = value.trim().toUpperCase(Locale.ROOT);
            return raw.equals(normalized) || raw.equals("ROLE_" + normalized);
        });
    }

    private boolean canPartnerAccess(Authentication authentication, ExportOrder order) {
        if (!hasRole(authentication, "PARTNER")) {
            return true;
        }
        if (authentication == null || order == null || order.getPartnerName() == null) {
            return false;
        }
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        if (user == null || user.getPartnerId() == null) {
            return false;
        }
        Partner partner = partnerRepository.findById(user.getPartnerId()).orElse(null);
        if (partner == null || partner.getPartnerName() == null) {
            return false;
        }
        return partner.getPartnerName().equalsIgnoreCase(order.getPartnerName());
    }

    private String resolveViewRole(Authentication authentication) {
        if (authentication == null) {
            return "OPS";
        }
        boolean manager = authentication.getAuthorities().stream()
                .anyMatch(role -> "ROLE_WAREHOUSE_MANAGER".equals(role.getAuthority()) || "WAREHOUSE_MANAGER".equals(role.getAuthority()));
        if (manager) {
            return "MANAGER";
        }
        return "OPS";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String safeDisplay(String value) {
        return value == null || value.isBlank() ? "-" : value;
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
