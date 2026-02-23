package com.cereal_management.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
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
import com.cereal_management.service.ExportOrderService;

@Controller
@RequestMapping("/exports")
public class ExportListController {

    private static final String DEFAULT_SORT = "createdDate";

    private final ExportOrderService exportOrderService;

    public ExportListController(ExportOrderService exportOrderService) {
        this.exportOrderService = exportOrderService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_WAREHOUSE_MANAGER','ADMIN','WAREHOUSE_MANAGER')")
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
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_WAREHOUSE_MANAGER','ADMIN','WAREHOUSE_MANAGER')")
    public String viewDetails(@PathVariable Long id, Model model) {
        ExportOrder exportOrder = exportOrderService.findById(id);
        model.addAttribute("exportOrder", exportOrder);
        model.addAttribute("detailItems", exportOrderService.findItemsByOrderId(id));
        model.addAttribute("canApprove", exportOrder.getStatus() == ExportStatus.DRAFT);
        model.addAttribute("canComplete", exportOrder.getStatus() == ExportStatus.APPROVED);
        model.addAttribute("isCompleted", exportOrder.getStatus() == ExportStatus.COMPLETED);
        return "export-detail";
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_WAREHOUSE_MANAGER','ADMIN','WAREHOUSE_MANAGER')")
    public String completeOrder(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            exportOrderService.completeOrder(id);
            redirectAttributes.addFlashAttribute("successMessage", "Export order completed successfully.");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exports";
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyAuthority('ROLE_WAREHOUSE_MANAGER','WAREHOUSE_MANAGER')")
    public String approveOrder(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            exportOrderService.approveOrder(id);
            redirectAttributes.addFlashAttribute("successMessage", "Export order approved successfully.");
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
}
