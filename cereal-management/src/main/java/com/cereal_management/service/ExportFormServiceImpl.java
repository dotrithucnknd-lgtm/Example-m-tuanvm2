package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
    private final PartnerBloomFilterService partnerBloomFilterService;

    public ExportFormServiceImpl(
            WarehouseRepository warehouseRepository,
            ProductRepository productRepository,
            PartnerRepository partnerRepository,
            ExportOrderRepository exportOrderRepository,
            ExportOrderItemRepository exportOrderItemRepository,
            PartnerBloomFilterService partnerBloomFilterService
    ) {
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.partnerRepository = partnerRepository;
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderItemRepository = exportOrderItemRepository;
        this.partnerBloomFilterService = partnerBloomFilterService;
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
    public int calculateNormalizedTotal(List<Long> productIds, List<Integer> quantities) {
        if (productIds == null || quantities == null || productIds.isEmpty()) {
            return 0;
        }
        Map<Long, Product> productMap = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getProductId, p -> p));
        int total = 0;
        for (int i = 0; i < productIds.size(); i++) {
            Integer qty = quantities.get(i);
            if (qty == null || qty <= 0) {
                continue;
            }
            Product product = productMap.get(productIds.get(i));
            String unit = product == null ? null : product.getUnit();
            total += UnitConversion.toKg(qty, unit);
        }
        return total;
    }

    @Override
    @Transactional
    public ExportOrder createExportOrder(
            String exportCode,
            Long partnerId,
            Long warehouseId,
            LocalDate exportDate,
            String destinationCountry,
            String transportMode,
            String incoterm,
            List<Long> productIds,
            List<Integer> quantities,
            ExportStatus initialStatus,
            String createdBy
    ) {
        validateInput(exportCode, partnerId, warehouseId, exportDate, destinationCountry, transportMode, productIds, quantities);

        Partner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Đối tác không tồn tại."));
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new IllegalArgumentException("Kho không tồn tại."));

        partnerBloomFilterService.validatePartnerName(partner.getPartnerName());

        int totalQuantity = calculateNormalizedTotal(productIds, quantities);

        ExportOrder order = new ExportOrder();
        order.setExportCode(exportCode);
        order.setPartnerName(partner.getPartnerName());
        order.setWarehouseName(warehouse.getWarehouseName());
        order.setWarehouseId(warehouse.getWarehouseId());
        order.setDestinationCountry(normalizeCountry(destinationCountry));
        order.setTransportMode(normalizeValue(transportMode));
        order.setIncoterm(normalizeValue(incoterm));
        order.setExportDate(exportDate);
        order.setTotalQuantity(totalQuantity);
        order.setStatus(initialStatus == null ? ExportStatus.DRAFT : initialStatus);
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

    @Override
    @Transactional
    public ExportOrder updateExportOrder(
            Long orderId,
            Long partnerId,
            Long warehouseId,
            LocalDate exportDate,
            String destinationCountry,
            String transportMode,
            String incoterm,
            List<Long> productIds,
            List<Integer> quantities,
            ExportStatus nextStatus
    ) {
        if (orderId == null) {
            throw new IllegalArgumentException("Không tìm thấy đơn cần cập nhật.");
        }
        ExportOrder order = exportOrderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn xuất: " + orderId));
        if (order.getStatus() != ExportStatus.DRAFT) {
            throw new IllegalStateException("Chỉ đơn Bản nháp mới được chỉnh sửa.");
        }

        validateInput(order.getExportCode(), partnerId, warehouseId, exportDate, destinationCountry, transportMode, productIds, quantities);

        Partner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Đối tác không tồn tại."));
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new IllegalArgumentException("Kho không tồn tại."));

        partnerBloomFilterService.validatePartnerName(partner.getPartnerName());

        int totalQuantity = calculateNormalizedTotal(productIds, quantities);

        order.setPartnerName(partner.getPartnerName());
        order.setWarehouseName(warehouse.getWarehouseName());
        order.setWarehouseId(warehouse.getWarehouseId());
        order.setDestinationCountry(normalizeCountry(destinationCountry));
        order.setTransportMode(normalizeValue(transportMode));
        order.setIncoterm(normalizeValue(incoterm));
        order.setExportDate(exportDate);
        order.setTotalQuantity(totalQuantity);
        order.setStatus(nextStatus == null ? ExportStatus.DRAFT : nextStatus);

        ExportOrder savedOrder = exportOrderRepository.save(order);

        exportOrderItemRepository.deleteByExportOrderId(savedOrder.getId());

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
            String destinationCountry,
            String transportMode,
            List<Long> productIds,
            List<Integer> quantities
    ) {
        if (exportCode == null || exportCode.isBlank()) {
            throw new IllegalArgumentException("Mã đơn xuất không hợp lệ.");
        }
        if (partnerId == null) {
            throw new IllegalArgumentException("Vui lòng chọn đối tác.");
        }
        if (warehouseId == null) {
            throw new IllegalArgumentException("Vui lòng chọn kho.");
        }
        if (exportDate == null) {
            throw new IllegalArgumentException("Vui lòng chọn ngày xuất.");
        }
        if (destinationCountry == null || destinationCountry.isBlank()) {
            throw new IllegalArgumentException("Vui lòng chọn quốc gia đích.");
        }
        if (transportMode == null || transportMode.isBlank()) {
            throw new IllegalArgumentException("Vui lòng chọn phương thức vận chuyển.");
        }

        List<Long> safeProductIds = productIds == null ? Collections.emptyList() : productIds;
        List<Integer> safeQuantities = quantities == null ? Collections.emptyList() : quantities;

        if (safeProductIds.isEmpty()) {
            throw new IllegalArgumentException("Đơn xuất phải có ít nhất một sản phẩm.");
        }
        if (safeProductIds.size() != safeQuantities.size()) {
            throw new IllegalArgumentException("Dữ liệu sản phẩm không hợp lệ.");
        }

        Set<Long> existingProductIds = productRepository.findAllById(safeProductIds).stream()
                .map(Product::getProductId)
                .collect(java.util.stream.Collectors.toSet());

        for (int i = 0; i < safeQuantities.size(); i++) {
            Integer qty = safeQuantities.get(i);
            if (qty == null || qty <= 0) {
                throw new IllegalArgumentException("Số lượng sản phẩm phải lớn hơn 0.");
            }
            if (!existingProductIds.contains(safeProductIds.get(i))) {
                throw new IllegalArgumentException("Sản phẩm không tồn tại.");
            }
        }
    }

    private String normalizeCountry(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase();
    }

    private String normalizeValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase();
    }
}
