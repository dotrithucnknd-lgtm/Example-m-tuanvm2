package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportOrderItem;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.Partner;
import com.cereal_management.model.Product;
import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.WarehouseRepository;

@Service
public class ExportFormServiceImpl implements ExportFormService {

    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final PartnerRepository partnerRepository;
    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderItemRepository exportOrderItemRepository;

    public ExportFormServiceImpl(
            WarehouseRepository warehouseRepository,
            ProductRepository productRepository,
            PartnerRepository partnerRepository,
            ExportOrderRepository exportOrderRepository,
            ExportOrderItemRepository exportOrderItemRepository
    ) {
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.partnerRepository = partnerRepository;
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderItemRepository = exportOrderItemRepository;
    }

    @Override
    public String generateExportCode() {
        return "EXP-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
    }

    @Override
    public List<Warehouse> getWarehouses() {
        return warehouseRepository.findAll();
    }

    @Override
    public List<Partner> getPartners() {
        List<Partner> activePartners = partnerRepository.findByStatusIgnoreCaseOrderByPartnerNameAsc("ACTIVE");
        return activePartners.isEmpty() ? partnerRepository.findAll() : activePartners;
    }

    @Override
    public List<Product> getProducts() {
        return productRepository.findAll();
    }

    @Override
    @Transactional
    public ExportOrder createExportOrder(
            String exportCode,
            Long partnerId,
            Long warehouseId,
            LocalDate exportDate,
            List<Long> productIds,
            List<Integer> quantities,
            String createdBy
    ) {
        validateInput(exportCode, partnerId, warehouseId, exportDate, productIds, quantities);

        Partner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Doi tac khong ton tai."));
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new IllegalArgumentException("Kho khong ton tai."));

        int totalQuantity = quantities.stream().mapToInt(Integer::intValue).sum();

        ExportOrder order = new ExportOrder();
        order.setExportCode(exportCode);
        order.setPartnerName(partner.getPartnerName());
        order.setWarehouseName(warehouse.getWarehouseName());
        order.setTotalQuantity(totalQuantity);
        order.setStatus(ExportStatus.DRAFT);
        order.setCreatedDate(LocalDateTime.now());
        order.setCreatedBy(createdBy);

        ExportOrder savedOrder = exportOrderRepository.save(order);

        for (int i = 0; i < productIds.size(); i++) {
            ExportOrderItem item = new ExportOrderItem();
            item.setExportOrderId(savedOrder.getId());
            item.setProductId(productIds.get(i));
            item.setQuantity(quantities.get(i));
            exportOrderItemRepository.save(item);
        }

        return savedOrder;
    }

    private void validateInput(
            String exportCode,
            Long partnerId,
            Long warehouseId,
            LocalDate exportDate,
            List<Long> productIds,
            List<Integer> quantities
    ) {
        if (exportCode == null || exportCode.isBlank()) {
            throw new IllegalArgumentException("Ma don xuat khong hop le.");
        }
        if (partnerId == null) {
            throw new IllegalArgumentException("Ban chua chon doi tac.");
        }
        if (warehouseId == null) {
            throw new IllegalArgumentException("Ban chua chon kho.");
        }
        if (exportDate == null) {
            throw new IllegalArgumentException("Ban chua chon ngay xuat.");
        }

        List<Long> safeProductIds = productIds == null ? Collections.emptyList() : productIds;
        List<Integer> safeQuantities = quantities == null ? Collections.emptyList() : quantities;

        if (safeProductIds.isEmpty()) {
            throw new IllegalArgumentException("Don xuat phai co it nhat 1 san pham.");
        }
        if (safeProductIds.size() != safeQuantities.size()) {
            throw new IllegalArgumentException("Du lieu san pham khong hop le.");
        }

        Set<Long> existingProductIds = productRepository.findAllById(safeProductIds).stream()
                .map(Product::getProductId)
                .collect(java.util.stream.Collectors.toSet());

        for (int i = 0; i < safeQuantities.size(); i++) {
            Integer qty = safeQuantities.get(i);
            if (qty == null || qty <= 0) {
                throw new IllegalArgumentException("So luong san pham phai lon hon 0.");
            }
            if (!existingProductIds.contains(safeProductIds.get(i))) {
                throw new IllegalArgumentException("San pham khong ton tai.");
            }
        }
    }
}
