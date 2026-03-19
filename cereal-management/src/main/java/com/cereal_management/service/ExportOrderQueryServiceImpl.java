package com.cereal_management.service;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportOrderDTO;
import com.cereal_management.exception.BadRequestException;
import com.cereal_management.exception.ReadOnlyExportException;
import com.cereal_management.mapper.ExportOrderMapper;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.specification.ExportOrderSpecifications;

@Service
public class ExportOrderQueryServiceImpl implements ExportOrderQueryService {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final String DEFAULT_SORT_FIELD = "createdDate";
    private static final String DEFAULT_SORT_DIRECTION = "desc";
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdDate", "exportCode");

    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderMapper exportOrderMapper;

    public ExportOrderQueryServiceImpl(ExportOrderRepository exportOrderRepository, ExportOrderMapper exportOrderMapper) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderMapper = exportOrderMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExportOrderDTO> getExportOrders(
            Integer page,
            Integer size,
            String search,
            String status,
            String sortField,
            String sortDirection
    ) {
        int safePage = page == null || page < 0 ? DEFAULT_PAGE : page;
        int safeSize = size == null || size <= 0 ? DEFAULT_SIZE : size;
        String safeSortField = resolveSortField(sortField);
        Sort.Direction safeDirection = resolveSortDirection(sortDirection);
        ExportStatus parsedStatus = parseStatus(status);

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(safeDirection, safeSortField));
        Specification<ExportOrder> spec = Specification
                .where(ExportOrderSpecifications.search(search))
                .and(ExportOrderSpecifications.hasStatus(parsedStatus));

        return exportOrderRepository.findAll(spec, pageable)
                .map(exportOrderMapper::toDto);
    }

    public void validateEditable(ExportOrder exportOrder) {
        if (ExportStatus.COMPLETED == exportOrder.getStatus()
                || ExportStatus.APPROVED == exportOrder.getStatus()
                || ExportStatus.PENDING_APPROVAL == exportOrder.getStatus()
                || ExportStatus.PENDING_IMPORT == exportOrder.getStatus()
                || ExportStatus.CANCELLED == exportOrder.getStatus()) {
            throw new ReadOnlyExportException("Pending, approved, completed, and cancelled exports are read-only.");
        }
    }

    private String resolveSortField(String sortField) {
        String selected = (sortField == null || sortField.isBlank()) ? DEFAULT_SORT_FIELD : sortField.trim();
        if (!ALLOWED_SORT_FIELDS.contains(selected)) {
            throw new BadRequestException("Invalid sortField. Allowed values: createdDate, exportCode.");
        }
        return selected;
    }

    private Sort.Direction resolveSortDirection(String sortDirection) {
        String selected = (sortDirection == null || sortDirection.isBlank())
                ? DEFAULT_SORT_DIRECTION
                : sortDirection.trim().toLowerCase();
        if (!"asc".equals(selected) && !"desc".equals(selected)) {
            throw new BadRequestException("Invalid sortDirection. Allowed values: asc, desc.");
        }
        return "asc".equals(selected) ? Sort.Direction.ASC : Sort.Direction.DESC;
    }

    private ExportStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ExportStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            String allowedValues = java.util.Arrays.stream(ExportStatus.values())
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw new BadRequestException("Invalid status. Allowed values: " + allowedValues + ".");
        }
    }
}
