package com.cereal_management.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.dto.InventoryImportRowView;
import com.cereal_management.dto.InventoryOverviewRowView;
import com.cereal_management.dto.ProductLastExportView;
import com.cereal_management.dto.ProductQuantityView;
import com.cereal_management.model.InventoryDamage;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.ImportDetailRepository;
import com.cereal_management.repository.InventoryDamageRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.WarehouseRepository;

/**
 * InventoryController - Xử lý trang quản lý hàng tồn kho
 */
@Controller
@RequestMapping("/inventory")
@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
public class InventoryController {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ImportDetailRepository importDetailRepository;

    @Autowired
    private ExportOrderItemRepository exportOrderItemRepository;

    @Autowired
    private InventoryDamageRepository inventoryDamageRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    /**
     * Hiển thị trang quản lý hàng tồn kho với tìm kiếm / lọc / sắp xếp phía backend
     */
    @GetMapping
    public String inventory(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String supplierName,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "productCode") String sortField,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        String sortKey = sortField;
        Map<String, String> sortFieldMap = Map.of(
                "productCode", "product.productCode",
                "productName", "product.productName",
                "importDate", "importRecord.importDate"
        );
        String sortProperty = sortFieldMap.getOrDefault(sortField, "product.productCode");

        Sort sort = Sort.by(sortProperty);
        if ("desc".equalsIgnoreCase(sortDir)) {
            sort = sort.descending();
        } else {
            sort = sort.ascending();
        }

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<InventoryImportRowView> importPage = importDetailRepository.searchInventoryImportOverview(
                search,
                category,
                status,
                supplierName,
                warehouseId,
                dateFrom,
                dateTo,
                pageable
        );

        List<Long> productIds = importPage.getContent().stream()
                .map(InventoryImportRowView::getProductId)
                .toList();

        Map<Long, Long> exportTotals = loadExportTotals(productIds, warehouseId);
        Map<Long, Long> damageTotals = loadDamageTotals(productIds, warehouseId);
        Map<Long, LocalDateTime> lastExportTimes = loadLastExportTimes(productIds, warehouseId);

        List<InventoryOverviewRowView> rows = importPage.getContent().stream()
                .map(row -> {
                    long imported = row.getTotalImported() == null ? 0L : row.getTotalImported();
                    long damaged = damageTotals.getOrDefault(row.getProductId(), 0L);
                    long customer = exportTotals.getOrDefault(row.getProductId(), 0L);
                    long stock = imported - damaged - customer;
                    if (stock < 0) {
                        stock = 0;
                    }

                    String alertMessage = buildAlertMessage(
                            stock,
                            row.getNearestExpiryDate(),
                            lastExportTimes.get(row.getProductId())
                    );

                    return new InventoryOverviewRowView(
                            row.getProductId(),
                            row.getProductCode(),
                            row.getProductName(),
                            imported,
                            damaged,
                            customer,
                            stock,
                            row.getLatestImportDate(),
                            row.getNearestExpiryDate(),
                            alertMessage
                    );
                })
                .toList();

        model.addAttribute("categories", productRepository.findDistinctCategories());
        model.addAttribute("statuses", productRepository.findDistinctStatuses());
        model.addAttribute("warehouses", warehouseRepository.findAll());

        model.addAttribute("title", "Inventory Management Tool");
        model.addAttribute("products", rows);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", importPage.getTotalPages());
        model.addAttribute("pageSize", size);

        model.addAttribute("search", search);
        model.addAttribute("category", category);
        model.addAttribute("status", status);
        model.addAttribute("supplierName", supplierName);
        model.addAttribute("warehouseId", warehouseId);
        model.addAttribute("dateFrom", dateFrom);
        model.addAttribute("dateTo", dateTo);
        model.addAttribute("sortField", sortKey);
        model.addAttribute("sortDir", sortDir);

