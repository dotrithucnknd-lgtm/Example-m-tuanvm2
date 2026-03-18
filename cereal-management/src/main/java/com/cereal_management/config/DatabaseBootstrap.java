package com.cereal_management.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

@Component
public class DatabaseBootstrap {

    private static final Logger log = LoggerFactory.getLogger(DatabaseBootstrap.class);
    private static final Pattern GO_SPLITTER = Pattern.compile("(?im)^\\s*GO\\s*(?:--.*)?$");
    private static final String INIT_SCRIPT = "db/app-init.sql";
    private static final int FIRST_SEED_BATCH_INDEX = 1;

    private final JdbcTemplate jdbcTemplate;

    public DatabaseBootstrap(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public void bootstrapIfDatabaseIsEmpty() {
        Integer existingCoreTables = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM INFORMATION_SCHEMA.TABLES
                WHERE TABLE_NAME IN ('USER', 'ROLE', 'PRODUCT', 'WAREHOUSE')
                """,
                Integer.class
        );

        int tableCount = existingCoreTables != null ? existingCoreTables : 0;
        if (tableCount >= 4 && hasSeedData()) {
            log.info("Database bootstrap skipped because core tables already exist.");
            return;
        }

        if (tableCount >= 4) {
            log.info("Core tables already exist but seed data is missing. Running seed batches from {}.", INIT_SCRIPT);
            executeScript(INIT_SCRIPT, FIRST_SEED_BATCH_INDEX);
            log.info("Database seed recovery completed successfully.");
            return;
        }

        if (tableCount > 0) {
            log.warn("Database bootstrap skipped because the database is only partially initialized ({} core tables found).", tableCount);
            return;
        }

        log.info("Core tables not found. Running unified bootstrap script {}.", INIT_SCRIPT);
        executeScript(INIT_SCRIPT, 0);
        log.info("Unified database bootstrap completed successfully.");
    }

    private boolean hasSeedData() {
        Integer userCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM [USER]", Integer.class);
        Integer productCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PRODUCT", Integer.class);
        Integer roleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ROLE", Integer.class);
        return value(userCount) > 0 || value(productCount) > 0 || value(roleCount) > 0;
    }

    private void executeScript(String classpathLocation, int startBatchIndex) {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        String script;
        try {
            script = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read bootstrap script: " + classpathLocation, ex);
        }

        String[] batches = GO_SPLITTER.split(script);
        for (int i = startBatchIndex; i < batches.length; i++) {
            String sql = batches[i].trim();
            if (sql.isEmpty()) {
                continue;
            }
            log.info("Executing bootstrap SQL batch {} of {}.", i + 1, batches.length);
            jdbcTemplate.execute(sql);
        }
    }

    private int value(Integer number) {
        return number != null ? number : 0;
    }
}
