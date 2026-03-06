package com.cereal_management.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.ImportDetailRepository;

@Service
public class TransactionAnomalyService {

    private static final int IMPORT_ABSOLUTE_THRESHOLD = 1000;
    private static final int EXPORT_ABSOLUTE_THRESHOLD = 800;
    private static final double ANOMALY_MULTIPLIER = 2.5d;
    private static final int LOOKBACK_DAYS = 30;

    private final ImportDetailRepository importDetailRepository;
    private final ExportOrderRepository exportOrderRepository;

    public TransactionAnomalyService(
            ImportDetailRepository importDetailRepository,
            ExportOrderRepository exportOrderRepository
    ) {
        this.importDetailRepository = importDetailRepository;
        this.exportOrderRepository = exportOrderRepository;
    }

    public String buildImportWarning(int totalQuantity) {
        Double recentAvg = importDetailRepository.findAverageImportQuantitySince(
                LocalDateTime.now().minusDays(LOOKBACK_DAYS).toLocalDate()
        );
        return buildWarningMessage("nhập", totalQuantity, IMPORT_ABSOLUTE_THRESHOLD, recentAvg);
    }

    public String buildExportWarning(int totalQuantity) {
        Double recentAvg = exportOrderRepository.findAverageQuantitySince(LocalDateTime.now().minusDays(LOOKBACK_DAYS));
        return buildWarningMessage("xuất", totalQuantity, EXPORT_ABSOLUTE_THRESHOLD, recentAvg);
    }

    private String buildWarningMessage(String transactionType, int totalQuantity, int absoluteThreshold, Double recentAvg) {
        List<String> warnings = new ArrayList<>();

        if (totalQuantity >= absoluteThreshold) {
            warnings.add("số lượng " + transactionType + " cao (>= " + absoluteThreshold + ")");
        }

        if (recentAvg != null && recentAvg > 0d) {
            double limit = recentAvg * ANOMALY_MULTIPLIER;
            if (totalQuantity > limit) {
                warnings.add(String.format(
                        Locale.US,
                        "bất thường: %d > %.0f (%.1fx TB %d ngày)",
                        totalQuantity,
                        limit,
                        ANOMALY_MULTIPLIER,
                        LOOKBACK_DAYS
                ));
            }
        }

        if (warnings.isEmpty()) {
            return null;
        }
        return String.join(" | ", warnings);
    }
}
