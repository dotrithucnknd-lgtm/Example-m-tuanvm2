package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.ExportComplianceIssue;

public interface ExportComplianceIssueRepository extends JpaRepository<ExportComplianceIssue, Long> {

    List<ExportComplianceIssue> findByExportOrderIdOrderByCreatedAtDesc(Long exportOrderId);

    List<ExportComplianceIssue> findByStatusOrderBySlaDueAtAsc(String status);

    List<ExportComplianceIssue> findByExportOrderIdInAndStatus(List<Long> exportOrderIds, String status);
}
