package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.Import;
import com.cereal_management.model.ImportDetail;
import com.cereal_management.model.InventorySnapshot;
import com.cereal_management.model.Product;
import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.ImportDetailRepository;
import com.cereal_management.repository.InventorySnapshotRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ImportService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/import")
@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
public class ImportController {

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ImportService importService;

    @Autowired
    private ImportDetailRepository importDetailRepository;

    @Autowired
    private InventorySnapshotRepository inventorySnapshotRepository;

    @Autowired
    private AuditLogService auditLogService;

    /**
     * Show import management page
     */
    @GetMapping
    public String importManagement() {
        return "import-management";
    }

    /**
     * Show import form page
     */
    @GetMapping("/create")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String showImportForm(Model model) {
        // Lấy tất cả warehouse
        List<Warehouse> warehouses = warehouseRepository.findAll();
        model.addAttribute("warehouses", warehouses != null ? warehouses : new ArrayList<Warehouse>());

        // Lấy tất cả product
        List<Product> products = productRepository.findAll();
        model.addAttribute("products", products != null ? products : new ArrayList<Product>());

        return "import-form";
    }

    /**
     * Save a new import record
     */
    @PostMapping("/save")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String saveImport(
            @RequestParam(name = "warehouseId") Long warehouseId,
            @RequestParam(name = "importDate") LocalDate importDate,
            @RequestParam(name = "supplier") String supplierName,
            @RequestParam(name = "invoiceNumber") String invoiceNumber,
            @RequestParam(name = "zone") String zone,
            @RequestParam(name = "shelf") String shelf,
            @RequestParam(name = "position") String position,
            @RequestParam(name = "receiveDate") LocalDate receiveDate,
            @RequestParam(name = "receivedBy", required = false) String receivedBy,
            @RequestParam(name = "description", required = false) String description,
            // IMPORT DETAIL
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
            // Validate inputs
            if (warehouseId == null || importDate == null || supplierName == null || supplierName.trim().isEmpty()
                    || invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Vui lòng điền tất cả các trường bắt buộc");
                return "redirect:/import";
            }

            // validate product details
            if (productIds == null || productIds.length == 0) {
                redirectAttributes.addFlashAttribute("error",
                        "Đơn nhập phải có ít nhất 1 sản phẩm");
                return "redirect:/import";
            }

            // validate each line of detail
            for (int i = 0; i < productIds.length; i++) {
                if (productIds[i] == null) {
                    redirectAttributes.addFlashAttribute("error",
                            "Sản phẩm ở dòng " + (i + 1) + " không hợp lệ");
                    return "redirect:/import";
                }
                if (quantities == null || quantities.length <= i || quantities[i] == null || quantities[i] <= 0) {
                    redirectAttributes.addFlashAttribute("error",
                            "Số lượng ở dòng " + (i + 1) + " phải lớn hơn 0");
                    return "redirect:/import";
                }
            }

            // Get warehouse
            Warehouse warehouse = warehouseRepository.findById(warehouseId).orElse(null);
            if (warehouse == null) {
                redirectAttributes.addFlashAttribute("error", "Kho hàng không tồn tại");
                return "redirect:/import";
            }

            // Create new import record
            Import importRecord = new Import();
            importRecord.setWarehouse(warehouse);
            importRecord.setImportDate(importDate);
            importRecord.setSupplierName(supplierName.trim());
            importRecord.setInvoiceNumber(invoiceNumber.trim());
            importRecord.setZone(zone != null ? zone.trim() : null);
            importRecord.setShelf(shelf != null ? shelf.trim() : null);
            importRecord.setPosition(position != null ? position.trim() : null);

            importRecord.setReceiveDate(receiveDate);
            importRecord.setReceivedBy(receivedBy != null ? receivedBy.trim() : null);
            importRecord.setDescription(description != null ? description.trim() : null);

            // Save import record
            Import savedImport = importService.saveImport(importRecord);

            // Save import details (products) + cập nhật tồn kho snapshot
            if (productIds != null && productIds.length > 0) {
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
                        detail.setQuantity(quantities[i]); // quantity đã validate trước đó
                        detail.setUnit(getSafe(units, i));

                        // Parse dates
                        if (manufacturingDates != null && i < manufacturingDates.length
                                && !manufacturingDates[i].isEmpty()) {
                            detail.setManufacturingDate(LocalDate.parse(manufacturingDates[i]));
                        }
                        if (expiryDates != null && i < expiryDates.length && !expiryDates[i].isEmpty()) {
                            detail.setExpiryDate(LocalDate.parse(expiryDates[i]));
                        }

                        detail.setQuality(getSafe(qualities, i));
                        detail.setNotes(getSafe(notes, i));

                        importDetailRepository.save(detail);

                        // Cập nhật tồn kho tổng hợp cho từng sản phẩm trong kho
                        InventorySnapshot snapshot = inventorySnapshotRepository
                                .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(
                                        product.getProductId(),
                                        warehouse.getWarehouseId())
                                .orElseGet(() -> {
                                    InventorySnapshot s = new InventorySnapshot();
                                    s.setProductId(product.getProductId());
                                    s.setWarehouseId(warehouse.getWarehouseId());
                                    s.setTotalQuantity(0);
                                    return s;
                                });

                        int currentQty = snapshot.getTotalQuantity() == null ? 0 : snapshot.getTotalQuantity();
                        snapshot.setTotalQuantity(currentQty + quantities[i]);
                        snapshot.setSnapshotDate(LocalDate.now());
                        inventorySnapshotRepository.save(snapshot);
                    } catch (Exception e) {
                        // Log error but continue saving other products
                        System.err.println("Error saving import detail " + i + ": " + e.getMessage());
                    }
                }
            }

            try {
                String newValue = String.format(
                        "invoice=%s; supplier=%s; warehouseId=%s; itemCount=%d",
                        savedImport.getInvoiceNumber(),
                        savedImport.getSupplierName(),
                        warehouse.getWarehouseId(),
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
                // Do not block business flow when audit logging fails.
            }

            redirectAttributes.addFlashAttribute("success",
                    "Tạo đơn nhập hàng thành công. ID: " + savedImport.getImportId());
            return "redirect:/import";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi lưu đơn nhập hàng: " + e.getMessage());
            return "redirect:/import";
        }
    }

    /**
     * Get list of all imports
     */
    @GetMapping("/list")
    public String listImports(Model model) {
        List<Import> imports = importService.getAllImports();
        List<Warehouse> warehouses = warehouseRepository.findAll();

        model.addAttribute("imports", imports);
        model.addAttribute("warehouses", warehouses);
        return "import-list";
    }

    /**
     * Get import details by ID
     */
    @GetMapping("/{importId}")
    public String getImportDetails(@PathVariable Long importId,
            @RequestParam(defaultValue = "process") String tab,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Import importRecord = importService.getImportById(importId);

            if (importRecord == null) {
                redirectAttributes.addFlashAttribute("error", "Đơn nhập hàng không tồn tại");
                return "redirect:/import/list";
            }
            List<ImportDetail> details = importRecord.getImportDetails();

            // Tổng số lượng
            int totalQuantity = details.stream()
                    .mapToInt(ImportDetail::getQuantity)
                    .sum();

            // Số đạt (ví dụ quality = PASS là đạt)
            int passedQuantity = details.stream()
                    .filter(d -> "PASS".equalsIgnoreCase(d.getQuality()))
                    .mapToInt(ImportDetail::getQuantity)
                    .sum();

            // Không đạt
            int failedQuantity = totalQuantity - passedQuantity;

            model.addAttribute("details", details);
            model.addAttribute("totalQuantity", totalQuantity);
            model.addAttribute("passedQuantity", passedQuantity);
            model.addAttribute("failedQuantity", failedQuantity);
            model.addAttribute("import", importRecord);
            model.addAttribute("tab", tab);

            return "import-detail";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi lấy thông tin: " + e.getMessage());
            return "redirect:/import/list";
        }
    }

    /**
     * Delete import by ID
     */
    @PostMapping("/{importId}/delete")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String deleteImport(
            @PathVariable Long importId,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            if (!importService.importExists(importId)) {
                redirectAttributes.addFlashAttribute("error", "Đơn nhập hàng không tồn tại");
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
                // Do not block business flow when audit logging fails.
            }

            redirectAttributes.addFlashAttribute("success", "Xóa đơn nhập hàng thành công");
            return "redirect:/import/list";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Lỗi khi xóa: " + e.getMessage());
            return "redirect:/import/list";
        }
    }

    /**
     * Search imports by warehouse
     */
    @GetMapping("/search/warehouse")
    public String searchByWarehouse(@RequestParam(name = "warehouseId") Long warehouseId, Model model) {
        try {
            List<Import> imports = importService.getImportsByWarehouse(warehouseId);
            List<Warehouse> warehouses = warehouseRepository.findAll();

            model.addAttribute("imports", imports);
            model.addAttribute("warehouses", warehouses);
            model.addAttribute("selectedWarehouseId", warehouseId);
            return "import-list";
        } catch (Exception e) {
            model.addAttribute("error", "Lỗi khi tìm kiếm: " + e.getMessage());
            return "import-list";
        }
    }

    /**
     * Search imports by date range
     */
    @GetMapping("/search/date")
    public String searchByDateRange(
            @RequestParam(name = "startDate") LocalDate startDate,
            @RequestParam(name = "endDate") LocalDate endDate,
            Model model) {
        try {
            List<Import> imports = importService.getImportsByDateRange(startDate, endDate);

            model.addAttribute("imports", imports);
            model.addAttribute("startDate", startDate);
            model.addAttribute("endDate", endDate);
            return "import-list";
        } catch (Exception e) {
            model.addAttribute("error", "Lỗi khi tìm kiếm: " + e.getMessage());
            return "import-list";
        }
    }

    /**
     * Search imports by supplier
     */
    @GetMapping("/search/supplier")
    public String searchBySupplier(@RequestParam(name = "supplierName") String supplierName, Model model) {
        try {
            List<Import> imports = importService.getImportsBySupplier(supplierName);

            model.addAttribute("imports", imports);
            model.addAttribute("supplierName", supplierName);
            return "import-list";
        } catch (Exception e) {
            model.addAttribute("error", "Lỗi khi tìm kiếm: " + e.getMessage());
            return "import-list";
        }
    }

    // check String length safe for batch, unit and notes
    private String getSafe(String[] arr, int index) {
        return (arr != null && arr.length > index && arr[index] != null) ? arr[index].trim() : "";
    }
}
