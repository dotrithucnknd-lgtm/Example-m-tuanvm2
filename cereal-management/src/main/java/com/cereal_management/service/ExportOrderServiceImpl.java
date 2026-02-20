package com.cereal_management.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.specification.ExportOrderSpecifications;

@Service
public class ExportOrderServiceImpl implements ExportOrderService {

    private final ExportOrderRepository exportOrderRepository;

    public ExportOrderServiceImpl(ExportOrderRepository exportOrderRepository) {
        this.exportOrderRepository = exportOrderRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExportOrder> findExportOrders(String keyword, ExportStatus status, Pageable pageable) {
        Specification<ExportOrder> specification = Specification
                .where(ExportOrderSpecifications.search(keyword))
                .and(ExportOrderSpecifications.hasStatus(status));
        return exportOrderRepository.findAll(specification, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportOrder findById(Long id) {
        return exportOrderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Export order not found: " + id));
    }

    @Override
    @Transactional
    public ExportOrder completeOrder(Long id) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED) {
            throw new IllegalStateException("Completed orders are read-only.");
        }
        if (order.getStatus() != ExportStatus.APPROVED) {
            throw new IllegalStateException("Only APPROVED orders can be completed.");
        }

        order.setStatus(ExportStatus.COMPLETED);
        return exportOrderRepository.save(order);
    }
}
