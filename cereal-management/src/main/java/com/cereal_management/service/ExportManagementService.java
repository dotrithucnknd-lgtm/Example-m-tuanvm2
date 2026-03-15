package com.cereal_management.service;

import java.util.List;

import com.cereal_management.dto.ExportComplianceIssueDTO;
import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.dto.ExportWorkflowResponse;

public interface ExportManagementService {

    ExportManagementSummaryDTO getManagementSummary();

    ExportWorkflowResponse runManagementWorkflow(Long exportOrderId, Long assigneeUserId, Integer slaHours);

    ExportWorkflowResponse markShipped(Long exportOrderId);

    List<ExportComplianceIssueDTO> getComplianceIssues(Long exportOrderId);
}