        return "inventory";
    }

    @PostMapping("/damage")
    public String updateDamage(
            @RequestParam Long productId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(defaultValue = "0") Long damagedQuantity,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String supplierName,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            RedirectAttributes redirectAttributes
    ) {
        if (search != null) {
            redirectAttributes.addAttribute("search", search);
        }
        if (category != null) {
            redirectAttributes.addAttribute("category", category);
        }
        if (status != null) {
            redirectAttributes.addAttribute("status", status);
        }
        if (supplierName != null) {
            redirectAttributes.addAttribute("supplierName", supplierName);
        }
        if (warehouseId != null) {
            redirectAttributes.addAttribute("warehouseId", warehouseId);
        }
        if (dateFrom != null) {
            redirectAttributes.addAttribute("dateFrom", dateFrom);
        }
        if (dateTo != null) {
            redirectAttributes.addAttribute("dateTo", dateTo);
        }
        if (sortField != null) {
            redirectAttributes.addAttribute("sortField", sortField);
        }
        if (sortDir != null) {
            redirectAttributes.addAttribute("sortDir", sortDir);
        }
        if (page != null) {
            redirectAttributes.addAttribute("page", page);
        }
        if (size != null) {
            redirectAttributes.addAttribute("size", size);
        }

        if (warehouseId == null) {
            redirectAttributes.addFlashAttribute("toastType", "error");
            redirectAttributes.addFlashAttribute("toastMessage", "Vui lòng chọn kho để cập nhật số lượng hỏng.");
            return "redirect:/inventory";
        }

        long safeDamaged = Math.max(0L, damagedQuantity);
        long importedTotal = importDetailRepository.findTotalImportedByProductIdAndWarehouseId(productId, warehouseId);
        Long exportedTotalValue = exportOrderItemRepository.findExportedTotalByProductIdAndWarehouseId(productId, warehouseId);
        long exportedTotal = exportedTotalValue == null ? 0L : exportedTotalValue;
        long maxDamaged = Math.max(0L, importedTotal - exportedTotal);

        if (safeDamaged > maxDamaged) {
            safeDamaged = maxDamaged;
            redirectAttributes.addFlashAttribute("toastType", "warning");
            redirectAttributes.addFlashAttribute(
                    "toastMessage",
                    "Số hỏng vượt quá tồn khả dụng. Đã tự điều chỉnh về " + maxDamaged + " kg."
            );
        } else {
            redirectAttributes.addFlashAttribute("toastType", "success");
            redirectAttributes.addFlashAttribute("toastMessage", "Lưu hỏng thành công.");
        }

        InventoryDamage damage = inventoryDamageRepository
                .findByProductIdAndWarehouseId(productId, warehouseId)
                .orElseGet(() -> {
                    InventoryDamage created = new InventoryDamage();
                    created.setProductId(productId);
                    created.setWarehouseId(warehouseId);
                    return created;
                });

        damage.setDamagedQuantity(safeDamaged);
        damage.setUpdatedAt(LocalDateTime.now());
        inventoryDamageRepository.save(damage);

        return "redirect:/inventory";
    }

    private Map<Long, Long> loadExportTotals(List<Long> productIds, Long warehouseId) {
        if (productIds == null || productIds.isEmpty()) {
            return new HashMap<>();
        }
        List<ProductQuantityView> rows = exportOrderItemRepository.findExportedTotalsByProductIds(productIds, warehouseId);
        return rows.stream()
                .collect(Collectors.toMap(ProductQuantityView::getProductId, ProductQuantityView::getTotalQuantity));
    }

    private Map<Long, Long> loadDamageTotals(List<Long> productIds, Long warehouseId) {
        if (productIds == null || productIds.isEmpty()) {
            return new HashMap<>();
        }
        if (warehouseId == null) {
            return new HashMap<>();
        }
        return inventoryDamageRepository.findByProductIdInAndWarehouseId(productIds, warehouseId).stream()
                .collect(Collectors.toMap(InventoryDamage::getProductId, d -> {
                    Long qty = d.getDamagedQuantity();
                    return qty == null ? 0L : qty;
                }));
    }

    private Map<Long, LocalDateTime> loadLastExportTimes(List<Long> productIds, Long warehouseId) {
        if (productIds == null || productIds.isEmpty()) {
            return new HashMap<>();
        }
        List<ProductLastExportView> rows = exportOrderItemRepository.findLatestExportByProductIds(productIds, warehouseId);
        return rows.stream()
                .collect(Collectors.toMap(ProductLastExportView::getProductId, ProductLastExportView::getLastExportedAt));
    }

    private String buildAlertMessage(long stock, LocalDate expiryDate, LocalDateTime lastExportedAt) {
        LocalDate today = LocalDate.now();
        boolean expired = expiryDate != null && expiryDate.isBefore(today);
        boolean outOfStock = stock <= 0;
        boolean slowMoving = false;
        if (lastExportedAt == null) {
            slowMoving = true;
        } else {
            slowMoving = lastExportedAt.toLocalDate().isBefore(today.minusDays(30));
        }

        StringBuilder builder = new StringBuilder();
        if (expired) {
            builder.append("Hết hạn");
        }
        if (outOfStock) {
            if (!builder.isEmpty()) {
                builder.append(" | ");
            }
            builder.append("Hết hàng");
        }
        if (slowMoving) {
            if (!builder.isEmpty()) {
                builder.append(" | ");
            }
            builder.append("Chậm luân chuyển");
        }

        return builder.isEmpty() ? "-" : builder.toString();
    }
}
