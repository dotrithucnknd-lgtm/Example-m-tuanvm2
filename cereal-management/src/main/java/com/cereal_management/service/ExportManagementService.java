package com.cereal_management.service;

import com.cereal_management.dto.ExportHistoryPageDTO;
import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.dto.ExportSyncInfoDTO;
import com.cereal_management.dto.ExportWorkflowResponse;

public interface ExportManagementService {

    ExportManagementSummaryDTO getManagementSummary();

    ExportManagementSummaryDTO getManagementSummaryForPartner(String partnerName);

    ExportWorkflowResponse runManagementWorkflow(Long exportOrderId, Long assigneeUserId, Integer slaHours);

    ExportWorkflowResponse markShipped(Long exportOrderId);

    ExportSyncInfoDTO getSyncInfo(Long exportOrderId);

    ExportSyncInfoDTO assignAssignee(Long exportOrderId, Long assigneeUserId);

    ExportHistoryPageDTO getRecentHistory(Integer days, Integer page, Integer size);
}
