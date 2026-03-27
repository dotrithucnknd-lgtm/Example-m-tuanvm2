package com.cereal_management.controller;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.Partner;
import com.cereal_management.model.User;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ExportListFeatureService;
import com.cereal_management.service.ExportOrderService;
import com.cereal_management.service.NotificationService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/exports")
public class ExportListController {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final String DEFAULT_SORT = "createdDate";
    private static final String DEFAULT_SORT_DIR = "desc";

    private final ExportListFeatureService exportListFeatureService;
    private final ExportOrderService exportOrderService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final PartnerRepository partnerRepository;

    public ExportListController(
            ExportListFeatureService exportListFeatureService,
            ExportOrderService exportOrderService,
            AuditLogService auditLogService,
            NotificationService notificationService,
            UserRepository userRepository,
            PartnerRepository partnerRepository
    ) {
        this.exportListFeatureService = exportListFeatureService;
        this.exportOrderService = exportOrderService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
    }

    /**
     * Danh sach don xuat + bo loc.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ExportStatus status,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Boolean missingDoc,
            @RequestParam(required = false) Boolean overdueSla,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir,
            @RequestParam(required = false) String viewRole,
            Authentication authentication,
            Model model
    ) {
        int safePage = page == null || page < 0 ? DEFAULT_PAGE : page;
        int safeSize = size == null || size <= 0 ? DEFAULT_SIZE : size;
        String resolvedSort = resolveSortField(sortField);
        Sort.Direction direction = resolveSortDirection(sortDir);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, resolvedSort));

        Page<ExportListRowView> exportPage = exportListFeatureService.search(
                keyword,
                status,
                riskLevel,
                country,
                missingDoc,
                overdueSla,
                pageable
        );

        String resolvedViewRole = viewRole == null || viewRole.isBlank()
                ? resolveViewRole(authentication)
                : viewRole;

        model.addAttribute("exportPage", exportPage);
        model.addAttribute("rows", exportPage.getContent());
        model.addAttribute("keyword", safe(keyword));
        model.addAttribute("status", status);
        model.addAttribute("riskLevel", safe(riskLevel));
        model.addAttribute("country", safe(country));
        model.addAttribute("missingDoc", missingDoc);
        model.addAttribute("overdueSla", overdueSla);
        model.addAttribute("size", safeSize);
        model.addAttribute("sortField", resolvedSort);
        model.addAttribute("sortDir", direction == Sort.Direction.ASC ? "asc" : "desc");
        model.addAttribute("viewRole", resolvedViewRole);
        model.addAttribute("statuses", allowedStatuses());
        model.addAttribute("statusLabels", buildStatusLabels());
        model.addAttribute("assignableUsers", userRepository.findAll());
        return "export-list";
    }

    /**
     * Gui don DRAFT vao quy trinh duyet.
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
                // Khong chan luong nghiep vu neu ghi audit loi.
            }
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_SUBMIT",
                    "Gui duyet don xuat that bai (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_STAFF",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports/" + id;
    }

    /**
     * Hoan tat don xuat (tru ton kho, cap nhat trang thai).
     */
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
            redirectAttributes.addFlashAttribute("successMessage", "Don xuat da hoan tat.");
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
                // Khong chan luong nghiep vu neu ghi audit loi.
            }
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_COMPLETE",
                    "Hoan tat don xuat that bai (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_MANAGER",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports";
    }

    /**
     * Tu choi don xuat ve DRAFT hoac CANCELLED.
     */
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
            redirectAttributes.addFlashAttribute("successMessage", "Don xuat da duoc tu choi.");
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
                // Khong chan luong nghiep vu neu ghi audit loi.
            }
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_REJECT",
                    "Tu choi don xuat that bai (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_MANAGER",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports/" + id;
    }

    /**
     * Huy don xuat (khi chua hoan tat).
     */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String cancelOrder(@PathVariable Long id, Authentication authentication, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            if (!canPartnerAccess(authentication, beforeOrder)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ban khong co quyen huy don xuat nay.");
                return "redirect:/export/create";
            }
            ExportOrder updatedOrder = exportOrderService.cancelOrder(id);
            redirectAttributes.addFlashAttribute("successMessage", "Don xuat da duoc huy.");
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
                // Khong chan luong nghiep vu neu ghi audit loi.
            }
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_CANCEL",
                    "Huy don xuat that bai (ID " + id + "): " + ex.getMessage(),
                    "WAREHOUSE_MANAGER",
                    "EXPORT_ORDER",
                    id
            );
        }
        return "redirect:/exports/" + id;
    }

    /**
     * Luu bo loc danh sach theo ten view.
     */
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
            redirectAttributes.addFlashAttribute("successMessage", "Da luu bo loc.");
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

    /**
     * Thuc hien thao tac hang loat tren cac don da chon.
     */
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
                case "ASSIGN" -> {
                    affected = exportListFeatureService.bulkAssign(selectedIds, assigneeUserId);
                    redirectAttributes.addFlashAttribute("successMessage", "Da gan nguoi xu ly cho " + affected + " don.");
                }
                case "RELEASE" -> {
                    affected = exportListFeatureService.bulkRelease(selectedIds);
                    redirectAttributes.addFlashAttribute("successMessage", "Da cap nhat trang thai cho " + affected + " don.");
                }
                default -> redirectAttributes.addFlashAttribute("errorMessage", "Hanh dong khong ho tro: " + action);
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exports";
    }

    /**
     * Xuat danh sach don xuat ra CSV/XLS.
     */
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

    /**
     * Duyet don xuat (kiem tra ton, tach don neu thieu hang).
     */
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String approveOrder(@PathVariable Long id, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        try {
            ExportOrder beforeOrder = exportOrderService.findById(id);
            ExportOrder updatedOrder = exportOrderService.approveOrder(id);
            String message = updatedOrder.getStatus() == ExportStatus.PENDING_IMPORT
                    ? "Don xuat chuyen sang cho nhap hang."
                    : "Don xuat da kiem tra ton kho, chuyen sang cho xuat kho.";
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
                // Khong chan luong nghiep vu neu ghi audit loi.
            }
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_APPROVE",
                    "Duyet don xuat that bai (ID " + id + "): " + ex.getMessage(),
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

    private Sort.Direction resolveSortDirection(String sortDir) {
        if ("asc".equalsIgnoreCase(sortDir)) {
            return Sort.Direction.ASC;
        }
        if ("desc".equalsIgnoreCase(sortDir)) {
            return Sort.Direction.DESC;
        }
        return "asc".equalsIgnoreCase(DEFAULT_SORT_DIR) ? Sort.Direction.ASC : Sort.Direction.DESC;
    }

    private List<ExportDetailTimelineItem> buildTimeline(ExportOrder exportOrder) {
        List<ExportDetailTimelineItem> timeline = new java.util.ArrayList<>();

        if (exportOrder.getCreatedDate() != null) {
            timeline.add(new ExportDetailTimelineItem(
                    exportOrder.getCreatedDate(),
                    "Khoi tao don xuat",
                    "Don " + safeDisplay(exportOrder.getExportCode()) + " duoc tao boi " + safeDisplay(exportOrder.getCreatedBy())
            ));
        }

        LocalDateTime statusTime = exportOrder.getCreatedDate();
        timeline.add(new ExportDetailTimelineItem(
                statusTime,
                "Trang thai hien tai: " + statusLabel(exportOrder.getStatus()),
                "Nguoi phu trach: " + (exportOrder.getAssignedTo() == null ? "Chua phan cong" : "Da phan cong")
        ));

        timeline.sort(Comparator.comparing(
                ExportDetailTimelineItem::getTimestamp,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return timeline;
    }

    private String statusLabel(ExportStatus status) {
        if (status == null) {
            return "Khong ro";
        }
        return switch (status) {
            case DRAFT -> "Ban nhap";
            case PENDING_APPROVAL -> "Cho duyet";
            case PENDING_IMPORT -> "Cho nhap hang";
            case APPROVED, READY_TO_SHIP, IN_TRANSIT -> "Cho xuat kho";
            case COMPLETED -> "Hoan tat";
            case CANCELLED -> "Da huy";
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
                .anyMatch(role -> "ROLE_WAREHOUSE_MANAGER".equals(role.getAuthority())
                        || "WAREHOUSE_MANAGER".equals(role.getAuthority()));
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
