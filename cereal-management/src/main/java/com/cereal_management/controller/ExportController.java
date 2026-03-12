package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ExportFormService;
import com.cereal_management.service.TransactionAnomalyService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Dieu khien form tao don xuat.
 */
@Controller
@RequestMapping("/export")
public class ExportController {

    private final ExportFormService exportFormService;
    private final AuditLogService auditLogService;
    private final TransactionAnomalyService transactionAnomalyService;

    public ExportController(
            ExportFormService exportFormService,
            AuditLogService auditLogService,
            TransactionAnomalyService transactionAnomalyService
    ) {
        this.exportFormService = exportFormService;
        this.auditLogService = auditLogService;
        this.transactionAnomalyService = transactionAnomalyService;
    }

    /**
     * Mo trang quan ly don xuat.
     */
    @GetMapping
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String exportManagement() {
        return "export-management";
    }

    /**
     * Mo trang tao don xuat.
     */
    @GetMapping("/create")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String showExportForm(Model model) {
        populateFormData(model);
        return "export-form";
    }

    /**
     * Luu don o trang thai nhap.
     */
    @PostMapping("/draft")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String saveDraft(
            @RequestParam("exportCode") String exportCode,
            @RequestParam("partnerId") Long partnerId,
            @RequestParam("warehouseId") Long warehouseId,
            @RequestParam("exportDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exportDate,
            @RequestParam(value = "destinationCountry", required = false) String destinationCountry,
            @RequestParam(value = "transportMode", required = false) String transportMode,
            @RequestParam(value = "incoterm", required = false) String incoterm,
            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("quantities") List<Integer> quantities,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ExportOrder order = exportFormService.createExportOrder(
                    exportCode,
                    partnerId,
                    warehouseId,
                    exportDate,
                    destinationCountry,
                    transportMode,
                    incoterm,
                    productIds,
                    quantities,
                    authentication.getName()
            );
            try {
                int totalQuantity = quantities.stream()
                        .filter(q -> q != null && q > 0)
                        .mapToInt(Integer::intValue)
                        .sum();
                String warning = transactionAnomalyService.buildExportWarning(totalQuantity);
                String newValue = String.format(
                        "exportCode=%s; status=%s; partnerId=%s; warehouseId=%s; itemCount=%d; totalQuantity=%d%s",
                        order.getExportCode(),
                        order.getStatus(),
                        partnerId,
                        warehouseId,
                        productIds.size(),
                        totalQuantity,
                        warning == null ? "" : "; warning=" + warning
                );
                auditLogService.createForCurrentUser(
                        "CREATE",
                        "EXPORT_ORDER",
                        order.getId(),
                        null,
                        newValue,
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
                // Do not block business flow when audit logging fails.
            }
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu bản nháp: " + order.getExportCode());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/export";
    }

    /**
     * Gui don cho quan ly duyet.
     */
    @PostMapping("/submit")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String submitForApproval(
            @RequestParam("exportCode") String exportCode,
            @RequestParam("partnerId") Long partnerId,
            @RequestParam("warehouseId") Long warehouseId,
            @RequestParam("exportDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exportDate,
            @RequestParam(value = "destinationCountry", required = false) String destinationCountry,
            @RequestParam(value = "transportMode", required = false) String transportMode,
            @RequestParam(value = "incoterm", required = false) String incoterm,
            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("quantities") List<Integer> quantities,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            ExportOrder order = exportFormService.createExportOrder(
                    exportCode,
                    partnerId,
                    warehouseId,
                    exportDate,
                    destinationCountry,
                    transportMode,
                    incoterm,
                    productIds,
                    quantities,
                    authentication.getName()
            );
            try {
                int totalQuantity = quantities.stream()
                        .filter(q -> q != null && q > 0)
                        .mapToInt(Integer::intValue)
                        .sum();
                String warning = transactionAnomalyService.buildExportWarning(totalQuantity);
                String newValue = String.format(
                        "exportCode=%s; status=%s; partnerId=%s; warehouseId=%s; itemCount=%d; totalQuantity=%d%s",
                        order.getExportCode(),
                        order.getStatus(),
                        partnerId,
                        warehouseId,
                        productIds.size(),
                        totalQuantity,
                        warning == null ? "" : "; warning=" + warning
                );
                auditLogService.createForCurrentUser(
                        "SUBMIT_APPROVAL",
                        "EXPORT_ORDER",
                        order.getId(),
                        null,
                        newValue,
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
                // Do not block business flow when audit logging fails.
            }
            String msg = "Đã gửi duyệt: " + order.getExportCode();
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
        model.addAttribute("defaultStatus", "Bản nháp (DRAFT)");
        model.addAttribute("destinationCountries", List.of("VN", "US", "JP", "KR", "DE", "GB", "AU"));
        model.addAttribute("transportModes", List.of("ROAD", "SEA", "AIR", "RAIL"));
        model.addAttribute("incoterms", List.of("EXW", "FCA", "FOB", "CIF", "CIP", "DAP", "DDP"));
        model.addAttribute("cargoTypes", List.of("GRAIN", "FOOD", "AGRI_RAW", "PROCESSED"));
    }
}
