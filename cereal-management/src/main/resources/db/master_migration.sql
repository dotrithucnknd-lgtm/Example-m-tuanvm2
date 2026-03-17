-- Master migration (SQL Server)
-- Purpose: Run all one-off migrations in a single script.

/* =========================
   1) Product approval migration
========================= */
-- Migration: Add approval and image support to Product table
IF COL_LENGTH('[product]', 'image_path') IS NULL
BEGIN
    ALTER TABLE [product] ADD [image_path] NVARCHAR(500);
END;

IF COL_LENGTH('[product]', 'approval_status') IS NULL
BEGIN
    ALTER TABLE [product] ADD [approval_status] VARCHAR(20) DEFAULT 'APPROVED';
END;

IF COL_LENGTH('[product]', 'created_by') IS NULL
BEGIN
    ALTER TABLE [product] ADD [created_by] BIGINT;
END;

IF COL_LENGTH('[product]', 'created_date') IS NULL
BEGIN
    ALTER TABLE [product] ADD [created_date] DATETIME2 DEFAULT GETDATE();
END;

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = 'idx_product_approval_status'
      AND object_id = OBJECT_ID('[product]')
)
BEGIN
    CREATE INDEX idx_product_approval_status ON [product]([approval_status]);
END;

IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = '[USER]')
    AND NOT EXISTS (
        SELECT 1
        FROM sys.foreign_keys
        WHERE name = 'fk_product_created_by'
    )
BEGIN
    ALTER TABLE [product]
    ADD CONSTRAINT fk_product_created_by
    FOREIGN KEY ([created_by])
    REFERENCES [user]([user_id]);
END;

/* =========================
   2) Export order warehouse_id migration
========================= */
-- Migration: Add warehouse_id to EXPORT_ORDER if missing
IF COL_LENGTH('EXPORT_ORDER', 'destination_country') IS NULL
BEGIN
    ALTER TABLE EXPORT_ORDER ADD destination_country VARCHAR(2) NULL;
END;

IF COL_LENGTH('EXPORT_ORDER', 'transport_mode') IS NULL
BEGIN
    ALTER TABLE EXPORT_ORDER ADD transport_mode VARCHAR(20) NULL;
END;

IF COL_LENGTH('EXPORT_ORDER', 'incoterm') IS NULL
BEGIN
    ALTER TABLE EXPORT_ORDER ADD incoterm VARCHAR(10) NULL;
END;

IF COL_LENGTH('EXPORT_ORDER', 'export_date') IS NULL
BEGIN
    ALTER TABLE EXPORT_ORDER ADD export_date DATE NULL;
END;

IF COL_LENGTH('EXPORT_ORDER', 'warehouse_id') IS NULL
BEGIN
    EXEC('ALTER TABLE EXPORT_ORDER ADD warehouse_id BIGINT NULL;');
END;

IF COL_LENGTH('EXPORT_ORDER', 'warehouse_id') IS NOT NULL
BEGIN
    EXEC('
        UPDATE eo
        SET warehouse_id = w.warehouse_id
        FROM EXPORT_ORDER eo
        JOIN WAREHOUSE w ON w.warehouse_name = eo.warehouse_name
        WHERE eo.warehouse_id IS NULL;
    ');
END;

IF NOT EXISTS (
    SELECT 1
    FROM sys.foreign_keys
    WHERE name = 'FK_EXPORT_ORDER_WAREHOUSE'
)
BEGIN
    ALTER TABLE EXPORT_ORDER
    ADD CONSTRAINT FK_EXPORT_ORDER_WAREHOUSE
    FOREIGN KEY (warehouse_id) REFERENCES WAREHOUSE(warehouse_id);
END;

/* =========================
   3) Export status migration
========================= */
-- Migrate old export statuses to new workflow statuses.
UPDATE EXPORT_ORDER
SET status = 'DRAFT'
WHERE status IS NULL OR LTRIM(RTRIM(status)) = '';

UPDATE EXPORT_ORDER
SET status = 'PENDING_APPROVAL'
WHERE UPPER(status) IN ('SCREENING', 'LICENSE_CHECK', 'CUSTOMS_FILING');

UPDATE EXPORT_ORDER
SET status = 'CANCELLED'
WHERE UPPER(status) = 'BLOCKED';

UPDATE EXPORT_ORDER
SET status = 'APPROVED'
WHERE UPPER(status) IN ('SHIPPED', 'READY_TO_SHIP', 'IN_TRANSIT');

UPDATE EXPORT_SAVED_VIEW
SET status_filter = 'PENDING_APPROVAL'
WHERE UPPER(status_filter) IN ('SCREENING', 'LICENSE_CHECK', 'CUSTOMS_FILING');

UPDATE EXPORT_SAVED_VIEW
SET status_filter = 'CANCELLED'
WHERE UPPER(status_filter) = 'BLOCKED';

UPDATE EXPORT_SAVED_VIEW
SET status_filter = 'IN_TRANSIT'
WHERE UPPER(status_filter) = 'SHIPPED';

UPDATE EXPORT_SAVED_VIEW
SET status_filter = 'APPROVED'
WHERE UPPER(status_filter) IN ('READY_TO_SHIP', 'IN_TRANSIT');

/* =========================
   4) Export reservation migration
========================= */
-- Migration: Create EXPORT_RESERVATION table if missing
IF OBJECT_ID('EXPORT_RESERVATION', 'U') IS NULL
BEGIN
    CREATE TABLE EXPORT_RESERVATION (
        reservation_id BIGINT IDENTITY PRIMARY KEY,
        export_order_id BIGINT NOT NULL,
        batch_id BIGINT NOT NULL,
        product_id BIGINT NOT NULL,
        reserved_quantity INT NOT NULL,
        created_at DATETIME2 DEFAULT SYSDATETIME(),
        CONSTRAINT FK_EXPORT_RESERVATION_ORDER FOREIGN KEY (export_order_id) REFERENCES EXPORT_ORDER(id),
        CONSTRAINT FK_EXPORT_RESERVATION_BATCH FOREIGN KEY (batch_id) REFERENCES INVENTORY_BATCH(batch_id)
    );
END;

/* =========================
   5) Cleanup legacy notification assignments
========================= */
BEGIN TRANSACTION;

IF OBJECT_ID(N'NOTIFICATION_ASSIGNMENT', N'U') IS NOT NULL
BEGIN
    DELETE FROM NOTIFICATION_ASSIGNMENT;
END;

DELETE FROM AUDIT_LOG
WHERE action = 'ASSIGN_NOTIFICATION'
  AND entity_name = 'NOTIFICATION';

DELETE FROM NOTIFICATION
WHERE type = 'MANAGEMENT'
  AND (
        title LIKE N'%PhÃ¢n viá»‡c%'
        OR title LIKE N'%Giao viá»‡c%'
        OR title LIKE N'%Phan viec%'
        OR title LIKE N'%Giao viec%'
        OR content LIKE N'%PhÃ¢n viá»‡c%'
        OR content LIKE N'%Giao viá»‡c%'
        OR content LIKE N'%Phan viec%'
        OR content LIKE N'%Giao viec%'
      );

IF OBJECT_ID(N'NOTIFICATION_ASSIGNMENT', N'U') IS NOT NULL
BEGIN
    DROP TABLE NOTIFICATION_ASSIGNMENT;
END;

COMMIT TRANSACTION;
