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
    public void ensureUserSchema() {
        String createSystemSetting = "IF OBJECT_ID('SYSTEM_SETTING', 'U') IS NULL "
                + "CREATE TABLE SYSTEM_SETTING ("
                + "setting_id BIGINT IDENTITY PRIMARY KEY,"
                + "group_name NVARCHAR(50) NOT NULL,"
                + "key_name VARCHAR(100) NOT NULL,"
                + "setting_value NVARCHAR(255) NOT NULL,"
                + "data_type VARCHAR(20) NOT NULL,"
                + "status VARCHAR(20) NOT NULL,"
                + "description NVARCHAR(255),"
                + "CONSTRAINT UQ_SYSTEM_SETTING_GROUP_KEY UNIQUE (group_name, key_name)"
                + ")";
        jdbcTemplate.execute(createSystemSetting);

        String addAvatar = "IF COL_LENGTH('[USER]', 'avatar_url') IS NULL "
                + "ALTER TABLE [USER] ADD avatar_url NVARCHAR(255) NULL";
        jdbcTemplate.execute(addAvatar);

        String addPartnerId = "IF COL_LENGTH('[USER]', 'partner_id') IS NULL "
                + "ALTER TABLE [USER] ADD partner_id BIGINT NULL";
        jdbcTemplate.execute(addPartnerId);

        String addPartnerFk = "IF OBJECT_ID('PARTNER', 'U') IS NOT NULL "
                + "AND NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_USER_PARTNER') "
                + "ALTER TABLE [USER] ADD CONSTRAINT FK_USER_PARTNER "
                + "FOREIGN KEY (partner_id) REFERENCES PARTNER(partner_id)";
        jdbcTemplate.execute(addPartnerFk);

        String addWarningIgnored = "IF OBJECT_ID('audit_log', 'U') IS NOT NULL "
                + "AND COL_LENGTH('audit_log', 'warning_ignored') IS NULL "
                + "ALTER TABLE audit_log ADD warning_ignored BIT NOT NULL "
                + "CONSTRAINT DF_AUDIT_WARNING_IGNORED DEFAULT 0";
        jdbcTemplate.execute(addWarningIgnored);

        String addWarningIgnoredBy = "IF OBJECT_ID('audit_log', 'U') IS NOT NULL "
                + "AND COL_LENGTH('audit_log', 'warning_ignored_by') IS NULL "
                + "ALTER TABLE audit_log ADD warning_ignored_by BIGINT NULL";
        jdbcTemplate.execute(addWarningIgnoredBy);

        String addWarningIgnoredAt = "IF OBJECT_ID('audit_log', 'U') IS NOT NULL "
                + "AND COL_LENGTH('audit_log', 'warning_ignored_at') IS NULL "
                + "ALTER TABLE audit_log ADD warning_ignored_at DATETIME2 NULL";
        jdbcTemplate.execute(addWarningIgnoredAt);

        String addWarningIgnoredFk = "IF OBJECT_ID('audit_log', 'U') IS NOT NULL "
                + "AND NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_AUDIT_WARNING_IGNORED_BY') "
                + "ALTER TABLE audit_log ADD CONSTRAINT FK_AUDIT_WARNING_IGNORED_BY "
                + "FOREIGN KEY (warning_ignored_by) REFERENCES [USER](user_id)";
        jdbcTemplate.execute(addWarningIgnoredFk);

        String addNotificationStatus = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'status') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD status VARCHAR(20) NOT NULL "
                + "CONSTRAINT DF_NOTIFICATION_STATUS DEFAULT 'OPEN'";
        jdbcTemplate.execute(addNotificationStatus);

        String addNotificationTargetRole = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'target_role') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD target_role VARCHAR(30) NULL";
        jdbcTemplate.execute(addNotificationTargetRole);

        String addNotificationReadBy = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'read_by') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD read_by BIGINT NULL";
        jdbcTemplate.execute(addNotificationReadBy);

        String addNotificationReadAt = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'read_at') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD read_at DATETIME2 NULL";
        jdbcTemplate.execute(addNotificationReadAt);

        String addNotificationProcessedBy = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'processed_by') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD processed_by BIGINT NULL";
        jdbcTemplate.execute(addNotificationProcessedBy);

        String addNotificationProcessedAt = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'processed_at') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD processed_at DATETIME2 NULL";
        jdbcTemplate.execute(addNotificationProcessedAt);

        String addNotificationDigestKey = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'digest_key') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD digest_key VARCHAR(120) NULL";
        jdbcTemplate.execute(addNotificationDigestKey);

        String addNotificationSourceType = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'source_type') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD source_type VARCHAR(50) NULL";
        jdbcTemplate.execute(addNotificationSourceType);

        String addNotificationSourceId = "IF OBJECT_ID('NOTIFICATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('NOTIFICATION', 'source_id') IS NULL "
                + "ALTER TABLE NOTIFICATION ADD source_id BIGINT NULL";
        jdbcTemplate.execute(addNotificationSourceId);

        String addInventoryBatchImportDetail = "IF OBJECT_ID('INVENTORY_BATCH', 'U') IS NOT NULL "
                + "AND COL_LENGTH('INVENTORY_BATCH', 'import_detail_id') IS NULL "
                + "ALTER TABLE INVENTORY_BATCH ADD import_detail_id BIGINT NULL";
        jdbcTemplate.execute(addInventoryBatchImportDetail);

        String addInventoryBatchReserved = "IF OBJECT_ID('INVENTORY_BATCH', 'U') IS NOT NULL "
                + "AND COL_LENGTH('INVENTORY_BATCH', 'reserved_quantity') IS NULL "
                + "ALTER TABLE INVENTORY_BATCH ADD reserved_quantity INT NOT NULL "
                + "CONSTRAINT DF_INVENTORY_BATCH_RESERVED DEFAULT 0";
        jdbcTemplate.execute(addInventoryBatchReserved);

        String addInventoryBatchIssue = "IF OBJECT_ID('INVENTORY_BATCH', 'U') IS NOT NULL "
                + "AND COL_LENGTH('INVENTORY_BATCH', 'issue') IS NULL "
                + "ALTER TABLE INVENTORY_BATCH ADD issue VARCHAR(30) NULL";
        jdbcTemplate.execute(addInventoryBatchIssue);

        String addInventoryBatchIssueStatus = "IF OBJECT_ID('INVENTORY_BATCH', 'U') IS NOT NULL "
                + "AND COL_LENGTH('INVENTORY_BATCH', 'issue_status') IS NULL "
                + "ALTER TABLE INVENTORY_BATCH ADD issue_status VARCHAR(30) NULL";
        jdbcTemplate.execute(addInventoryBatchIssueStatus);

        String addExportOrderItemHsCode = "IF OBJECT_ID('EXPORT_ORDER_ITEM', 'U') IS NOT NULL "
                + "AND COL_LENGTH('EXPORT_ORDER_ITEM', 'hs_code') IS NULL "
                + "ALTER TABLE EXPORT_ORDER_ITEM ADD hs_code VARCHAR(12) NULL";
        jdbcTemplate.execute(addExportOrderItemHsCode);

        String addExportOrderItemEccnCode = "IF OBJECT_ID('EXPORT_ORDER_ITEM', 'U') IS NOT NULL "
                + "AND COL_LENGTH('EXPORT_ORDER_ITEM', 'eccn_code') IS NULL "
                + "ALTER TABLE EXPORT_ORDER_ITEM ADD eccn_code VARCHAR(20) NULL";
        jdbcTemplate.execute(addExportOrderItemEccnCode);

        String addStorageLocationParent = "IF OBJECT_ID('STORAGE_LOCATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('STORAGE_LOCATION', 'parent_id') IS NULL "
                + "ALTER TABLE STORAGE_LOCATION ADD parent_id BIGINT NULL";
        jdbcTemplate.execute(addStorageLocationParent);

        String addStorageLocationType = "IF OBJECT_ID('STORAGE_LOCATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('STORAGE_LOCATION', 'type') IS NULL "
                + "ALTER TABLE STORAGE_LOCATION ADD [type] VARCHAR(20) NULL";
        jdbcTemplate.execute(addStorageLocationType);

        String addStorageLocationCapacity = "IF OBJECT_ID('STORAGE_LOCATION', 'U') IS NOT NULL "
                + "AND COL_LENGTH('STORAGE_LOCATION', 'capacity') IS NULL "
                + "ALTER TABLE STORAGE_LOCATION ADD capacity INT NULL";
        jdbcTemplate.execute(addStorageLocationCapacity);

        String addStorageLocationParentFk = "IF OBJECT_ID('STORAGE_LOCATION', 'U') IS NOT NULL "
                + "AND NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_LOCATION_PARENT') "
                + "ALTER TABLE STORAGE_LOCATION ADD CONSTRAINT FK_LOCATION_PARENT "
                + "FOREIGN KEY (parent_id) REFERENCES STORAGE_LOCATION(location_id)";
        jdbcTemplate.execute(addStorageLocationParentFk);
    }
}
