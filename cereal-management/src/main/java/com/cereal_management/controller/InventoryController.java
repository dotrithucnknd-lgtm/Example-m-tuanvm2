package com.cereal_management.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.dto.InventoryBatchRowView;
import com.cereal_management.dto.InventoryIssueRowView;
import com.cereal_management.dto.InventoryTransactionRowView;
import com.cereal_management.model.InventoryBatch;
import com.cereal_management.model.InventorySnapshot;
import com.cereal_management.model.InventoryTransaction;
import com.cereal_management.model.StorageLocation;
import com.cereal_management.model.User;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.InventorySnapshotRepository;
import com.cereal_management.repository.InventoryTransactionRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.StorageLocationRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.service.InventorySyncService;

/**
 * InventoryController - Xu ly trang quan ly hang ton kho.
 */
@Controller
@RequestMapping("/inventory")
<<<<<<< HEAD
@PreAuthorize("hasAnyRole('WAREHOUSE_STAFF','WAREHOUSE_MANAGER')")
=======
>>>>>>> 156609250a13a9f2dccf3f22d26f42a508af83d4
public class InventoryController {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryBatchRepository inventoryBatchRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private StorageLocationRepository storageLocationRepository;

    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;

    @Autowired
    private InventorySnapshotRepository inventorySnapshotRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InventorySyncService inventorySyncService;

