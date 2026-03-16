package com.cereal_management.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ImportAutoCancelScheduler {

    private final ImportService importService;

    public ImportAutoCancelScheduler(ImportService importService) {
        this.importService = importService;
    }

    @Scheduled(cron = "0 0 1 * * *")
    public void autoCancelOverdueImports() {
        importService.cancelOverdueImports(3);
    }
}
