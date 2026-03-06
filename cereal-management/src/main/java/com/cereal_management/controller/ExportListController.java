package com.cereal_management.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ExportOrderService;

import java.util.Collection;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/exports")
public class ExportListController {

    private static final String DEFAULT_SORT = "createdDate";

    private final ExportOrderService exportOrderService;
    private final AuditLogService auditLogService;

    public ExportListController(ExportOrderService exportOrderService, AuditLogService auditLogService) {
        this.exportOrderService = exportOrderService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String listExports(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ExportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = DEFAULT_SORT) String sortField,
            @RequestParam(defaultValue = "desc") String sortDir,
            Model model
    ) {
        String safeSortField = resolveSortField(sortField);
        Sort sort = "asc".equalsIgnoreCase(sortDir)
                ? Sort.by(safeSortField).ascending()
                : Sort.by(safeSortField).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<ExportOrder> exportPage = exportOrderService.findExportOrders(keyword, status, pageable);

        model.addAttribute("exportPage", exportPage);
        model.addAttribute("exports", exportPage.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("statuses", ExportStatus.values());
        model.addAttribute("sortField", safeSortField);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("size", size);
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
}