    /**
     * Hien thi ton kho theo warehouse/product/batch.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String inventory(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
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
                "warehouse", "warehouseName",
                "productCode", "productCode",
                "productName", "productName",
                "importDate", "importDate",
                "expiryDate", "expiryDate",
                "quantity", "quantity"
        );
        String sortProperty = sortFieldMap.getOrDefault(sortField, "productCode");

        Sort sort = "desc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortProperty).descending()
                : Sort.by(sortProperty).ascending();

        int pageSize = 10;
        Pageable pageable = PageRequest.of(page, pageSize, sort);

        Page<InventoryBatchRowView> inventoryPage = inventoryBatchRepository.searchInventoryBatches(
                search,
                category,
                status,
                warehouseId,
                dateFrom,
                dateTo,
                pageable
        );

        model.addAttribute("categories", productRepository.findDistinctCategories());
        model.addAttribute("statuses", productRepository.findDistinctStatuses());
        model.addAttribute("warehouses", warehouseRepository.findAll());

        model.addAttribute("title", "Inventory Management Tool");
        model.addAttribute("inventoryPage", inventoryPage);
        model.addAttribute("rows", inventoryPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", inventoryPage.getTotalPages());
        model.addAttribute("pageSize", pageSize);

        model.addAttribute("search", search);
        model.addAttribute("category", category);
        model.addAttribute("status", status);
        model.addAttribute("warehouseId", warehouseId);
        model.addAttribute("dateFrom", dateFrom);
        model.addAttribute("dateTo", dateTo);
        model.addAttribute("sortField", sortKey);
        model.addAttribute("sortDir", sortDir);

        return "inventory";
    }

    /**
     * Lich su nhap xuat.
     */
    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String inventoryHistory(
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        int pageSize = 10;
        Pageable pageable = PageRequest.of(page, pageSize);
        Page<InventoryTransactionRowView> historyPage = inventoryTransactionRepository.findInventoryHistory(pageable);

        model.addAttribute("historyPage", historyPage);
        model.addAttribute("rows", historyPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", historyPage.getTotalPages());
        model.addAttribute("pageSize", pageSize);

        return "inventory-history";
    }

    /**
     * Dieu chinh ton kho theo batch (adjustment).
     */
    @PostMapping("/adjust")
    @PreAuthorize("hasRole('WAREHOUSE_STAFF')")
    public String adjustInventory(
            @RequestParam Long batchId,
            @RequestParam Integer adjustQuantity,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            Authentication authentication,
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

        if (batchId == null || adjustQuantity == null || adjustQuantity == 0) {
            redirectAttributes.addFlashAttribute("toastType", "error");
            redirectAttributes.addFlashAttribute("toastMessage", "Vui lòng nhập số lượng điều chỉnh hợp lệ.");
            return "redirect:/inventory";
        }

        InventoryBatch batch = inventoryBatchRepository.findById(batchId).orElse(null);
        if (batch == null) {
            redirectAttributes.addFlashAttribute("toastType", "error");
            redirectAttributes.addFlashAttribute("toastMessage", "Không tìm thấy batch cần điều chỉnh.");
            return "redirect:/inventory";
        }

        StorageLocation location = storageLocationRepository.findById(batch.getLocationId()).orElse(null);
        if (location == null) {
            redirectAttributes.addFlashAttribute("toastType", "error");
            redirectAttributes.addFlashAttribute("toastMessage", "Không tìm thấy vị trí lưu trữ cho batch.");
            return "redirect:/inventory";
        }

        int currentQty = batch.getQuantity() == null ? 0 : batch.getQuantity();
        int newQty = currentQty + adjustQuantity;
        if (newQty < 0) {
            redirectAttributes.addFlashAttribute("toastType", "warning");
            redirectAttributes.addFlashAttribute("toastMessage", "Không đủ tồn để điều chỉnh.");
            return "redirect:/inventory";
        }

        batch.setQuantity(newQty);
        inventoryBatchRepository.save(batch);

        Long userId = resolveUserId(authentication);
        if (userId == null) {
            redirectAttributes.addFlashAttribute("toastType", "error");
            redirectAttributes.addFlashAttribute("toastMessage", "Không xác định người thực hiện.");
            return "redirect:/inventory";
        }
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setBatchId(batch.getBatchId());
        transaction.setUserId(userId);
        transaction.setTransactionType("ADJUSTMENT");
        transaction.setQuantity(adjustQuantity);
        transaction.setTransactionDate(LocalDateTime.now());
        transaction.setNote("Inventory adjustment");
        inventoryTransactionRepository.save(transaction);

        Long productId = batch.getProductId();
        Long whId = location.getWarehouseId();
        long total = inventoryBatchRepository.sumQuantityByProductIdAndWarehouseId(productId, whId);
        InventorySnapshot snapshot = inventorySnapshotRepository
                .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(productId, whId)
                .orElseGet(() -> {
                    InventorySnapshot s = new InventorySnapshot();
                    s.setProductId(productId);
                    s.setWarehouseId(whId);
                    s.setTotalQuantity(0);
                    return s;
                });
        snapshot.setTotalQuantity((int) total);
        snapshot.setSnapshotDate(LocalDate.now());
        inventorySnapshotRepository.save(snapshot);

        String qtyLabel = adjustQuantity > 0 ? "+" + adjustQuantity : String.valueOf(adjustQuantity);
        String batchLabel = batch.getBatchCode() != null && !batch.getBatchCode().isBlank()
                ? batch.getBatchCode()
                : "#" + batch.getBatchId();
        String message = String.format(
                "Da dieu chinh %s kg cho batch %s. Lich su da duoc cap nhat.",
                qtyLabel,
                batchLabel
        );
        redirectAttributes.addFlashAttribute("toastType", "success");
        redirectAttributes.addFlashAttribute("toastMessage", message);
        return "redirect:/inventory/history";
    }

    /**
     * Dong bo snapshot ton kho theo batch.
     */
    @PostMapping("/sync")
    @PreAuthorize("hasRole('WAREHOUSE_STAFF')")
    public String syncInventorySnapshots(RedirectAttributes redirectAttributes) {
        InventorySyncService.InventorySyncResult result = inventorySyncService.syncSnapshotsFromBatches();
        String message = String.format(
                "Đã đồng bộ tồn kho: tạo mới %d, cập nhật %d, đặt về 0: %d.",
                result.created(),
                result.updated(),
                result.zeroed()
        );
        redirectAttributes.addFlashAttribute("toastType", "success");
        redirectAttributes.addFlashAttribute("toastMessage", message);
        return "redirect:/inventory";
    }

    private Long resolveUserId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return null;
        }
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        return user == null ? null : user.getUserId();
    }
}
