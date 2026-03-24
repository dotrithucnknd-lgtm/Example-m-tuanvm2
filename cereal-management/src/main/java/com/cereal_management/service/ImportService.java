package com.cereal_management.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportOrderItem;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.Import;
import com.cereal_management.model.Import.ImportStatus;
import com.cereal_management.model.ImportDetail;
import com.cereal_management.model.InventoryBatch;
import com.cereal_management.model.InventorySnapshot;
import com.cereal_management.model.InventoryTransaction;
import com.cereal_management.model.Partner;
import com.cereal_management.model.Product;
import com.cereal_management.model.StorageLocation;
import com.cereal_management.model.User;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.ImportDetailRepository;
import com.cereal_management.repository.ImportRepository;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.InventorySnapshotRepository;
import com.cereal_management.repository.InventoryTransactionRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.StorageLocationRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.SettingService;
import com.cereal_management.service.UnitConversion;

@Service
public class ImportService {
    
    @Autowired
    private ImportRepository importRepository;

    @Autowired
    private ExportOrderRepository exportOrderRepository;

    @Autowired
    private ExportOrderItemRepository exportOrderItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ImportDetailRepository importDetailRepository;

    @Autowired
    private InventoryBatchRepository inventoryBatchRepository;

    @Autowired
    private StorageLocationRepository storageLocationRepository;

    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;

    @Autowired
    private InventorySnapshotRepository inventorySnapshotRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SettingService settingService;

    @Autowired
    private InventoryReservationService inventoryReservationService;
    
    /**
     * Save a new import record
     */
    public Import saveImport(Import importRecord) {
        if (importRecord == null) {
            throw new IllegalArgumentException("Import record cannot be null");
        }
        return importRepository.save(importRecord);
    }

