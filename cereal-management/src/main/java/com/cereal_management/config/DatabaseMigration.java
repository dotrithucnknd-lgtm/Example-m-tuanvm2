package com.cereal_management.config;

import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.event.ApplicationReadyEvent;

@Component
public class DatabaseMigration {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void ensureUserAvatarColumn() {
        String sql = "IF COL_LENGTH('[USER]', 'avatar_url') IS NULL "
                + "ALTER TABLE [USER] ADD avatar_url NVARCHAR(255) NULL";
        jdbcTemplate.execute(sql);
    }
}
