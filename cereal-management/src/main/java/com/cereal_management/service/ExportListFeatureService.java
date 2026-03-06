package com.cereal_management.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.cereal_management.dto.ExportListRowView;
import com.cereal_management.model.ExportSavedView;
import com.cereal_management.model.ExportStatus;

public interface ExportListFeatureService {

    Page<ExportListRowView> search(
            String keyword,
            ExportStatus status,
            String riskLevel,
            String country,
            Boolean missingDoc,
            Boolean overdueSla,
            Pageable pageable
    );

    List<ExportSavedView> getSavedViews(String username, String roleCode);

    ExportSavedView saveView(
            String username,
            String roleCode,
            String viewName,
            ExportStatus status,
            String riskLevel,
            String country,
            Boolean missingDoc,
            Boolean overdueSla
    );

    int bulkAssign(List<Long> exportIds, Long assigneeUserId);

    int bulkRelease(List<Long> exportIds);

    int bulkRegenerateDocs(List<Long> exportIds);

    String exportCsv(
            String keyword,
            ExportStatus status,
            String riskLevel,
            String country,
            Boolean missingDoc,
            Boolean overdueSla
    );
}

