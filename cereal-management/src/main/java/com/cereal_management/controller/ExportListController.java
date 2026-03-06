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

import com.cereal_management.dto.ExportListRowView;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportSavedView;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportSavedViewRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ExportListFeatureService;
import com.cereal_management.service.ExportOrderService;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/exports")
public class ExportListController {

    private static final String DEFAULT_SORT = "createdDate";

    private final ExportOrderService exportOrderService;
    private final ExportListFeatureService exportListFeatureService;
    private final ExportSavedViewRepository exportSavedViewRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public ExportListController(
            ExportOrderService exportOrderService,
            ExportListFeatureService exportListFeatureService,
            ExportSavedViewRepository exportSavedViewRepository,
            UserRepository userRepository,
            AuditLogService auditLogService
    ) {
        this.exportOrderService = exportOrderService;
        this.exportListFeatureService = exportListFeatureService;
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
        model.addAttribute("sortField", safeSortField);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("size", size);
        model.addAttribute("viewRole", roleForView);
        model.addAttribute("savedViews", exportListFeatureService.getSavedViews(authentication.getName(), roleForView));
        model.addAttribute("assignableUsers", userRepository.findAll());
        model.addAttribute("title", "Export List");

        return "export-list";
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String viewDetails(@PathVariable Long id, Model model) {
        ExportOrder exportOrder = exportOrderService.findById(id);
        model.addAttribute("exportOrder", exportOrder);
        model.addAttribute("detailItems", exportOrderService.findItemsByOrderId(id));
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
     * Gui don DRAFT cho quy trinh duyet.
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
                    ? "Export order approved successfully."
                    : "Export order submitted for manager approval.";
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
                // Do not block business flow when audit logging fails.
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
            redirectAttributes.addFlashAttribute("successMessage", "Export order completed successfully.");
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
                // Do not block business flow when audit logging fails.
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
            redirectAttributes.addFlashAttribute("successMessage", "Saved view created.");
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
                    redirectAttributes.addFlashAttribute("successMessage", "Assigned " + affected + " exports.");
                    break;
                case "RELEASE":
                    affected = exportListFeatureService.bulkRelease(selectedIds);
                    redirectAttributes.addFlashAttribute("successMessage", "Released " + affected + " blocked exports.");
                    break;
                case "REGENERATE_DOCS":
                    affected = exportListFeatureService.bulkRegenerateDocs(selectedIds);
                    redirectAttributes.addFlashAttribute("successMessage", "Queued doc regeneration for " + affected + " exports.");
                    break;
                default:
                    redirectAttributes.addFlashAttribute("errorMessage", "Unsupported action: " + action);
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
        String filename = "exports-" + System.currentTimeMillis() + ("xls".equals(lower) ? ".xls" : ".csv");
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
            redirectAttributes.addFlashAttribute("successMessage", "Export order approved successfully.");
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
                // Do not block business flow when audit logging fails.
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
