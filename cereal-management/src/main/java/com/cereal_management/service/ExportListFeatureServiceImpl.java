package com.cereal_management.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportListRowView;
import com.cereal_management.model.ExportComplianceIssue;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportSavedView;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportComplianceIssueRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.ExportSavedViewRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.specification.ExportOrderSpecifications;

@Service
public class ExportListFeatureServiceImpl implements ExportListFeatureService {

    private static final DateTimeFormatter CSV_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ExportOrderRepository exportOrderRepository;
    private final ExportComplianceIssueRepository exportComplianceIssueRepository;
    private final ExportSavedViewRepository exportSavedViewRepository;
    private final UserRepository userRepository;

    public ExportListFeatureServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportComplianceIssueRepository exportComplianceIssueRepository,
            ExportSavedViewRepository exportSavedViewRepository,
            UserRepository userRepository
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportComplianceIssueRepository = exportComplianceIssueRepository;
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
        List<ExportListRowView> allRows = buildRows(keyword, status, riskLevel, country, missingDoc, overdueSla, pageable.getSort());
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
        view.setMissingDocFilter(missingDoc);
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
        Map<Long, List<ExportComplianceIssue>> openIssuesByOrder = exportComplianceIssueRepository
                .findByExportOrderIdInAndStatus(orders.stream().map(ExportOrder::getId).toList(), "OPEN")
                .stream()
                .collect(Collectors.groupingBy(ExportComplianceIssue::getExportOrderId));

        int changed = 0;
        for (ExportOrder order : orders) {
            if (order.getStatus() == ExportStatus.BLOCKED) {
                order.setStatus(ExportStatus.APPROVED);
                changed++;
            }
            List<ExportComplianceIssue> issues = openIssuesByOrder.getOrDefault(order.getId(), List.of());
            for (ExportComplianceIssue issue : issues) {
                issue.setStatus("RESOLVED");
                exportComplianceIssueRepository.save(issue);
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
        List<ExportListRowView> rows = buildRows(keyword, status, riskLevel, country, missingDoc, overdueSla, Sort.by(Sort.Direction.DESC, "createdDate"));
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
            Boolean missingDoc,
            Boolean overdueSla,
            Sort sort
    ) {
        Specification<ExportOrder> spec = Specification
                .where(ExportOrderSpecifications.search(keyword))
                .and(ExportOrderSpecifications.hasStatus(status));
        List<ExportOrder> orders = exportOrderRepository.findAll(spec, sort);
        if (orders.isEmpty()) {
            return List.of();
        }

        List<Long> orderIds = orders.stream().map(ExportOrder::getId).toList();
        List<ExportComplianceIssue> openIssues = exportComplianceIssueRepository.findByExportOrderIdInAndStatus(orderIds, "OPEN");
        Map<Long, List<ExportComplianceIssue>> issueByOrder = openIssues.stream()
                .collect(Collectors.groupingBy(ExportComplianceIssue::getExportOrderId, HashMap::new, Collectors.toList()));

        String normalizedRisk = blankToNull(toUpper(riskLevel));
        String normalizedCountry = blankToNull(toUpper(country));

        List<ExportListRowView> rows = new ArrayList<>();
        for (ExportOrder order : orders) {
            List<ExportComplianceIssue> issues = issueByOrder.getOrDefault(order.getId(), List.of());
            ExportListRowView row = toRow(order, issues);

            if (normalizedRisk != null && !normalizedRisk.equals(toUpper(row.getRiskLevel()))) {
                continue;
            }
            if (normalizedCountry != null && !normalizedCountry.equals(toUpper(row.getDestinationCountry()))) {
                continue;
            }
            if (Boolean.TRUE.equals(missingDoc) && !row.isMissingDoc()) {
                continue;
            }
            if (Boolean.TRUE.equals(overdueSla) && !row.isOverdueSla()) {
                continue;
            }
            rows.add(row);
        }
        return rows;
    }

    private ExportListRowView toRow(ExportOrder order, List<ExportComplianceIssue> issues) {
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

        if (issues.isEmpty()) {
            row.setRiskLevel("LOW");
            row.setExceptionReason("-");
            row.setNextAction(nextAction(order.getStatus(), false));
            row.setMissingDoc(false);
            row.setOverdueSla(false);
            return row;
        }

        ExportComplianceIssue firstIssue = issues.stream()
                .filter(Objects::nonNull)
                .min(Comparator.comparing(ExportComplianceIssue::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(issues.get(0));

        boolean hasHighRisk = issues.stream()
                .anyMatch(issue -> containsAny(issue.getReasonCode(), "SANCTIONS", "LICENSE"));
        boolean hasMissingDoc = issues.stream()
                .anyMatch(issue -> containsAny(issue.getReasonCode(), "DOC_MISSING", "DOCUMENT"));
        boolean overdue = issues.stream()
                .anyMatch(issue -> issue.getSlaDueAt() != null && issue.getSlaDueAt().isBefore(LocalDateTime.now()));

        row.setRiskLevel(hasHighRisk ? "HIGH" : "MEDIUM");
        row.setExceptionReason(firstIssue.getReasonCode());
        row.setNextAction(nextAction(order.getStatus(), hasMissingDoc));
        row.setMissingDoc(hasMissingDoc);
        row.setOverdueSla(overdue);
        return row;
    }

    private String nextAction(ExportStatus status, boolean hasMissingDoc) {
        if (status == ExportStatus.BLOCKED) {
            return hasMissingDoc ? "Bổ sung chứng từ thiếu" : "Mở khóa ngoại lệ bị chặn";
        }
        if (status == ExportStatus.DRAFT) {
            return "Chạy bước sàng lọc";
        }
        if (status == ExportStatus.APPROVED) {
            return "Đánh dấu đã giao";
        }
        if (status == ExportStatus.SHIPPED || status == ExportStatus.COMPLETED) {
            return "Chỉ xem";
        }
        return "Theo dõi";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null) {
            return false;
        }
        String normalized = value.toUpperCase(Locale.ROOT);
        for (String needle : needles) {
            if (normalized.contains(needle)) {
                return true;
            }
        }
        return false;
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