    @Transactional
    public Import saveImportWithDetails(
            Import importRecord,
            Partner partner,
            Long[] productIds,
            String[] batchCodes,
            Integer[] quantities,
            String[] units,
            String[] manufacturingDates,
            String[] expiryDates,
            String[] qualities,
            String[] notes) {
        if (importRecord == null) {
            throw new IllegalArgumentException("Import record cannot be null");
        }

        Import savedImport = importRepository.save(importRecord);
        int totalQuantity = sumQuantities(quantities);
        String generatedInvoiceNumber = buildImportInvoiceNumber(partner, totalQuantity, savedImport.getImportId());
        savedImport.setInvoiceNumber(generatedInvoiceNumber);
        savedImport = importRepository.save(savedImport);

        if (productIds == null) {
            return savedImport;
        }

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
                throw new IllegalStateException("Error saving import detail " + i + ": " + e.getMessage(), e);
            }
        }

        return savedImport;
    }
    
    /**
     * Update an existing import record
     */
    public Import updateImport(Import importRecord) {
        if (importRecord == null || importRecord.getImportId() == null) {
            throw new IllegalArgumentException("Import record and ID cannot be null");
        }
        if (!importRepository.existsById(importRecord.getImportId())) {
            throw new IllegalArgumentException("Import record with ID " + importRecord.getImportId() + " not found");
        }
        return importRepository.save(importRecord);
    }
    
    /**
     * Get import by ID
     */
    public Import getImportById(Long importId) {
        if (importId == null) {
            throw new IllegalArgumentException("Import ID cannot be null");
        }
        return importRepository.findByIdWithDetails(importId).orElse(null);     
    }

    @Transactional
    public Import submitPartnerExpiry(Long importId, Long[] detailIds, String[] expiryDates) {
        Import importRecord = importRepository.findByIdWithDetails(importId)
                .orElseThrow(() -> new IllegalArgumentException("Import record not found: " + importId));

        if (importRecord.getStatus() == ImportStatus.COMPLETED || importRecord.getStatus() == ImportStatus.CANCELLED) {
            throw new IllegalStateException("This import order cannot be updated.");
        }
        if (importRecord.getStatus() == ImportStatus.COMPLETED
                || importRecord.getStatus() == ImportStatus.CANCELLED) {
            throw new IllegalStateException("Completed or cancelled import orders cannot be updated.");
        }

        List<ImportDetail> details = importRecord.getImportDetails();
        if (details == null || details.isEmpty()) {
            throw new IllegalStateException("Import order has no items.");
        }
        if (detailIds == null || expiryDates == null || detailIds.length != expiryDates.length) {
            throw new IllegalArgumentException("Invalid expiry date payload.");
        }

        Map<Long, String> expiryByDetailId = new HashMap<>();
        for (int i = 0; i < detailIds.length; i++) {
            Long detailId = detailIds[i];
            if (detailId == null) {
                continue;
            }
            expiryByDetailId.put(detailId, expiryDates[i]);
        }

        for (ImportDetail detail : details) {
            if (detail.getImportDetailId() == null) {
                continue;
            }
            String rawExpiry = expiryByDetailId.get(detail.getImportDetailId());
            if (rawExpiry == null || rawExpiry.isBlank()) {
                throw new IllegalStateException("Expiry date is required for all import items.");
            }
            LocalDate expiry = LocalDate.parse(rawExpiry);
            if (detail.getManufacturingDate() != null && expiry.isBefore(detail.getManufacturingDate())) {
                throw new IllegalStateException("Expiry date cannot be earlier than manufacturing date.");
            }
            detail.setExpiryDate(expiry);
        }

        importDetailRepository.saveAll(details);
        if (importRecord.getStatus() == ImportStatus.CREATED) {
            importRecord.setStatus(ImportStatus.PARTNER_CONFIRMED);
        }
        return importRepository.save(importRecord);
    }

    @Transactional
    public Import approveImport(Long importId) {
        Import importRecord = importRepository.findById(importId)
                .orElseThrow(() -> new IllegalArgumentException("Import record not found: " + importId));

        if (importRecord.getStatus() == ImportStatus.COMPLETED || importRecord.getStatus() == ImportStatus.CANCELLED) {
            throw new IllegalStateException("This import order cannot be approved.");
        }
        if (importRecord.getStatus() != ImportStatus.PARTNER_CONFIRMED
                && importRecord.getStatus() != ImportStatus.PROCESSING) {
            throw new IllegalStateException("Only PARTNER_CONFIRMED import orders can be approved.");
        }

        importRecord.setStatus(ImportStatus.MANAGER_APPROVED);
        return importRepository.save(importRecord);
    }

    @Transactional
    public Import completeImport(Long importId, String completedBy) {
        Import importRecord = importRepository.findByIdWithDetails(importId)
                .orElseThrow(() -> new IllegalArgumentException("Import record not found: " + importId));

        if (importRecord.getStatus() == ImportStatus.COMPLETED || importRecord.getStatus() == ImportStatus.CANCELLED) {
            throw new IllegalStateException("This import order cannot be completed.");
        }
        if (importRecord.getStatus() != ImportStatus.MANAGER_APPROVED
                && importRecord.getStatus() != ImportStatus.PROCESSING) {
            throw new IllegalStateException("Only MANAGER_APPROVED import orders can be completed.");
        }

        if (importRecord.getWarehouse() == null || importRecord.getWarehouse().getWarehouseId() == null) {
            throw new IllegalStateException("Warehouse is required to complete import.");
        }

        List<ImportDetail> details = importRecord.getImportDetails();
        if (details == null || details.isEmpty()) {
            throw new IllegalStateException("Import order has no items.");
        }

        Long warehouseId = importRecord.getWarehouse().getWarehouseId();
        StorageLocation location = storageLocationRepository.findFirstEmptyLeafLocation(warehouseId)
                .orElseThrow(() -> new IllegalStateException("Kho kh??ng c??n v??? tr?? tr???ng ph?? h???p. Vui l??ng th??m v??? tr?? l??u tr???."));
        Long userId = resolveUserId(completedBy);

        List<Long> touchedProducts = new java.util.ArrayList<>();
        for (ImportDetail detail : details) {
            if (detail.getProduct() == null || detail.getProduct().getProductId() == null) {
                continue;
            }
            int qty = detail.getQuantity() == null ? 0 : detail.getQuantity();
            if (qty <= 0) {
                continue;
            }

            Long productId = detail.getProduct().getProductId();
            int normalizedQty = UnitConversion.toKg(qty, detail.getUnit());
            if (normalizedQty <= 0) {
                continue;
            }

            InventoryBatch batch = new InventoryBatch();
            batch.setProductId(productId);
            batch.setLocationId(location.getLocationId());
            batch.setImportDetailId(detail.getImportDetailId());
            batch.setBatchCode(detail.getBatchCode());
            batch.setQuantity(normalizedQty);
            batch.setReservedQuantity(0);
            LocalDate baseDate = importRecord.getReceiveDate() == null ? importRecord.getImportDate() : importRecord.getReceiveDate();
            batch.setImportDate(baseDate);
            batch.setExpiryDate(detail.getExpiryDate());
            batch.setStatus("AVAILABLE");
            inventoryBatchRepository.save(batch);

            InventoryTransaction transaction = new InventoryTransaction();
            transaction.setBatchId(batch.getBatchId());
            transaction.setUserId(userId);
            transaction.setTransactionType("IMPORT");
            transaction.setQuantity(normalizedQty);
            transaction.setTransactionDate(java.time.LocalDateTime.now());
            transaction.setNote("Import order " + importRecord.getImportId());
            inventoryTransactionRepository.save(transaction);

            touchedProducts.add(productId);
        }

        for (Long productId : touchedProducts.stream().distinct().toList()) {
            long total = inventoryBatchRepository.sumQuantityByProductIdAndWarehouseId(productId, warehouseId);
            InventorySnapshot snapshot = inventorySnapshotRepository
                    .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(productId, warehouseId)
                    .orElseGet(() -> {
                        InventorySnapshot s = new InventorySnapshot();
                        s.setProductId(productId);
                        s.setWarehouseId(warehouseId);
                        return s;
                    });

            String maxKey = "inventory.max.threshold." + productId;
            settingService.getActiveIntValue(maxKey).ifPresent(maxAllowed -> {
                if (total > maxAllowed) {
                    throw new IllegalStateException(
                            "Import blocked: product " + productId + " exceeds max threshold (" + maxAllowed + ")."
                    );
                }
            });
            snapshot.setTotalQuantity((int) total);
            snapshot.setSnapshotDate(LocalDate.now());
            inventorySnapshotRepository.save(snapshot);
        }

        importRecord.setStatus(ImportStatus.COMPLETED);
        return importRepository.save(importRecord);
    }

    public void resolvePendingExportsAfterImport(Long warehouseId) {
        try {
            resolvePendingExports(warehouseId);
        } catch (Exception ignored) {
            // Do not block import completion if export reservation still cannot be satisfied.
        }
    }

    @Transactional
    public Import cancelImport(Long importId) {
        Import importRecord = importRepository.findById(importId)
                .orElseThrow(() -> new IllegalArgumentException("Import record not found: " + importId));
        if (importRecord.getStatus() == ImportStatus.COMPLETED) {
            throw new IllegalStateException("Completed import orders cannot be cancelled.");
        }
        if (importRecord.getStatus() == ImportStatus.CANCELLED) {
            return importRecord;
        }
        importRecord.setStatus(ImportStatus.CANCELLED);
        return importRepository.save(importRecord);
    }

    private void resolvePendingExports(Long warehouseId) {
        if (warehouseId == null) {
            return;
        }
        List<ExportOrder> pendingOrders = exportOrderRepository.findByStatusAndWarehouseId(ExportStatus.PENDING_IMPORT, warehouseId);
        if (pendingOrders == null || pendingOrders.isEmpty()) {
            return;
        }
        for (ExportOrder order : pendingOrders) {
            try {
                List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(order.getId());
                if (items == null || items.isEmpty()) {
                    continue;
                }
                inventoryReservationService.reserveForOrder(order, items, warehouseId);
                order.setStatus(ExportStatus.APPROVED);
                exportOrderRepository.save(order);
            } catch (Exception ignored) {
                // Do not block import completion if export reservation still cannot be satisfied.
            }
        }
    }

    private Long resolveUserId(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("Không xác định người thực hiện.");
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy người dùng: " + username));
        return user.getUserId();
    }
    
    /**
     * Get all imports
     */
    public List<Import> getAllImports() {
        return importRepository.findAll();
    }
    
    /**
     * Get imports by warehouse ID
     */
    public List<Import> getImportsByWarehouse(Long warehouseId) {
        if (warehouseId == null) {
            throw new IllegalArgumentException("Warehouse ID cannot be null");
        }
        return importRepository.findByWarehouse_WarehouseId(warehouseId);
    }
    
    /**
     * Get imports within a date range
     */
    public List<Import> getImportsByDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start and end dates cannot be null");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before end date");
        }
        return importRepository.findByImportDateBetween(startDate, endDate);
    }
    
    /**
     * Get imports by supplier name
     */
    public List<Import> getImportsBySupplier(String supplierName) {
        if (supplierName == null || supplierName.trim().isEmpty()) {
            throw new IllegalArgumentException("Supplier name cannot be empty");
        }
        return importRepository.findBySupplierNameContainingIgnoreCase(supplierName);
    }
    
    /**
     * Get import by invoice number
     */
    public Import getImportByInvoiceNumber(String invoiceNumber) {
        if (invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Invoice number cannot be empty");
        }
        return importRepository.findByInvoiceNumber(invoiceNumber);
    }
    
    /**
     * Get imports by storage zone
     */
    public List<Import> getImportsByZone(String zone) {
        if (zone == null || zone.trim().isEmpty()) {
            throw new IllegalArgumentException("Zone cannot be empty");
        }
        return importRepository.findByZone(zone);
    }
    
    /**
     * Get imports by zone and shelf
     */
    public List<Import> getImportsByZoneAndShelf(String zone, String shelf) {
        if (zone == null || zone.trim().isEmpty() || shelf == null || shelf.trim().isEmpty()) {
            throw new IllegalArgumentException("Zone and shelf cannot be empty");
        }
        return importRepository.findByZoneAndShelf(zone, shelf);
    }
    
    /**
     * Get imports by warehouse and date range
     */
    public List<Import> getImportsByWarehouseAndDateRange(Long warehouseId, LocalDate startDate, LocalDate endDate) {
        if (warehouseId == null || startDate == null || endDate == null) {
            throw new IllegalArgumentException("Warehouse ID and dates cannot be null");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before end date");
        }
        return importRepository.findImportsByWarehouseAndDateRange(warehouseId, startDate, endDate);
    }
    
    /**
     * Delete import by ID
     */
    public void deleteImport(Long importId) {
        if (importId == null) {
            throw new IllegalArgumentException("Import ID cannot be null");
        }
        if (!importRepository.existsById(importId)) {
            throw new IllegalArgumentException("Import record with ID " + importId + " not found");
        }
        importRepository.deleteById(importId);
    }
    
    /**
     * Check if import exists by ID
     */
    public boolean importExists(Long importId) {
        if (importId == null) {
            return false;
        }
        return importRepository.existsById(importId);
    }
    
    /**
     * Get total count of imports
     */
    public long getImportCount() {
        return importRepository.count();
    }    

    @Transactional
    public int cancelOverdueImports(int days) {
        if (days <= 0) {
            return 0;
        }
        LocalDate cutoffDate = LocalDate.now().minusDays(days);
        List<Import> overdue = importRepository.findByStatusAndImportDateBefore(ImportStatus.CREATED, cutoffDate);
        if (overdue == null || overdue.isEmpty()) {
            return 0;
        }
        for (Import record : overdue) {
            record.setStatus(ImportStatus.CANCELLED);
        }
        importRepository.saveAll(overdue);
        return overdue.size();
    }

    private String getSafe(String[] arr, int index) {
        return (arr != null && arr.length > index && arr[index] != null) ? arr[index].trim() : "";
    }

    private int sumQuantities(Integer[] quantities) {
        if (quantities == null) {
            return 0;
        }
        int total = 0;
        for (Integer qty : quantities) {
            if (qty != null && qty > 0) {
                total += qty;
            }
        }
        return total;
    }

    private String buildImportInvoiceNumber(Partner partner, int totalQuantity, Long importId) {
        String initials = buildPartnerInitials(partner == null ? null : partner.getPartnerName());
        String quantityPart = String.format("%04d", Math.max(0, totalQuantity));
        String orderPart = String.format("%05d", importId == null ? 0 : importId);
        return "IMP-" + initials + "-" + quantityPart + "-" + orderPart;
    }

    private String buildPartnerInitials(String partnerName) {
        if (partnerName == null || partnerName.isBlank()) {
            return "UNK";
        }
        StringBuilder initials = new StringBuilder();
        String[] parts = partnerName.trim().split("\\s+");
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            char first = part.charAt(0);
            if (Character.isLetterOrDigit(first)) {
                initials.append(Character.toUpperCase(first));
            }
        }
        return initials.length() == 0 ? "UNK" : initials.toString();
    }
    
    
}
