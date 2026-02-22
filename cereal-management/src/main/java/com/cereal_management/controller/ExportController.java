package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.service.ExportFormService;

/**
 * Dieu khien form tao don xuat.
 */
@Controller
@RequestMapping("/export")
public class ExportController {

    private final ExportFormService exportFormService;

    public ExportController(ExportFormService exportFormService) {
        this.exportFormService = exportFormService;
    }

    /**
     * Mo trang tao don xuat.
     */
    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_WAREHOUSE_MANAGER','ROLE_WAREHOUSE_STAFF','ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String showExportForm(Model model) {
        populateFormData(model);
        return "export-form";
    }

    /**
     * Luu don o trang thai nhap.
     */
    @PostMapping("/draft")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_WAREHOUSE_MANAGER','ROLE_WAREHOUSE_STAFF','ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String saveDraft(
            @RequestParam("exportCode") String exportCode,
            @RequestParam("partnerId") Long partnerId,
            @RequestParam("warehouseId") Long warehouseId,
            @RequestParam("exportDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exportDate,
            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("quantities") List<Integer> quantities,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            ExportOrder order = exportFormService.createExportOrder(
                    exportCode,
                    partnerId,
                    warehouseId,
                    exportDate,
                    productIds,
                    quantities,
                    authentication.getName(),
                    false
            );
            redirectAttributes.addFlashAttribute("successMessage", "Da luu nhap: " + order.getExportCode());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/export";
    }

    /**
     * Gui don cho quan ly duyet, hoac duyet ngay neu dung role.
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_WAREHOUSE_MANAGER','ROLE_WAREHOUSE_STAFF','ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String submitForApproval(
            @RequestParam("exportCode") String exportCode,
            @RequestParam("partnerId") Long partnerId,
            @RequestParam("warehouseId") Long warehouseId,
            @RequestParam("exportDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exportDate,
            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("quantities") List<Integer> quantities,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            boolean canApproveImmediately = hasManagerRole(authentication.getAuthorities());
            ExportOrder order = exportFormService.createExportOrder(
                    exportCode,
                    partnerId,
                    warehouseId,
                    exportDate,
                    productIds,
                    quantities,
                    authentication.getName(),
                    canApproveImmediately
            );
            String msg = canApproveImmediately
                    ? "Don da duoc duyet ngay: " + order.getExportCode()
                    : "Da gui don cho quan ly duyet: " + order.getExportCode();
            redirectAttributes.addFlashAttribute("successMessage", msg);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/export";
    }

    private void populateFormData(Model model) {
        model.addAttribute("exportCode", exportFormService.generateExportCode());
        model.addAttribute("warehouses", exportFormService.getWarehouses());
        model.addAttribute("partners", exportFormService.getPartners());
        model.addAttribute("products", exportFormService.getProducts());
        model.addAttribute("defaultStatus", "DRAFT");
    }

    private boolean hasManagerRole(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream().anyMatch(auth ->
                "ROLE_ADMIN".equals(auth.getAuthority()) || "ROLE_WAREHOUSE_MANAGER".equals(auth.getAuthority()));
    }
}
