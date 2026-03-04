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
import com.cereal_management.repository.ImportDetailRepository;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.RoleRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.UserRoleRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ImportService;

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
    private ImportDetailRepository importDetailRepository;

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping
    public String importManagement(Authentication authentication, Model model) {
        List<Import> imports = importService.getAllImports();
        List<Import> sortedImports = imports.stream()
                .sorted(Comparator
                        .comparing(Import::getImportDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Import::getImportId, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        long createdCount = imports.stream().filter(i -> i.getStatus() == ImportStatus.CREATED).count();
        long processingCount = imports.stream().filter(i -> i.getStatus() == ImportStatus.PROCESSING).count();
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
                .filter(i -> i.getStatus() == ImportStatus.PROCESSING)
                .limit(8)
                .collect(Collectors.toList());
        List<Import> completedImports = sortedImports.stream()
                .filter(i -> i.getStatus() == ImportStatus.COMPLETED)
                .limit(8)
                .collect(Collectors.toList());

        boolean isPartner = hasRole(authentication, "ROLE_PARTNER");
        boolean isManager = hasRole(authentication, "ROLE_WAREHOUSE_MANAGER");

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
            @RequestParam(name = "invoiceNumber") String invoiceNumber,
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
            if (warehouseId == null || importDate == null || partnerId == null
                    || invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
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
            importRecord.setInvoiceNumber(invoiceNumber.trim());
            importRecord.setZone((zone == null || zone.isBlank()) ? "DEFAULT_ZONE" : zone.trim());
            importRecord.setShelf((shelf == null || shelf.isBlank()) ? "DEFAULT_SHELF" : shelf.trim());
            importRecord.setPosition((position == null || position.isBlank()) ? "DEFAULT_POSITION" : position.trim());
            importRecord.setReceiveDate(receiveDate);
            importRecord.setReceivedBy(receiverValue);
            importRecord.setDescription(description == null ? null : description.trim());
            importRecord.setStatus(ImportStatus.CREATED);

            Import savedImport = importService.saveImport(importRecord);

            for (int i = 0; i < productIds.length; i++) {
                try {
                    Product product = productRepository.findById(productIds[i]).orElse(null);
                    if (product == null) {
                        continue;
                    }
                    ImportDetail detail = new ImportDetail();
                    detail.setImportRecord(savedImport);
                    detail.setProduct(product);
                    detail.setBatchCode(getSafe(batchCodes, i));
                    detail.setQuantity(quantities[i]);
                    detail.setUnit(getSafe(units, i));

                    if (manufacturingDates != null && i < manufacturingDates.length
                            && manufacturingDates[i] != null && !manufacturingDates[i].isBlank()) {
                        detail.setManufacturingDate(LocalDate.parse(manufacturingDates[i]));
                    }
                    if (expiryDates != null && i < expiryDates.length
                            && expiryDates[i] != null && !expiryDates[i].isBlank()) {
                        detail.setExpiryDate(LocalDate.parse(expiryDates[i]));
                    }

                    detail.setQuality(getSafe(qualities, i));
                    detail.setNotes(getSafe(notes, i));
                    importDetailRepository.save(detail);
                } catch (Exception e) {
                    System.err.println("Error saving import detail " + i + ": " + e.getMessage());
                }
            }

            try {
                String newValue = String.format(
                        "invoice=%s; supplier=%s; warehouseId=%s; status=%s; itemCount=%d",
                        savedImport.getInvoiceNumber(),
                        savedImport.getSupplierName(),
                        warehouse.getWarehouseId(),
                        savedImport.getStatus(),
                        productIds.length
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
    public String listImports(Model model) {
        model.addAttribute("imports", importService.getAllImports());
        model.addAttribute("warehouses", warehouseRepository.findAll());
        return "import-list";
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
            model.addAttribute("canApprove", importRecord.getStatus() == ImportStatus.CREATED && isPartner);
            model.addAttribute("canComplete", importRecord.getStatus() == ImportStatus.PROCESSING && isManager);
            return "import-detail";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Loi khi lay thong tin: " + e.getMessage());
            return "redirect:/import/list";
        }
    }

    @PostMapping("/{importId}/approve")
    @PreAuthorize("hasRole('PARTNER')")
    public String approveImport(
            @PathVariable Long importId,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Import before = importService.getImportById(importId);
            Import updated = importService.approveImport(importId);
            redirectAttributes.addFlashAttribute("success", "Duyet don nhap thanh cong.");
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
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "Loi khi duyet don nhap: " + ex.getMessage());
        }
        return "redirect:/import/" + importId;
    }

    @PostMapping("/{importId}/complete")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String completeImport(
            @PathVariable Long importId,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            Import before = importService.getImportById(importId);
            Import updated = importService.completeImport(importId);
            redirectAttributes.addFlashAttribute("success", "Hoan tat don nhap va cap nhat ton kho thanh cong.");
            try {
                auditLogService.createForCurrentUser(
                        "COMPLETE",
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
            redirectAttributes.addFlashAttribute("error", "Loi khi hoan tat don nhap: " + ex.getMessage());
        }
        return "redirect:/import/" + importId;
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
                oldValue = String.format(
                        "invoice=%s; supplier=%s; warehouseId=%s",
                        existingImport.getInvoiceNumber(),
                        existingImport.getSupplierName(),
                        existingImport.getWarehouse() == null ? null : existingImport.getWarehouse().getWarehouseId()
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
    public String searchByWarehouse(@RequestParam(name = "warehouseId") Long warehouseId, Model model) {
        try {
            model.addAttribute("imports", importService.getImportsByWarehouse(warehouseId));
            model.addAttribute("warehouses", warehouseRepository.findAll());
            model.addAttribute("selectedWarehouseId", warehouseId);
            return "import-list";
        } catch (Exception e) {
            model.addAttribute("error", "Loi khi tim kiem: " + e.getMessage());
            return "import-list";
        }
    }

    @GetMapping("/search/date")
    public String searchByDateRange(
            @RequestParam(name = "startDate") LocalDate startDate,
            @RequestParam(name = "endDate") LocalDate endDate,
            Model model) {
        try {
            model.addAttribute("imports", importService.getImportsByDateRange(startDate, endDate));
            model.addAttribute("startDate", startDate);
            model.addAttribute("endDate", endDate);
            return "import-list";
        } catch (Exception e) {
            model.addAttribute("error", "Loi khi tim kiem: " + e.getMessage());
            return "import-list";
        }
    }

    @GetMapping("/search/supplier")
    public String searchBySupplier(@RequestParam(name = "supplierName") String supplierName, Model model) {
        try {
            model.addAttribute("imports", importService.getImportsBySupplier(supplierName));
            model.addAttribute("supplierName", supplierName);
            return "import-list";
        } catch (Exception e) {
            model.addAttribute("error", "Loi khi tim kiem: " + e.getMessage());
            return "import-list";
        }
    }

    private String getSafe(String[] arr, int index) {
        return (arr != null && arr.length > index && arr[index] != null) ? arr[index].trim() : "";
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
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
