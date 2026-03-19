package com.cereal_management.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportListRowView;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportSavedView;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.ExportSavedViewRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.specification.ExportOrderSpecifications;

@Service
public class ExportListFeatureServiceImpl implements ExportListFeatureService {

    private static final DateTimeFormatter CSV_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ExportOrderRepository exportOrderRepository;
    private final ExportSavedViewRepository exportSavedViewRepository;
    private final UserRepository userRepository;

    public ExportListFeatureServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportSavedViewRepository exportSavedViewRepository,
            UserRepository userRepository
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportSavedViewRepository = exportSavedViewRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExportListRowView> search(
            String keyword,
            ExportStatus status,
            String riskLevel,
            String country,
            Boolean missingDoc,
            Boolean overdueSla,
            Pageable pageable
    ) {
        List<ExportListRowView> allRows = buildRows(keyword, status, riskLevel, country, pageable.getSort());
        int from = (int) pageable.getOffset();
        if (from >= allRows.size()) {
            return new PageImpl<>(List.of(), pageable, allRows.size());
        }
        int to = Math.min(from + pageable.getPageSize(), allRows.size());
        return new PageImpl<>(allRows.subList(from, to), pageable, allRows.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExportSavedView> getSavedViews(String username, String roleCode) {
        return exportSavedViewRepository.findByUsernameAndRoleCodeOrderByCreatedAtDesc(username, roleCode);
    }

    @Override
    @Transactional
    public ExportSavedView saveView(
            String username,
            String roleCode,
            String viewName,
            ExportStatus status,
            String riskLevel,
            String country,
            Boolean missingDoc,
            Boolean overdueSla
    ) {
        if (viewName == null || viewName.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên bộ lọc.");
        }
        ExportSavedView view = new ExportSavedView();
        view.setUsername(username);
        view.setRoleCode(roleCode);
        view.setViewName(viewName.trim());
        view.setStatusFilter(status == null ? null : status.name());
        view.setRiskLevelFilter(blankToNull(riskLevel));
        view.setCountryFilter(blankToNull(toUpper(country)));
        view.setMissingDocFilter(null);
        view.setOverdueSlaFilter(overdueSla);
        view.setCreatedAt(LocalDateTime.now());
        return exportSavedViewRepository.save(view);
    }

    @Override
    @Transactional
    public int bulkAssign(List<Long> exportIds, Long assigneeUserId) {
        if (assigneeUserId == null) {
            throw new IllegalArgumentException("Vui lòng chọn người xử lý.");
        }
        userRepository.findById(assigneeUserId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người xử lý: " + assigneeUserId));
        List<ExportOrder> orders = findOrdersByIds(exportIds);
        orders.forEach(order -> order.setAssignedTo(assigneeUserId));
        exportOrderRepository.saveAll(orders);
        return orders.size();
    }

    @Override
    @Transactional
    public int bulkRelease(List<Long> exportIds) {
        List<ExportOrder> orders = findOrdersByIds(exportIds);
        int changed = 0;
        for (ExportOrder order : orders) {
            if (order.getStatus() == ExportStatus.CANCELLED) {
                continue;
            }
            if (order.getStatus() == ExportStatus.PENDING_APPROVAL) {
                order.setStatus(ExportStatus.APPROVED);
                changed++;
            }
        }
        exportOrderRepository.saveAll(orders);
        return changed;
    }

    @Override
    @Transactional
    public int bulkRegenerateDocs(List<Long> exportIds) {
        return findOrdersByIds(exportIds).size();
    }

    @Override
    @Transactional(readOnly = true)
    public String exportCsv(
            String keyword,
            ExportStatus status,
            String riskLevel,
            String country,
            Boolean missingDoc,
            Boolean overdueSla
    ) {
        List<ExportListRowView> rows = buildRows(keyword, status, riskLevel, country, Sort.by(Sort.Direction.DESC, "createdDate"));
        StringBuilder builder = new StringBuilder();
        builder.append("Ma Don Xuat,Doi Tac,Kho,Quoc Gia,Rui Ro,Ly Do Ngoai Le,Hanh Dong Tiep Theo,Trang Thai,Ngay Tao,Nguoi Tao\n");
        for (ExportListRowView row : rows) {
            builder.append(csv(row.getExportCode())).append(',')
                    .append(csv(row.getPartnerName())).append(',')
                    .append(csv(row.getWarehouseName())).append(',')
                    .append(csv(row.getDestinationCountry())).append(',')
                    .append(csv(row.getRiskLevel())).append(',')
                    .append(csv(row.getExceptionReason())).append(',')
                    .append(csv(row.getNextAction())).append(',')
                    .append(csv(row.getStatus() == null ? "" : row.getStatus().name())).append(',')
                    .append(csv(row.getCreatedDate() == null ? "" : row.getCreatedDate().format(CSV_TIME))).append(',')
                    .append(csv(row.getCreatedBy())).append('\n');
        }
        return builder.toString();
    }

    private List<ExportListRowView> buildRows(
            String keyword,
            ExportStatus status,
            String riskLevel,
            String country,
            Sort sort
    ) {
        Specification<ExportOrder> spec = Specification
                .where(ExportOrderSpecifications.search(keyword))
                .and(ExportOrderSpecifications.hasStatus(status));
        List<ExportOrder> orders = exportOrderRepository.findAll(spec, sort);
        if (orders.isEmpty()) {
            return List.of();
        }

        String normalizedRisk = blankToNull(toUpper(riskLevel));
        String normalizedCountry = blankToNull(toUpper(country));

        List<ExportListRowView> rows = new ArrayList<>();
        for (ExportOrder order : orders) {
            ExportListRowView row = toRow(order);

            if (normalizedRisk != null && !normalizedRisk.equals(toUpper(row.getRiskLevel()))) {
                continue;
            }
            if (normalizedCountry != null && !normalizedCountry.equals(toUpper(row.getDestinationCountry()))) {
                continue;
            }
            rows.add(row);
        }
        return rows;
    }

    private ExportListRowView toRow(ExportOrder order) {
        ExportListRowView row = new ExportListRowView();
        row.setId(order.getId());
        row.setExportCode(order.getExportCode());
        row.setPartnerName(order.getPartnerName());
        row.setWarehouseName(order.getWarehouseName());
        row.setTotalQuantity(order.getTotalQuantity());
        row.setStatus(order.getStatus());
        row.setCreatedDate(order.getCreatedDate());
        row.setCreatedBy(order.getCreatedBy());
        row.setDestinationCountry(order.getDestinationCountry() == null ? "-" : order.getDestinationCountry());
        row.setRiskLevel("LOW");
        row.setExceptionReason("-");
        row.setNextAction(nextAction(order.getStatus()));
        row.setMissingDoc(false);
        row.setOverdueSla(false);
        return row;
    }

    private String nextAction(ExportStatus status) {
        if (status == ExportStatus.DRAFT) {
            return "Gửi duyệt";
        }
        if (status == ExportStatus.PENDING_APPROVAL) {
            return "Duyệt";
        }
        if (status == ExportStatus.PENDING_IMPORT) {
            return "Cho nhap hang";
        }
        if (status == ExportStatus.APPROVED) {
            return "Xuất kho";
        }
        if (status == ExportStatus.READY_TO_SHIP || status == ExportStatus.IN_TRANSIT) {
            return "Xuất kho";
        }
        if (status == ExportStatus.COMPLETED) {
            return "Hoàn tất";
        }
        if (status == ExportStatus.CANCELLED) {
            return "Đã hủy";
        }
        return "Theo dõi";
    }

    private List<ExportOrder> findOrdersByIds(List<Long> exportIds) {
        if (exportIds == null || exportIds.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất một đơn xuất.");
        }
        List<ExportOrder> orders = exportOrderRepository.findAllById(exportIds);
        if (orders.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy đơn xuất theo danh sách đã chọn.");
        }
        return orders;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String toUpper(String value) {
        return value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
