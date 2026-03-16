package com.cereal_management.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.event.ApplicationReadyEvent;

@Component
public class DataSourceInfoLogger {

    private static final Logger log = LoggerFactory.getLogger(DataSourceInfoLogger.class);
    private final Environment environment;

    public DataSourceInfoLogger(Environment environment) {
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logDataSource() {
        String url = environment.getProperty("spring.datasource.url");
        String username = environment.getProperty("spring.datasource.username");
        log.info("Active datasource: url={}, username={}", url, username);
    }
}
