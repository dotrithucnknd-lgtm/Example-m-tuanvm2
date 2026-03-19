package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.Import;
import com.cereal_management.model.Import.ImportStatus;
import com.cereal_management.model.ImportDetail;
import com.cereal_management.model.Partner;
import com.cereal_management.model.Product;
import com.cereal_management.model.User;
import com.cereal_management.model.UserRole;
import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.RoleRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.UserRoleRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ImportService;
import com.cereal_management.service.NotificationService;
import com.cereal_management.service.PartnerBloomFilterService;
import com.cereal_management.service.TransactionAnomalyService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/import")
@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
public class ImportController {

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PartnerRepository partnerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private ImportService importService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PartnerBloomFilterService partnerBloomFilterService;

    @Autowired
    private TransactionAnomalyService transactionAnomalyService;

    @GetMapping
    public String importManagement(Authentication authentication, Model model) {
        List<Import> imports = importService.getAllImports();
        List<Import> sortedImports = imports.stream()
                .sorted(Comparator
                        .comparing(Import::getImportDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Import::getImportId, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        long createdCount = imports.stream().filter(i -> i.getStatus() == ImportStatus.CREATED).count();
        long processingCount = imports.stream()
                .filter(i -> i.getStatus() == ImportStatus.PARTNER_CONFIRMED
                        || i.getStatus() == ImportStatus.MANAGER_APPROVED
                        || i.getStatus() == ImportStatus.PROCESSING)
                .count();
        long completedCount = imports.stream().filter(i -> i.getStatus() == ImportStatus.COMPLETED).count();
        long completedTodayCount = imports.stream()
                .filter(i -> i.getStatus() == ImportStatus.COMPLETED)
                .filter(i -> LocalDate.now().equals(i.getReceiveDate()))
                .count();

        int totalQtyToday = imports.stream()
                .filter(i -> LocalDate.now().equals(i.getReceiveDate()))
                .flatMap(i -> i.getImportDetails().stream())
                .map(ImportDetail::getQuantity)
                .filter(q -> q != null && q > 0)
                .mapToInt(Integer::intValue)
                .sum();

        List<Import> createdImports = sortedImports.stream()
                .filter(i -> i.getStatus() == ImportStatus.CREATED)
                .limit(8)
                .collect(Collectors.toList());
        List<Import> processingImports = sortedImports.stream()
                .filter(i -> i.getStatus() == ImportStatus.PARTNER_CONFIRMED
                        || i.getStatus() == ImportStatus.MANAGER_APPROVED
                        || i.getStatus() == ImportStatus.PROCESSING)
                .limit(8)
                .collect(Collectors.toList());
        List<Import> completedImports = sortedImports.stream()
                .filter(i -> i.getStatus() == ImportStatus.COMPLETED)
                .limit(8)
                .collect(Collectors.toList());

        boolean isPartner = hasRole(authentication, "ROLE_PARTNER");
        boolean isManager = hasRole(authentication, "ROLE_WAREHOUSE_MANAGER");
        boolean isStaff = hasRole(authentication, "ROLE_WAREHOUSE_STAFF");

        model.addAttribute("createdCount", createdCount);
        model.addAttribute("processingCount", processingCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("completedTodayCount", completedTodayCount);
        model.addAttribute("totalQtyToday", totalQtyToday);
        model.addAttribute("createdImports", createdImports);
        model.addAttribute("processingImports", processingImports);
        model.addAttribute("completedImports", completedImports);
        model.addAttribute("isPartner", isPartner);
        model.addAttribute("isManager", isManager);
        model.addAttribute("isStaff", isStaff);
        model.addAttribute("today", LocalDate.now());
        return "import-management";
    }

    @GetMapping("/create")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String showImportForm(Model model) {
        List<Warehouse> warehouses = warehouseRepository.findAll();
        List<Product> products = productRepository.findAll();
        List<Partner> partners = getActivePartners();
        List<User> staffUsers = getWarehouseStaffUsers();

        model.addAttribute("warehouses", warehouses != null ? warehouses : new ArrayList<>());
        model.addAttribute("products", products != null ? products : new ArrayList<>());
        model.addAttribute("partners", partners);
        model.addAttribute("staffUsers", staffUsers);
        return "import-form";
    }

    @PostMapping("/save")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String saveImport(
            @RequestParam(name = "warehouseId") Long warehouseId,
            @RequestParam(name = "importDate") LocalDate importDate,
            @RequestParam(name = "partnerId") Long partnerId,
            @RequestParam(name = "zone", required = false) String zone,
            @RequestParam(name = "shelf", required = false) String shelf,
            @RequestParam(name = "position", required = false) String position,
            @RequestParam(name = "receiveDate") LocalDate receiveDate,
            @RequestParam(name = "receivedByUserId", required = false) Long receivedByUserId,
            @RequestParam(name = "description", required = false) String description,
            @RequestParam(name = "productIds", required = false) Long[] productIds,
            @RequestParam(name = "batchCodes", required = false) String[] batchCodes,
            @RequestParam(name = "quantities", required = false) Integer[] quantities,
            @RequestParam(name = "units", required = false) String[] units,
            @RequestParam(name = "manufacturingDates", required = false) String[] manufacturingDates,
            @RequestParam(name = "expiryDates", required = false) String[] expiryDates,
            @RequestParam(name = "qualities", required = false) String[] qualities,
            @RequestParam(name = "notes", required = false) String[] notes,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        try {
            if (warehouseId == null || importDate == null || partnerId == null) {
                redirectAttributes.addFlashAttribute("error", "Vui long dien day du thong tin bat buoc.");
                return "redirect:/import";
            }

            if (productIds == null || productIds.length == 0) {
                redirectAttributes.addFlashAttribute("error", "Don nhap phai co it nhat 1 san pham.");
                return "redirect:/import";
            }

            for (int i = 0; i < productIds.length; i++) {
                if (productIds[i] == null) {
                    redirectAttributes.addFlashAttribute("error", "San pham o dong " + (i + 1) + " khong hop le.");
                    return "redirect:/import";
                }
                if (quantities == null || quantities.length <= i || quantities[i] == null || quantities[i] <= 0) {
                    redirectAttributes.addFlashAttribute("error", "So luong o dong " + (i + 1) + " phai lon hon 0.");
                    return "redirect:/import";
                }
            }

            Warehouse warehouse = warehouseRepository.findById(warehouseId).orElse(null);
            if (warehouse == null) {
                redirectAttributes.addFlashAttribute("error", "Kho hang khong ton tai.");
                return "redirect:/import";
            }

            Partner partner = partnerRepository.findById(partnerId).orElse(null);
            if (partner == null) {
                redirectAttributes.addFlashAttribute("error", "Partner khong ton tai.");
                return "redirect:/import";
            }
            partnerBloomFilterService.validatePartnerName(partner.getPartnerName());

            String receiverValue = null;
            if (receivedByUserId != null) {
                User receiver = userRepository.findById(receivedByUserId).orElse(null);
                if (receiver != null) {
                    receiverValue = receiver.getUsername();
                }
            }

            Import importRecord = new Import();
            importRecord.setWarehouse(warehouse);
            importRecord.setImportDate(importDate);
            importRecord.setSupplierName(partner.getPartnerName() == null ? "" : partner.getPartnerName().trim());
            importRecord.setInvoiceNumber("TEMP");
            importRecord.setZone((zone == null || zone.isBlank()) ? "DEFAULT_ZONE" : zone.trim());
            importRecord.setShelf((shelf == null || shelf.isBlank()) ? "DEFAULT_SHELF" : shelf.trim());
            importRecord.setPosition((position == null || position.isBlank()) ? "DEFAULT_POSITION" : position.trim());
            importRecord.setReceiveDate(receiveDate);
            importRecord.setReceivedBy(receiverValue);
            importRecord.setDescription(description == null ? null : description.trim());
            importRecord.setStatus(ImportStatus.CREATED);

            Import savedImport = importService.saveImportWithDetails(
                    importRecord,
                    partner,
                    productIds,
                    batchCodes,
                    quantities,
                    units,
                    manufacturingDates,
                    expiryDates,
                    qualities,
                    notes
            );

            try {
                int totalQuantity = calculateTotalQuantity(quantities, productIds.length);
                String warning = transactionAnomalyService.buildImportWarning(totalQuantity);
                String newValue = formatImportAuditValue(
                        savedImport.getInvoiceNumber(),
                        savedImport.getSupplierName(),
                        warehouse == null ? null : warehouse.getWarehouseId(),
                        savedImport.getStatus() == null ? null : savedImport.getStatus().name(),
                        productIds.length,
                        totalQuantity,
                        null,
                        null,
                        warning
                );
                auditLogService.createForCurrentUser(
                        "CREATE",
                        "IMPORT_ORDER",
                        savedImport.getImportId(),
                        null,
                        newValue,
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
            }

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Tao don nhap thanh cong (CREATED). ID: " + savedImport.getImportId()
            );
            return "redirect:/import";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Loi khi luu don nhap: " + e.getMessage());
            return "redirect:/import";
        }
    }

    @GetMapping("/list")
    public String listImports(
            @RequestParam(name = "warehouseId", required = false) Long warehouseId,
            @RequestParam(name = "supplierName", required = false) String supplierName,
            @RequestParam(name = "invoiceNumber", required = false) String invoiceNumber,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "startDate", required = false) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) LocalDate endDate,
            Authentication authentication,
            Model model) {
        ImportStatus normalizedStatus = normalizeImportStatus(status);
        List<Import> filteredImports = importService.getAllImports().stream()
                .filter(i -> warehouseId == null
                        || (i.getWarehouse() != null && warehouseId.equals(i.getWarehouse().getWarehouseId())))
                .filter(i -> supplierName == null || supplierName.isBlank()
                        || (i.getSupplierName() != null
                                && i.getSupplierName().toLowerCase().contains(supplierName.trim().toLowerCase())))
                .filter(i -> invoiceNumber == null || invoiceNumber.isBlank()
                        || (i.getInvoiceNumber() != null
                                && i.getInvoiceNumber().toLowerCase().contains(invoiceNumber.trim().toLowerCase())))
                .filter(i -> normalizedStatus == null
                        || (i.getStatus() != null && i.getStatus() == normalizedStatus))
                .filter(i -> isInDateRange(i, startDate, endDate))
                .sorted(Comparator
                        .comparing(Import::getImportDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Import::getImportId, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        model.addAttribute("imports", filteredImports);
        model.addAttribute("warehouses", warehouseRepository.findAll());
        model.addAttribute("statuses", ImportStatus.values());
        model.addAttribute("selectedWarehouseId", warehouseId);
        model.addAttribute("supplierName", supplierName);
        model.addAttribute("invoiceNumber", invoiceNumber);
        model.addAttribute("selectedStatus", normalizedStatus == null ? status : normalizedStatus.name());
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("isManager", hasRole(authentication, "ROLE_WAREHOUSE_MANAGER"));
        model.addAttribute("isPartner", hasRole(authentication, "ROLE_PARTNER"));
        return "import-list";
    }

    @GetMapping("/{importId}/edit")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String showEditForm(@PathVariable Long importId, Model model, RedirectAttributes redirectAttributes) {
        Import importRecord = importService.getImportById(importId);
        if (importRecord == null) {
            redirectAttributes.addFlashAttribute("error", "Don nhap khong ton tai.");
            return "redirect:/import/list";
        }
        if (importRecord.getStatus() == ImportStatus.COMPLETED || importRecord.getStatus() == ImportStatus.CANCELLED) {
            redirectAttributes.addFlashAttribute("error", "Khong the sua don da COMPLETED.");
            return "redirect:/import/list";
        }

        model.addAttribute("importRecord", importRecord);
        model.addAttribute("warehouses", warehouseRepository.findAll());
        model.addAttribute("partners", getActivePartners());
        model.addAttribute("staffUsers", getWarehouseStaffUsers());
        return "import-edit";
    }

    @PostMapping("/{importId}/update")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String updateImport(
            @PathVariable Long importId,
            @RequestParam(name = "warehouseId") Long warehouseId,
            @RequestParam(name = "importDate") LocalDate importDate,
            @RequestParam(name = "partnerId") Long partnerId,
            @RequestParam(name = "receiveDate") LocalDate receiveDate,
            @RequestParam(name = "receivedByUserId", required = false) Long receivedByUserId,
            @RequestParam(name = "description", required = false) String description,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            Import existingImport = importService.getImportById(importId);
            if (existingImport == null) {
                redirectAttributes.addFlashAttribute("error", "Don nhap khong ton tai.");
                return "redirect:/import/list";
            }
            if (existingImport.getStatus() == ImportStatus.COMPLETED || existingImport.getStatus() == ImportStatus.CANCELLED) {
                redirectAttributes.addFlashAttribute("error", "Khong the sua don da COMPLETED.");
                return "redirect:/import/list";
            }

            Warehouse warehouse = warehouseRepository.findById(warehouseId).orElse(null);
            Partner partner = partnerRepository.findById(partnerId).orElse(null);
            if (warehouse == null || partner == null || importDate == null || receiveDate == null
                    ) {
                redirectAttributes.addFlashAttribute("error", "Thong tin cap nhat khong hop le.");
                return "redirect:/import/" + importId + "/edit";
            }
            partnerBloomFilterService.validatePartnerName(partner.getPartnerName());

            String receiverValue = null;
            if (receivedByUserId != null) {
                User receiver = userRepository.findById(receivedByUserId).orElse(null);
                receiverValue = receiver == null ? null : receiver.getUsername();
            }

            String oldValue = formatImportAuditValue(
                    existingImport.getInvoiceNumber(),
                    existingImport.getSupplierName(),
                    existingImport.getWarehouse() == null ? null : existingImport.getWarehouse().getWarehouseId(),
                    null,
                    null,
                    null,
                    existingImport.getImportDate(),
                    existingImport.getReceiveDate(),
                    null
            );

            existingImport.setWarehouse(warehouse);
            existingImport.setImportDate(importDate);
            existingImport.setSupplierName(partner.getPartnerName() == null ? "" : partner.getPartnerName().trim());
            existingImport.setReceiveDate(receiveDate);
            existingImport.setReceivedBy(receiverValue);
            existingImport.setDescription(description == null ? null : description.trim());

            Import updated = importService.updateImport(existingImport);
            redirectAttributes.addFlashAttribute("success", "Cap nhat don nhap thanh cong.");

            try {
                String newValue = formatImportAuditValue(
                        updated.getInvoiceNumber(),
                        updated.getSupplierName(),
                        updated.getWarehouse() == null ? null : updated.getWarehouse().getWarehouseId(),
                        null,
                        null,
                        null,
                        updated.getImportDate(),
                        updated.getReceiveDate(),
                        null
                );
                auditLogService.createForCurrentUser(
                        "UPDATE",
                        "IMPORT_ORDER",
                        importId,
                        oldValue,
                        newValue,
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
            }
            return "redirect:/import/list";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Loi khi cap nhat: " + e.getMessage());
            return "redirect:/import/" + importId + "/edit";
        }
    }

    @GetMapping("/{importId}")
    public String getImportDetails(
            @PathVariable Long importId,
            @RequestParam(defaultValue = "process") String tab,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Import importRecord = importService.getImportById(importId);
            if (importRecord == null) {
                redirectAttributes.addFlashAttribute("error", "Don nhap khong ton tai.");
                return "redirect:/import/list";
            }
            List<ImportDetail> details = importRecord.getImportDetails();
            int totalQuantity = details.stream().mapToInt(ImportDetail::getQuantity).sum();
            int passedQuantity = details.stream()
                    .filter(d -> "PASS".equalsIgnoreCase(d.getQuality()))
                    .mapToInt(ImportDetail::getQuantity)
                    .sum();
            model.addAttribute("details", details);
            model.addAttribute("totalQuantity", totalQuantity);
            model.addAttribute("passedQuantity", passedQuantity);
            model.addAttribute("failedQuantity", totalQuantity - passedQuantity);
            model.addAttribute("import", importRecord);
            model.addAttribute("tab", tab);
            boolean isPartner = hasRole(authentication, "ROLE_PARTNER");
            boolean isManager = hasRole(authentication, "ROLE_WAREHOUSE_MANAGER");
            boolean isStaff = hasRole(authentication, "ROLE_WAREHOUSE_STAFF");
            boolean partnerMatches = isPartnerAssignedToImport(authentication, importRecord);
            model.addAttribute(
                    "canPartnerSubmitExpiry",
                    importRecord.getStatus() != ImportStatus.COMPLETED
                            && importRecord.getStatus() != ImportStatus.CANCELLED
                            && isPartner
                            && partnerMatches
            );
            model.addAttribute("canManagerApprove", importRecord.getStatus() == ImportStatus.PARTNER_CONFIRMED && isManager);
            model.addAttribute("canConfirmDelivery",
                    (importRecord.getStatus() == ImportStatus.MANAGER_APPROVED || importRecord.getStatus() == ImportStatus.PROCESSING)
                            && (isManager || isStaff));
            model.addAttribute("canCancel",
                    importRecord.getStatus() != ImportStatus.COMPLETED
                            && importRecord.getStatus() != ImportStatus.CANCELLED
                            && (isManager || isStaff || (isPartner && partnerMatches)));
            return "import-detail";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Loi khi lay thong tin: " + e.getMessage());
            return "redirect:/import/list";
        }
    }
    @PostMapping("/{importId}/partner-expiry")
    @PreAuthorize("hasRole('PARTNER')")
    public String submitPartnerExpiry(
            @PathVariable Long importId,
            @RequestParam(name = "detailIds") Long[] detailIds,
            @RequestParam(name = "expiryDates") String[] expiryDates,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Import before = importService.getImportById(importId);
            if (!isPartnerAssignedToImport(getCurrentAuthentication(), before)) {
                redirectAttributes.addFlashAttribute("error", "Ban khong duoc phep cap nhat han su dung cho don nhap nay.");
                return "redirect:/import/" + importId;
            }
            Import updated = importService.submitPartnerExpiry(importId, detailIds, expiryDates);
            redirectAttributes.addFlashAttribute("success", "Doi tac da luu han su dung san pham.");
            try {
                auditLogService.createForCurrentUser(
                        "PARTNER_SUBMIT_EXPIRY",
                        "IMPORT_ORDER",
                        importId,
                        "status=" + (before == null ? null : before.getStatus()),
                        "status=" + updated.getStatus(),
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "Loi khi luu han su dung: " + ex.getMessage());
        }
        return "redirect:/import/" + importId;
    }
    @PostMapping("/{importId}/approve")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String approveImport(
            @PathVariable Long importId,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Import before = importService.getImportById(importId);
            Import updated = importService.approveImport(importId);
            redirectAttributes.addFlashAttribute("success", "Quan ly da phe duyet thong tin don nhap.");
            try {
                auditLogService.createForCurrentUser(
                        "APPROVE",
                        "IMPORT_ORDER",
                        importId,
                        "status=" + (before == null ? null : before.getStatus()),
                        "status=" + updated.getStatus(),
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "IMPORT_MANAGER_APPROVE",
                    "Quan ly phe duyet don nhap that bai (ID " + importId + "): " + ex.getMessage(),
                    "WAREHOUSE_STAFF",
                    "IMPORT_ORDER",
                    importId
            );
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "Loi khi duyet don nhap: " + ex.getMessage());
            notificationService.createJobFailureAlert(
                    "IMPORT_MANAGER_APPROVE",
                    "Quan ly phe duyet don nhap that bai (ID " + importId + "): " + ex.getMessage(),
                    "WAREHOUSE_STAFF",
                    "IMPORT_ORDER",
                    importId
            );
        }
        return "redirect:/import/" + importId;
    }
    @PostMapping("/{importId}/confirm-delivery")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String completeImport(
            @PathVariable Long importId,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Import before = importService.getImportById(importId);
            String username = authentication == null ? null : authentication.getName();
            Import updated = importService.completeImport(importId, username);
            redirectAttributes.addFlashAttribute("success", "Xac nhan hang da giao den kho va cap nhat ton kho thanh cong.");
            try {
                auditLogService.createForCurrentUser(
                        "CONFIRM_DELIVERY",
                        "IMPORT_ORDER",
                        importId,
                        "status=" + (before == null ? null : before.getStatus()),
                        "status=" + updated.getStatus(),
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "IMPORT_CONFIRM_DELIVERY",
                    "Xac nhan giao kho that bai (ID " + importId + "): " + ex.getMessage(),
                    "WAREHOUSE_STAFF",
                    "IMPORT_ORDER",
                    importId
            );
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "Loi khi hoan tat don nhap: " + ex.getMessage());
            notificationService.createJobFailureAlert(
                    "IMPORT_CONFIRM_DELIVERY",
                    "Xac nhan giao kho that bai (ID " + importId + "): " + ex.getMessage(),
                    "WAREHOUSE_STAFF",
                    "IMPORT_ORDER",
                    importId
            );
        }
        return "redirect:/import/" + importId;
    }
    @PostMapping("/{importId}/cancel")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String cancelImport(
            @PathVariable Long importId,
            @RequestParam(name = "reason", required = false) String reason,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Import before = importService.getImportById(importId);
            if (before == null) {
                redirectAttributes.addFlashAttribute("error", "Don nhap khong ton tai.");
                return "redirect:/import/list";
            }
            boolean isManager = hasRole(authentication, "ROLE_WAREHOUSE_MANAGER");
            boolean isStaff = hasRole(authentication, "ROLE_WAREHOUSE_STAFF");
            boolean isPartner = hasRole(authentication, "ROLE_PARTNER");
            if (!isManager && !isStaff) {
                if (!isPartner || !isPartnerAssignedToImport(authentication, before)) {
                    redirectAttributes.addFlashAttribute("error", "Ban khong duoc phep huy don nay.");
                    return "redirect:/import/" + importId;
                }
            }
            Import updated = importService.cancelImport(importId);
            redirectAttributes.addFlashAttribute("success", "Don nhap da chuyen sang trang thai CANCELLED.");
            try {
                auditLogService.createForCurrentUser(
                        "CANCEL",
                        "IMPORT_ORDER",
                        importId,
                        "status=" + before.getStatus(),
                        "status=" + updated.getStatus() + (reason == null || reason.isBlank() ? "" : "; reason=" + reason.trim()),
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
            }
            return "redirect:/import/" + importId;
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "Loi khi huy don: " + ex.getMessage());
            return "redirect:/import/" + importId;
        }
    }
    @PostMapping("/{importId}/delete")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String deleteImport(
            @PathVariable Long importId,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            if (!importService.importExists(importId)) {
                redirectAttributes.addFlashAttribute("error", "Don nhap khong ton tai.");
                return "redirect:/import/list";
            }

            Import existingImport = importService.getImportById(importId);
            String oldValue = null;
            if (existingImport != null) {
                oldValue = formatImportAuditValue(
                        existingImport.getInvoiceNumber(),
                        existingImport.getSupplierName(),
                        existingImport.getWarehouse() == null ? null : existingImport.getWarehouse().getWarehouseId(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                );
            }

            importService.deleteImport(importId);

            try {
                auditLogService.createForCurrentUser(
                        "DELETE",
                        "IMPORT_ORDER",
                        importId,
                        oldValue,
                        null,
                        request.getRemoteAddr()
                );
            } catch (Exception ignored) {
            }

            redirectAttributes.addFlashAttribute("success", "Xoa don nhap thanh cong.");
            return "redirect:/import/list";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Loi khi xoa: " + e.getMessage());
            return "redirect:/import/list";
        }
    }

    @GetMapping("/search/warehouse")
    public String searchByWarehouse(
            @RequestParam(name = "warehouseId") Long warehouseId,
            Authentication authentication,
            Model model) {
        return listImports(warehouseId, null, null, null, null, null, authentication, model);
    }

    @GetMapping("/search/date")
    public String searchByDateRange(
            @RequestParam(name = "startDate") LocalDate startDate,
            @RequestParam(name = "endDate") LocalDate endDate,
            Authentication authentication,
            Model model) {
        return listImports(null, null, null, null, startDate, endDate, authentication, model);
    }

    @GetMapping("/search/supplier")
    public String searchBySupplier(
            @RequestParam(name = "supplierName") String supplierName,
            Authentication authentication,
            Model model) {
        return listImports(null, supplierName, null, null, null, null, authentication, model);
    }

    private int calculateTotalQuantity(Integer[] quantities, int itemCount) {
        if (quantities == null || itemCount <= 0) {
            return 0;
        }
        int total = 0;
        int max = Math.min(quantities.length, itemCount);
        for (int i = 0; i < max; i++) {
            Integer value = quantities[i];
            if (value != null && value > 0) {
                total += value;
            }
        }
        return total;
    }

    private String formatImportAuditValue(
            String invoiceNumber,
            String supplierName,
            Long warehouseId,
            String status,
            Integer itemCount,
            Integer totalQuantity,
            LocalDate importDate,
            LocalDate receiveDate,
            String warning
    ) {
        List<String> lines = new ArrayList<>();
        lines.add("So hoa don: " + safeAuditValue(invoiceNumber));
        lines.add("Nha cung cap: " + safeAuditValue(supplierName));
        lines.add("Kho ID: " + safeAuditValue(warehouseId));

        if (status != null && !status.isBlank()) {
            lines.add("Trang thai: " + status);
        }
        if (itemCount != null) {
            lines.add("So mat hang: " + itemCount);
        }
        if (totalQuantity != null) {
            lines.add("Tong so luong: " + totalQuantity);
        }
        if (importDate != null) {
            lines.add("Ngay nhap: " + importDate);
        }
        if (receiveDate != null) {
            lines.add("Ngay nhan: " + receiveDate);
        }
        if (warning != null && !warning.isBlank()) {
            lines.add("warning=" + warning);
        }

        return String.join("\n", lines);
    }

    private String safeAuditValue(Object value) {
        return value == null ? "-" : value.toString();
    }

    private boolean isInDateRange(Import importRecord, LocalDate startDate, LocalDate endDate) {
        LocalDate importDate = importRecord == null ? null : importRecord.getImportDate();
        LocalDate receiveDate = importRecord == null ? null : importRecord.getReceiveDate();
        if (importDate == null && receiveDate == null) {
            return startDate == null && endDate == null;
        }
        return isDateWithinRange(importDate, startDate, endDate)
                || isDateWithinRange(receiveDate, startDate, endDate);
    }

    private boolean isDateWithinRange(LocalDate date, LocalDate startDate, LocalDate endDate) {
        if (date == null) {
            return false;
        }
        if (startDate != null && date.isBefore(startDate)) {
            return false;
        }
        if (endDate != null && date.isAfter(endDate)) {
            return false;
        }
        return true;
    }

    private ImportStatus normalizeImportStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return null;
        }
        String normalized = rawStatus.trim().toUpperCase();
        if ("CANCELLED".equals(normalized) || "CANCELED".equals(normalized) || "DA_HUY".equals(normalized) || "ĐÃ_HỦY".equals(normalized)) {
            return ImportStatus.CANCELLED;
        }
        if ("COMPLETED".equals(normalized) || "HOAN_THANH".equals(normalized) || "HOÀN_THÀNH".equals(normalized)) {
            return ImportStatus.COMPLETED;
        }
        if ("CREATED".equals(normalized)) {
            return ImportStatus.CREATED;
        }
        if ("PARTNER_CONFIRMED".equals(normalized)) {
            return ImportStatus.PARTNER_CONFIRMED;
        }
        if ("MANAGER_APPROVED".equals(normalized)) {
            return ImportStatus.MANAGER_APPROVED;
        }
        if ("PROCESSING".equals(normalized)) {
            return ImportStatus.PROCESSING;
        }
        try {
            return ImportStatus.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }

    private Authentication getCurrentAuthentication() {
        return org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isPartnerAssignedToImport(Authentication authentication, Import importRecord) {
        if (authentication == null || importRecord == null || importRecord.getSupplierName() == null) {
            return false;
        }
        User user = userRepository.findByUsernameIgnoreCase(authentication.getName()).orElse(null);
        if (user == null) {
            return false;
        }
        Partner partner = partnerRepository.findByPartnerName(importRecord.getSupplierName()).orElse(null);
        if (partner == null) {
            String supplierName = importRecord.getSupplierName().trim().toLowerCase();
            List<Partner> partners = partnerRepository.findByStatusIgnoreCaseOrderByPartnerNameAsc("ACTIVE");
            if (partners != null) {
                for (Partner p : partners) {
                    if (p.getPartnerName() != null && p.getPartnerName().trim().toLowerCase().equals(supplierName)) {
                        partner = p;
                        break;
                    }
                }
            }
        }
        if (partner == null) {
            return false;
        }

        if (user.getPartnerId() != null) {
            return user.getPartnerId().equals(partner.getPartnerId());
        }

        if (user.getEmail() == null || user.getEmail().isBlank() || partner.getContactInfo() == null) {
            return false;
        }
        return partner.getContactInfo().trim().equalsIgnoreCase(user.getEmail().trim());
    }

    private List<Partner> getActivePartners() {
        List<Partner> partners = partnerRepository.findByStatusIgnoreCaseOrderByPartnerNameAsc("ACTIVE");
        return partners == null ? new ArrayList<>() : partners;
    }

    private List<User> getWarehouseStaffUsers() {
        Long staffRoleId = roleRepository.findByRoleCode("WAREHOUSE_STAFF")
                .map(r -> r.getRoleId())
                .orElse(null);
        if (staffRoleId == null) {
            return new ArrayList<>();
        }

        List<UserRole> userRoles = userRoleRepository.findByRoleId(staffRoleId);
        if (userRoles == null || userRoles.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> userIds = new LinkedHashSet<>();
        for (UserRole userRole : userRoles) {
            if (userRole.getUserId() != null) {
                userIds.add(userRole.getUserId());
            }
        }

        List<User> users = userRepository.findAllById(userIds);
        users.sort(Comparator.comparing(
                u -> u.getUsername() == null ? "" : u.getUsername().toLowerCase()
        ));
        return users;
    }
}

