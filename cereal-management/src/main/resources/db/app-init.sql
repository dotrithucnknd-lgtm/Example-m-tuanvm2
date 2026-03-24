-- Unified database bootstrap script for local setup
-- Run order: schema -> migration -> cleanup -> seed

/* ===== SCHEMA ===== */
/* =========================
   1. USER & AUTHORIZATION
========================= */

CREATE TABLE [USER] (
    user_id BIGINT IDENTITY PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    full_name NVARCHAR(100),
    avatar_url NVARCHAR(255),
    status VARCHAR(20),
    partner_id BIGINT NULL,
    created_at DATETIME DEFAULT GETDATE()
);

CREATE TABLE ROLE (
    role_id BIGINT IDENTITY PRIMARY KEY,
    role_code VARCHAR(50) UNIQUE NOT NULL,
    role_name NVARCHAR(100),
    description NVARCHAR(255)
);

CREATE TABLE PERMISSION (
    permission_id BIGINT IDENTITY PRIMARY KEY,
    permission_code VARCHAR(100) UNIQUE NOT NULL,
    permission_name NVARCHAR(100),
    description NVARCHAR(255)
);

CREATE TABLE USER_ROLE (
    user_role_id BIGINT IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    CONSTRAINT FK_USER_ROLE_USER FOREIGN KEY (user_id) REFERENCES [USER](user_id),
    CONSTRAINT FK_USER_ROLE_ROLE FOREIGN KEY (role_id) REFERENCES ROLE(role_id)
);

CREATE TABLE ROLE_PERMISSION (
    role_permission_id BIGINT IDENTITY PRIMARY KEY,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    CONSTRAINT FK_ROLE_PERMISSION_ROLE FOREIGN KEY (role_id) REFERENCES ROLE(role_id),
    CONSTRAINT FK_ROLE_PERMISSION_PERMISSION FOREIGN KEY (permission_id) REFERENCES PERMISSION(permission_id)
);

/* =========================
   2. MASTER DATA
========================= */

CREATE TABLE PRODUCT (
    product_id BIGINT IDENTITY PRIMARY KEY,
    product_code VARCHAR(50) UNIQUE NOT NULL,
    product_name NVARCHAR(100),
    category NVARCHAR(50),
    unit NVARCHAR(20),
    origin NVARCHAR(50),
    status VARCHAR(20)
);

CREATE TABLE PRODUCT_RULE (
    product_id BIGINT PRIMARY KEY,
    max_moisture_percent DECIMAL(5,2),
    pest_sensitive BIT DEFAULT 0,
    shelf_life_level VARCHAR(20), -- Minimal / Strict
    fefo_warning_days INT,
    CONSTRAINT FK_DRY_PRODUCT FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

CREATE TABLE SYSTEM_SETTING (
    setting_id BIGINT IDENTITY PRIMARY KEY,
    group_name NVARCHAR(50) NOT NULL,
    key_name VARCHAR(100) NOT NULL,
    setting_value NVARCHAR(255) NOT NULL,
    data_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    description NVARCHAR(255),
    CONSTRAINT UQ_SYSTEM_SETTING_GROUP_KEY UNIQUE (group_name, key_name)
);

/* =========================
   3. WAREHOUSE & LOCATION
========================= */
CREATE TABLE CLIMATE_ZONE (
    climate_zone_id BIGINT IDENTITY PRIMARY KEY,
    zone_code VARCHAR(50) UNIQUE NOT NULL, -- e.g. HCM, HANOI, CENTRAL
    zone_name NVARCHAR(100),
    description NVARCHAR(255)
);

CREATE TABLE WAREHOUSE (
    warehouse_id BIGINT IDENTITY PRIMARY KEY,
    warehouse_name NVARCHAR(100),
    address NVARCHAR(255),
    climate_zone_id BIGINT NOT NULL,
    condition_type NVARCHAR(50),
    status VARCHAR(20),
    CONSTRAINT FK_WAREHOUSE_CLIMATE FOREIGN KEY (climate_zone_id)
        REFERENCES CLIMATE_ZONE(climate_zone_id)
);


CREATE TABLE STORAGE_ZONE (
    zone_id BIGINT IDENTITY PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    zone_name NVARCHAR(100),
    zone_type VARCHAR(50), -- Normal / Special Dry
    temperature_range NVARCHAR(50),
    humidity_range NVARCHAR(50),
    status VARCHAR(20),
    CONSTRAINT FK_ZONE_WAREHOUSE FOREIGN KEY (warehouse_id)
        REFERENCES WAREHOUSE(warehouse_id)
);


CREATE TABLE STORAGE_LOCATION (
    location_id BIGINT IDENTITY PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    zone_id BIGINT NOT NULL,
    location_code VARCHAR(50),
    parent_id BIGINT NULL,
    [type] VARCHAR(20),
    capacity INT,
    status VARCHAR(20),
    CONSTRAINT FK_LOCATION_WAREHOUSE FOREIGN KEY (warehouse_id) REFERENCES WAREHOUSE(warehouse_id),
    CONSTRAINT FK_LOCATION_ZONE FOREIGN KEY (zone_id) REFERENCES STORAGE_ZONE(zone_id),
    CONSTRAINT FK_LOCATION_PARENT FOREIGN KEY (parent_id) REFERENCES STORAGE_LOCATION(location_id)
);




/* =========================
   4. INVENTORY
========================= */
CREATE TABLE INVENTORY_BATCH (
    batch_id BIGINT IDENTITY PRIMARY KEY,
    product_id BIGINT NOT NULL,
    location_id BIGINT NOT NULL,
    import_detail_id BIGINT NULL,
    batch_code VARCHAR(50),
    quantity INT NOT NULL,
    reserved_quantity INT DEFAULT 0,
    import_date DATE,
    expiry_date DATE,
    status VARCHAR(20),
    issue VARCHAR(30),
    issue_status VARCHAR(30),
    CONSTRAINT FK_BATCH_PRODUCT FOREIGN KEY (product_id)
        REFERENCES PRODUCT(product_id),
    CONSTRAINT FK_BATCH_LOCATION FOREIGN KEY (location_id)
        REFERENCES STORAGE_LOCATION(location_id)
);


CREATE TABLE INVENTORY_TRANSACTION (
    transaction_id BIGINT IDENTITY PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    transaction_type VARCHAR(20),
    quantity INT,
    transaction_date DATETIME DEFAULT GETDATE(),
    note NVARCHAR(255),
    CONSTRAINT FK_TRANSACTION_BATCH FOREIGN KEY (batch_id) REFERENCES INVENTORY_BATCH(batch_id),
    CONSTRAINT FK_TRANSACTION_USER FOREIGN KEY (user_id) REFERENCES [USER](user_id)
);

CREATE TABLE INVENTORY_SNAPSHOT (
    snapshot_id BIGINT IDENTITY PRIMARY KEY,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    total_quantity INT,
    snapshot_date DATE,
    CONSTRAINT FK_SNAPSHOT_PRODUCT FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id),
    CONSTRAINT FK_SNAPSHOT_WAREHOUSE FOREIGN KEY (warehouse_id) REFERENCES WAREHOUSE(warehouse_id)
);

CREATE TABLE INVENTORY_DAMAGE (
    damage_id BIGINT IDENTITY PRIMARY KEY,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    damaged_quantity BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME DEFAULT GETDATE(),
    CONSTRAINT FK_DAMAGE_PRODUCT FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id),
    CONSTRAINT FK_DAMAGE_WAREHOUSE FOREIGN KEY (warehouse_id) REFERENCES WAREHOUSE(warehouse_id),
    CONSTRAINT UQ_DAMAGE_PRODUCT_WAREHOUSE UNIQUE (product_id, warehouse_id)
);

/* =========================
   5. QUALITY CHECK
========================= */

CREATE TABLE QUALITY_CHECK (
    qc_id BIGINT IDENTITY PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    moisture_percent DECIMAL(5,2),
    pest_status VARCHAR(20), -- None / Suspected / Detected
    check_result VARCHAR(20), -- Passed / Rejected
    checked_by BIGINT NOT NULL,
    checked_at DATETIME DEFAULT GETDATE(),
    note NVARCHAR(255),
    CONSTRAINT FK_QC_BATCH FOREIGN KEY (batch_id) REFERENCES INVENTORY_BATCH(batch_id),
    CONSTRAINT FK_QC_USER FOREIGN KEY (checked_by) REFERENCES [USER](user_id)
);

/* =========================
   6. PARTNER & ORDER
========================= */

CREATE TABLE PARTNER (
    partner_id BIGINT IDENTITY PRIMARY KEY,
    partner_type VARCHAR(20),
    partner_name NVARCHAR(100),
    contact_info NVARCHAR(255),
    status VARCHAR(20)
);

ALTER TABLE [USER]
ADD CONSTRAINT FK_USER_PARTNER
FOREIGN KEY (partner_id) REFERENCES PARTNER(partner_id);

CREATE TABLE IMPORT_EXPORT_ORDER (
    order_id BIGINT IDENTITY PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    order_type VARCHAR(20),
    order_date DATE,
    status VARCHAR(20),
    CONSTRAINT FK_ORDER_PARTNER FOREIGN KEY (partner_id) REFERENCES PARTNER(partner_id),
    CONSTRAINT FK_ORDER_USER FOREIGN KEY (user_id) REFERENCES [USER](user_id)
);

CREATE TABLE ORDER_ITEM (
    order_item_id BIGINT IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT,
    unit_price DECIMAL(18,2),
    CONSTRAINT FK_ORDER_ITEM_ORDER FOREIGN KEY (order_id) REFERENCES IMPORT_EXPORT_ORDER(order_id),
    CONSTRAINT FK_ORDER_ITEM_PRODUCT FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

CREATE TABLE EXPORT_ORDER (
    id BIGINT IDENTITY PRIMARY KEY,
    export_code VARCHAR(50) NOT NULL,
    partner_name NVARCHAR(100),
    warehouse_name NVARCHAR(100),
    warehouse_id BIGINT NULL,
    destination_country VARCHAR(2),
    transport_mode VARCHAR(20),
    incoterm VARCHAR(10),
    export_date DATE,
    assigned_to BIGINT NULL,
    total_quantity INT,
    status VARCHAR(20) NOT NULL,
    created_date DATETIME2 NOT NULL,
    created_by NVARCHAR(100),
    CONSTRAINT FK_EXPORT_ORDER_ASSIGNEE FOREIGN KEY (assigned_to) REFERENCES [USER](user_id),
    CONSTRAINT FK_EXPORT_ORDER_WAREHOUSE FOREIGN KEY (warehouse_id) REFERENCES WAREHOUSE(warehouse_id)
);

CREATE TABLE EXPORT_ORDER_ITEM (
    id BIGINT IDENTITY PRIMARY KEY,
    export_order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    hs_code VARCHAR(12),
    eccn_code VARCHAR(20),
    CONSTRAINT FK_EXPORT_ORDER_ITEM_PRODUCT FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id),
    CONSTRAINT FK_EXPORT_ORDER_ITEM_ORDER FOREIGN KEY (export_order_id) REFERENCES EXPORT_ORDER(id)
);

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

CREATE TABLE EXPORT_COMPLIANCE_ISSUE (
    id BIGINT IDENTITY PRIMARY KEY,
    export_order_id BIGINT NOT NULL,
    check_type VARCHAR(30) NOT NULL,
    reason_code VARCHAR(80) NOT NULL,
    reason_message NVARCHAR(500) NOT NULL,
    assignee_user_id BIGINT NOT NULL,
    sla_due_at DATETIME2 NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT FK_EXPORT_COMPLIANCE_ISSUE_ORDER FOREIGN KEY (export_order_id) REFERENCES EXPORT_ORDER(id),
    CONSTRAINT FK_EXPORT_COMPLIANCE_ISSUE_ASSIGNEE FOREIGN KEY (assignee_user_id) REFERENCES [USER](user_id)
);

CREATE TABLE EXPORT_SAVED_VIEW (
    id BIGINT IDENTITY PRIMARY KEY,
    username NVARCHAR(100) NOT NULL,
    role_code VARCHAR(30) NOT NULL,
    view_name NVARCHAR(100) NOT NULL,
    status_filter VARCHAR(30),
    risk_level_filter VARCHAR(20),
    country_filter VARCHAR(2),
    missing_doc_filter BIT,
    overdue_sla_filter BIT,
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);

CREATE TABLE IMPORT_ORDER (
    import_id BIGINT IDENTITY PRIMARY KEY,
    warehouse_id BIGINT NOT NULL,
    import_date DATE NOT NULL,
    supplier_name NVARCHAR(100) NOT NULL,
    invoice_number VARCHAR(50) NOT NULL,
    zone NVARCHAR(50) NOT NULL,
    shelf NVARCHAR(50) NOT NULL,
    position NVARCHAR(50) NOT NULL,
    receive_date DATE NOT NULL,
    received_by NVARCHAR(100),
    description NVARCHAR(MAX),
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    CONSTRAINT FK_IMPORT_ORDER_WAREHOUSE FOREIGN KEY (warehouse_id) REFERENCES WAREHOUSE(warehouse_id)
);

CREATE TABLE IMPORT_DETAIL (
    import_detail_id BIGINT IDENTITY PRIMARY KEY,
    import_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    batch_code VARCHAR(50),
    quantity INT NOT NULL,
    unit NVARCHAR(20),
    manufacturing_date DATE,
    expiry_date DATE,
    quality NVARCHAR(50),
    notes NVARCHAR(MAX),
    CONSTRAINT FK_IMPORT_DETAIL_IMPORT FOREIGN KEY (import_id) REFERENCES IMPORT_ORDER(import_id),
    CONSTRAINT FK_IMPORT_DETAIL_PRODUCT FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

ALTER TABLE INVENTORY_BATCH
ADD CONSTRAINT FK_BATCH_IMPORT_DETAIL
FOREIGN KEY (import_detail_id) REFERENCES IMPORT_DETAIL(import_detail_id);

/* =========================
   7. KITTING
========================= */

CREATE TABLE KITTING_ORDER (
    kitting_order_id BIGINT IDENTITY PRIMARY KEY,
    order_type VARCHAR(20), -- Create / Break
    output_product_id BIGINT,
    quantity INT,
    created_by BIGINT,
    created_at DATETIME DEFAULT GETDATE(),
    status VARCHAR(20),
    CONSTRAINT FK_KIT_PRODUCT FOREIGN KEY (output_product_id) REFERENCES PRODUCT(product_id),
    CONSTRAINT FK_KIT_USER FOREIGN KEY (created_by) REFERENCES [USER](user_id)
);

CREATE TABLE KITTING_ORDER_ITEM (
    item_id BIGINT IDENTITY PRIMARY KEY,
    kitting_order_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    quantity INT,
    CONSTRAINT FK_KIT_ITEM_ORDER FOREIGN KEY (kitting_order_id) REFERENCES KITTING_ORDER(kitting_order_id),
    CONSTRAINT FK_KIT_ITEM_BATCH FOREIGN KEY (batch_id) REFERENCES INVENTORY_BATCH(batch_id)
);

/* =========================
   8. WEATHER, ALERT & NOTIFICATION
========================= */

CREATE TABLE NOTIFICATION (
    id BIGINT IDENTITY PRIMARY KEY,
    title NVARCHAR(255) NOT NULL,
    content NVARCHAR(MAX) NOT NULL,
    type VARCHAR(20) NOT NULL, -- SYSTEM / MANAGEMENT / CRITICAL
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    target_role VARCHAR(30),
    read_by BIGINT NULL,
    read_at DATETIME2 NULL,
    processed_by BIGINT NULL,
    processed_at DATETIME2 NULL,
    digest_key VARCHAR(120),
    source_type VARCHAR(50),
    source_id BIGINT
);

CREATE TABLE WEATHER_DATA (
    weather_id BIGINT IDENTITY PRIMARY KEY,
    climate_zone_id BIGINT NOT NULL,
    temperature DECIMAL(5,2),
    humidity DECIMAL(5,2),
    weather_condition NVARCHAR(50),
    data_source VARCHAR(50), -- API / Manual
    recorded_at DATETIME DEFAULT GETDATE(),
    CONSTRAINT FK_WEATHER_CLIMATE FOREIGN KEY (climate_zone_id)
        REFERENCES CLIMATE_ZONE(climate_zone_id)
);


CREATE TABLE SYSTEM_ALERT (
    alert_id BIGINT IDENTITY PRIMARY KEY,
    alert_type VARCHAR(50), -- WEATHER / INVENTORY / QUALITY / SECURITY
    reference_table VARCHAR(50), -- INVENTORY_BATCH / QUALITY_CHECK / CLIMATE_ZONE
    reference_id BIGINT,
    message NVARCHAR(255),
    severity VARCHAR(20), -- LOW / MEDIUM / HIGH / CRITICAL
    status VARCHAR(20), -- OPEN / ACKNOWLEDGED / RESOLVED
    created_at DATETIME DEFAULT GETDATE(),
    processed_by BIGINT NULL,
    processed_at DATETIME NULL,
    CONSTRAINT FK_ALERT_USER FOREIGN KEY (processed_by)
        REFERENCES [USER](user_id)
);

ALTER TABLE SYSTEM_ALERT
ADD CONSTRAINT CK_ALERT_SEVERITY
CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL'));


/* =========================
   9. AUDIT LOG
========================= */

CREATE TABLE audit_log (
    audit_id BIGINT IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    action NVARCHAR(50),
    entity_name NVARCHAR(100),
    entity_id BIGINT,
    old_value NVARCHAR(MAX),
    new_value NVARCHAR(MAX),
    ip_address NVARCHAR(45),
    created_at DATETIME2 DEFAULT SYSDATETIME(),
    warning_ignored BIT NOT NULL DEFAULT 0,
    warning_ignored_by BIGINT NULL,
    warning_ignored_at DATETIME2 NULL,
    CONSTRAINT FK_AUDIT_USER FOREIGN KEY (user_id) REFERENCES [USER](user_id),
    CONSTRAINT FK_AUDIT_WARNING_IGNORED_BY FOREIGN KEY (warning_ignored_by) REFERENCES [USER](user_id)
);

/* ===== MASTER MIGRATION ===== */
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
        title LIKE N'%PhÃƒÂ¢n viÃ¡Â»â€¡c%'
        OR title LIKE N'%Giao viÃ¡Â»â€¡c%'
        OR title LIKE N'%Phan viec%'
        OR title LIKE N'%Giao viec%'
        OR content LIKE N'%PhÃƒÂ¢n viÃ¡Â»â€¡c%'
        OR content LIKE N'%Giao viÃ¡Â»â€¡c%'
        OR content LIKE N'%Phan viec%'
        OR content LIKE N'%Giao viec%'
      );

IF OBJECT_ID(N'NOTIFICATION_ASSIGNMENT', N'U') IS NOT NULL
BEGIN
    DROP TABLE NOTIFICATION_ASSIGNMENT;
END;

COMMIT TRANSACTION;

/* ===== CLEANUP ===== */
/* Cleanup legacy notification assignment data and table (SQL Server). */

BEGIN TRANSACTION;

/* 1) Remove legacy assignment records if table still exists. */
IF OBJECT_ID(N'NOTIFICATION_ASSIGNMENT', N'U') IS NOT NULL
BEGIN
    DELETE FROM NOTIFICATION_ASSIGNMENT;
END;

/* 2) Remove audit logs created by assignment feature. */
DELETE FROM AUDIT_LOG
WHERE action = 'ASSIGN_NOTIFICATION'
  AND entity_name = 'NOTIFICATION';

/* 3) Remove notifications that are clearly assignment-related (legacy). */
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

/* 4) Drop assignment table if present. */
IF OBJECT_ID(N'NOTIFICATION_ASSIGNMENT', N'U') IS NOT NULL
BEGIN
    DROP TABLE NOTIFICATION_ASSIGNMENT;
END;

COMMIT TRANSACTION;

/* ===== LOCAL SEED ===== */
/* Local seed data for localhost testing */

/* ========================================
   MIGRATION: Add Product Approval System (RUN FIRST!)
   ======================================== */

/* Add new columns to product table for approval workflow */
IF COL_LENGTH('[product]', 'approval_status') IS NULL
BEGIN
    ALTER TABLE [product] 
    ADD 
        [approval_status] VARCHAR(20) DEFAULT 'APPROVED',
        [image_path] NVARCHAR(500),
        [created_by] BIGINT,
        [created_date] DATETIME2 DEFAULT GETDATE();
    
    PRINT 'Added approval_status, image_path, created_by, created_date columns to product table';
END;

/* Create index for faster approval status queries */
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'idx_product_approval_status')
BEGIN
    CREATE INDEX idx_product_approval_status ON [product]([approval_status]);
    PRINT 'Created idx_product_approval_status index';
END;

/* Update existing products to have APPROVED status */
UPDATE [product]
SET [approval_status] = 'APPROVED'
WHERE [approval_status] IS NULL;

PRINT 'Product Approval System migration completed successfully!';
GO

/* 1) Roles */
IF NOT EXISTS (SELECT 1 FROM ROLE WHERE role_code = 'ADMIN')
BEGIN
    INSERT INTO ROLE(role_code, role_name, description)
    VALUES ('ADMIN', N'Administrator', N'Full system access');
END;

IF NOT EXISTS (SELECT 1 FROM ROLE WHERE role_code = 'WAREHOUSE_MANAGER')
BEGIN
    INSERT INTO ROLE(role_code, role_name, description)
    VALUES ('WAREHOUSE_MANAGER', N'Warehouse Manager', N'Approve and complete export orders');
END;

IF NOT EXISTS (SELECT 1 FROM ROLE WHERE role_code = 'WAREHOUSE_STAFF')
BEGIN
    INSERT INTO ROLE(role_code, role_name, description)
    VALUES ('WAREHOUSE_STAFF', N'Warehouse Staff', N'Create import/export orders');
END;

IF NOT EXISTS (SELECT 1 FROM ROLE WHERE role_code = 'PARTNER')
BEGIN
    INSERT INTO ROLE(role_code, role_name, description)
    VALUES ('PARTNER', N'Partner', N'External partner role');
END;

/* 2) Users */
IF COL_LENGTH('[USER]', 'avatar_url') IS NULL
BEGIN
    ALTER TABLE [USER]
    ADD avatar_url NVARCHAR(255) NULL;
END;

IF NOT EXISTS (SELECT 1 FROM [USER] WHERE username = 'admin')
BEGIN
    INSERT INTO [USER](username, password, email, full_name, status)
    VALUES ('admin', '$2a$10$lJhoUeu4nT3ZNoFvDr81Me0vpgvrQ/35jMl8q6tPl.MUCqFIooX0S', 'admin@gmail.com', N'Local Admin', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM [USER] WHERE username = 'manager')
BEGIN
    INSERT INTO [USER](username, password, email, full_name, status)
    VALUES ('manager', '$2a$10$O/P5hdhQf0fTCaRiZ6Ah9u/qgCI8rtXuhXMv4qlRWMSelACjdJMCe', 'manager@gmail.com', N'Local Manager', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM [USER] WHERE username = 'staff')
BEGIN
    INSERT INTO [USER](username, password, email, full_name, status)
    VALUES ('staff', '$2a$10$cWtmxib.SR24xTMf1UPq3eZ98Za74/L04k.WKU8Jc9nQQR5zMvZ3m', 'staff@gmail.com', N'Local Staff', 'ACTIVE');
END;

/* 3) User-role mapping */
IF NOT EXISTS (
    SELECT 1
    FROM USER_ROLE ur
    JOIN [USER] u ON ur.user_id = u.user_id
    JOIN ROLE r ON ur.role_id = r.role_id
    WHERE u.username = 'admin' AND r.role_code = 'ADMIN'
)
BEGIN
    INSERT INTO USER_ROLE(user_id, role_id)
    SELECT u.user_id, r.role_id
    FROM [USER] u
    JOIN ROLE r ON r.role_code = 'ADMIN'
    WHERE u.username = 'admin';
END;

IF NOT EXISTS (
    SELECT 1
    FROM USER_ROLE ur
    JOIN [USER] u ON ur.user_id = u.user_id
    JOIN ROLE r ON ur.role_id = r.role_id
    WHERE u.username = 'manager' AND r.role_code = 'WAREHOUSE_MANAGER'
)
BEGIN
    INSERT INTO USER_ROLE(user_id, role_id)
    SELECT u.user_id, r.role_id
    FROM [USER] u
    JOIN ROLE r ON r.role_code = 'WAREHOUSE_MANAGER'
    WHERE u.username = 'manager';
END;

IF NOT EXISTS (
    SELECT 1
    FROM USER_ROLE ur
    JOIN [USER] u ON ur.user_id = u.user_id
    JOIN ROLE r ON ur.role_id = r.role_id
    WHERE u.username = 'staff' AND r.role_code = 'WAREHOUSE_STAFF'
)
BEGIN
    INSERT INTO USER_ROLE(user_id, role_id)
    SELECT u.user_id, r.role_id
    FROM [USER] u
    JOIN ROLE r ON r.role_code = 'WAREHOUSE_STAFF'
    WHERE u.username = 'staff';
END;

/* 4) Master data for import/export */
IF NOT EXISTS (SELECT 1 FROM CLIMATE_ZONE WHERE zone_code = 'HN')
BEGIN
    INSERT INTO CLIMATE_ZONE(zone_code, zone_name, description)
    VALUES ('HN', N'Ha Noi', N'Northern climate zone');
END;

IF NOT EXISTS (SELECT 1 FROM WAREHOUSE WHERE warehouse_name = N'Kho Ha Noi A')
BEGIN
    INSERT INTO WAREHOUSE(warehouse_name, address, climate_zone_id, condition_type, status)
    SELECT N'Kho Ha Noi A', N'Ha Noi', cz.climate_zone_id, N'Normal', 'ACTIVE'
    FROM CLIMATE_ZONE cz
    WHERE cz.zone_code = 'HN';
END;

IF NOT EXISTS (SELECT 1 FROM WAREHOUSE WHERE warehouse_name = N'Kho Ha Noi B')
BEGIN
    INSERT INTO WAREHOUSE(warehouse_name, address, climate_zone_id, condition_type, status)
    SELECT N'Kho Ha Noi B', N'Ha Noi', cz.climate_zone_id, N'Special Dry', 'ACTIVE'
    FROM CLIMATE_ZONE cz
    WHERE cz.zone_code = 'HN';
END;

IF NOT EXISTS (SELECT 1 FROM PARTNER WHERE partner_name = N'Cong ty An Phat')
BEGIN
    INSERT INTO PARTNER(partner_type, partner_name, contact_info, status)
    VALUES ('CUSTOMER', N'Cong ty An Phat', N'contact@anphat.test', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PARTNER WHERE partner_name = N'Cong ty Minh Chau')
BEGIN
    INSERT INTO PARTNER(partner_type, partner_name, contact_info, status)
    VALUES ('CUSTOMER', N'Cong ty Minh Chau', N'contact@minhchau.test', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'RICE-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('RICE-01', N'G?o ST25', N'Grain', N'KG', N'VN', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'CORN-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('CORN-01', N'B?p h?t khô', N'Grain', N'KG', N'VN', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'WHEAT-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('WHEAT-01', N'Lúa mì', N'Grain', N'KG', N'AU', 'ACTIVE');
END;

/* 4.1) Extra products for public listing */
DECLARE @ExtraProductSeed TABLE (
    product_code VARCHAR(50),
    product_name NVARCHAR(100),
    category NVARCHAR(50),
    unit NVARCHAR(20),
    origin NVARCHAR(50),
    status VARCHAR(20)
);

INSERT INTO @ExtraProductSeed(product_code, product_name, category, unit, origin, status)
VALUES
    ('RICE-02', N'G?o tr?ng thu?ng', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-03', N'G?o thom jasmine', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-04', N'G?o l?t', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-05', N'G?o n?p', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-06', N'G?o t?m', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-07', N'G?o basmati', N'Grain', N'KG', N'IN', 'ACTIVE'),
    ('RICE-08', N'G?o sushi (japonica)', N'Grain', N'KG', N'JP', 'ACTIVE'),
    ('RICE-09', N'N?p cái hoa vàng', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-10', N'G?o t?m s?y khô', N'Grain', N'KG', N'VN', 'ACTIVE'),

    ('WHEAT-02', N'Lúa mì nguyên h?t', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('WHEAT-03', N'Lúa mì xay thô (cracked wheat)', N'Grain', N'KG', N'VN', 'ACTIVE'),

    ('FLOUR-01', N'B?t mì da d?ng', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-02', N'B?t mì nguyên cám', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-03', N'B?t mì s? 8 (bánh ng?t)', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-04', N'B?t mì s? 11 (bánh mì)', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-05', N'B?t mì s? 13 (mì s?i)', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-06', N'B?t semolina', N'Flour', N'KG', N'IT', 'ACTIVE'),
    ('FLOUR-07', N'B?t y?n m?ch', N'Flour', N'KG', N'VN', 'ACTIVE'),

    ('NOODLE-01', N'Mì gói an li?n', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-02', N'Mì tr?ng', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-03', N'Mì s?i khô (mì Ý spaghetti)', N'Noodle', N'PACK', N'IT', 'ACTIVE'),
    ('NOODLE-04', N'Mì nui', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-05', N'Bún khô', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-06', N'Mi?n dong', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-07', N'Ph? khô', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-08', N'H? ti?u khô', N'Noodle', N'PACK', N'VN', 'ACTIVE'),

    ('DRY-01', N'N?m huong khô', N'Dry', N'KG', N'VN', 'ACTIVE'),
    ('DRY-02', N'M?c nhi khô', N'Dry', N'KG', N'VN', 'ACTIVE'),
    ('BEAN-01', N'Ð?u xanh khô', N'Dry', N'KG', N'VN', 'ACTIVE');

INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
SELECT s.product_code, s.product_name, s.category, s.unit, s.origin, s.status
FROM @ExtraProductSeed s
WHERE NOT EXISTS (
    SELECT 1
    FROM PRODUCT p
    WHERE p.product_code = s.product_code
);

/* 4.2) Normalize product names to Vietnamese with diacritics */
DECLARE @ProductNameFix TABLE (
    product_code VARCHAR(50),
    product_name NVARCHAR(100)
);

INSERT INTO @ProductNameFix(product_code, product_name)
VALUES
    ('RICE-01', N'G?o ST25'),
    ('CORN-01', N'B?p h?t khô'),
    ('WHEAT-01', N'Lúa mì'),

    ('RICE-02', N'G?o tr?ng thu?ng'),
    ('RICE-03', N'G?o thom jasmine'),
    ('RICE-04', N'G?o l?t'),
    ('RICE-05', N'G?o n?p'),
    ('RICE-06', N'G?o t?m'),
    ('RICE-07', N'G?o basmati'),
    ('RICE-08', N'G?o sushi (japonica)'),
    ('RICE-09', N'N?p cái hoa vàng'),
    ('RICE-10', N'G?o t?m s?y khô'),

    ('WHEAT-02', N'Lúa mì nguyên h?t'),
    ('WHEAT-03', N'Lúa mì xay thô (cracked wheat)'),

    ('FLOUR-01', N'B?t mì da d?ng'),
    ('FLOUR-02', N'B?t mì nguyên cám'),
    ('FLOUR-03', N'B?t mì s? 8 (bánh ng?t)'),
    ('FLOUR-04', N'B?t mì s? 11 (bánh mì)'),
    ('FLOUR-05', N'B?t mì s? 13 (mì s?i)'),
    ('FLOUR-06', N'B?t semolina'),
    ('FLOUR-07', N'B?t y?n m?ch'),

    ('NOODLE-01', N'Mì gói an li?n'),
    ('NOODLE-02', N'Mì tr?ng'),
    ('NOODLE-03', N'Mì s?i khô (mì Ý spaghetti)'),
    ('NOODLE-04', N'Mì nui'),
    ('NOODLE-05', N'Bún khô'),
    ('NOODLE-06', N'Mi?n dong'),
    ('NOODLE-07', N'Ph? khô'),
    ('NOODLE-08', N'H? ti?u khô'),

    ('DRY-01', N'N?m huong khô'),
    ('DRY-02', N'M?c nhi khô'),
    ('BEAN-01', N'Ð?u xanh khô');

UPDATE p
SET p.product_name = f.product_name
FROM PRODUCT p
JOIN @ProductNameFix f ON f.product_code = p.product_code;

/* 5) Inventory snapshot for export completion tests */
IF NOT EXISTS (
    SELECT 1
    FROM INVENTORY_SNAPSHOT s
    JOIN PRODUCT p ON s.product_id = p.product_id
    JOIN WAREHOUSE w ON s.warehouse_id = w.warehouse_id
    WHERE p.product_code = 'RICE-01' AND w.warehouse_name = N'Kho Ha Noi A'
)
BEGIN
    INSERT INTO INVENTORY_SNAPSHOT(product_id, warehouse_id, total_quantity, snapshot_date)
    SELECT p.product_id, w.warehouse_id, 1000, CAST(GETDATE() AS DATE)
    FROM PRODUCT p
    JOIN WAREHOUSE w ON w.warehouse_name = N'Kho Ha Noi A'
    WHERE p.product_code = 'RICE-01';
END;

IF NOT EXISTS (
    SELECT 1
    FROM INVENTORY_SNAPSHOT s
    JOIN PRODUCT p ON s.product_id = p.product_id
    JOIN WAREHOUSE w ON s.warehouse_id = w.warehouse_id
    WHERE p.product_code = 'CORN-01' AND w.warehouse_name = N'Kho Ha Noi A'
)
BEGIN
    INSERT INTO INVENTORY_SNAPSHOT(product_id, warehouse_id, total_quantity, snapshot_date)
    SELECT p.product_id, w.warehouse_id, 800, CAST(GETDATE() AS DATE)
    FROM PRODUCT p
    JOIN WAREHOUSE w ON w.warehouse_name = N'Kho Ha Noi A'
    WHERE p.product_code = 'CORN-01';
END;

IF NOT EXISTS (
    SELECT 1
    FROM INVENTORY_SNAPSHOT s
    JOIN PRODUCT p ON s.product_id = p.product_id
    JOIN WAREHOUSE w ON s.warehouse_id = w.warehouse_id
    WHERE p.product_code = 'WHEAT-01' AND w.warehouse_name = N'Kho Ha Noi B'
)
BEGIN
    INSERT INTO INVENTORY_SNAPSHOT(product_id, warehouse_id, total_quantity, snapshot_date)
    SELECT p.product_id, w.warehouse_id, 600, CAST(GETDATE() AS DATE)
    FROM PRODUCT p
    JOIN WAREHOUSE w ON w.warehouse_name = N'Kho Ha Noi B'
    WHERE p.product_code = 'WHEAT-01';
END;

/* 6) Notification sample data */
IF NOT EXISTS (
    SELECT 1
    FROM NOTIFICATION
    WHERE title = N'Thông báo h? th?ng'
      AND content = N'H? th?ng dã s?n sàng cho phiên làm vi?c hôm nay.'
)
BEGIN
    INSERT INTO NOTIFICATION(title, content, type, created_at)
    VALUES (
        N'Thông báo h? th?ng',
        N'H? th?ng dã s?n sàng cho phiên làm vi?c hôm nay.',
        'SYSTEM',
        SYSDATETIME()
    );
END;

/* 7) Audit log sample data */
IF NOT EXISTS (
    SELECT 1
    FROM AUDIT_LOG a
    JOIN [USER] u ON u.user_id = a.user_id
    WHERE u.username = 'manager'
      AND a.action = 'CREATE_IMPORT'
      AND a.entity_name = 'IMPORT_ORDER'
)
BEGIN
    INSERT INTO AUDIT_LOG(user_id, action, entity_name, entity_id, old_value, new_value, ip_address, created_at)
    SELECT
        u.user_id,
        'CREATE_IMPORT',
        'IMPORT_ORDER',
        NULL,
        NULL,
        N'warehouse=Kho Ha Noi A; supplier=Cong ty An Phat; invoice=INV-LOCAL-001',
        '192.168.1.10',
        DATEADD(MINUTE, -60, SYSDATETIME())
    FROM [USER] u
    WHERE u.username = 'manager';
END;

IF NOT EXISTS (
    SELECT 1
    FROM AUDIT_LOG a
    JOIN [USER] u ON u.user_id = a.user_id
    WHERE u.username = 'staff'
      AND a.action = 'UPDATE_EXPORT_STATUS'
      AND a.entity_name = 'EXPORT_ORDER'
)
BEGIN
    INSERT INTO AUDIT_LOG(user_id, action, entity_name, entity_id, old_value, new_value, ip_address, created_at)
    SELECT
        u.user_id,
        'UPDATE_EXPORT_STATUS',
        'EXPORT_ORDER',
        NULL,
        'status=DRAFT',
        'status=APPROVED',
        '192.168.1.20',
        DATEADD(MINUTE, -30, SYSDATETIME())
    FROM [USER] u
    WHERE u.username = 'staff';
END;

/* 9) Import orders sample data for button testing */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-001')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-01', N'Supplier An Phat', 'IMP-TST-001', N'ZONE-A', N'SHELF-1', N'P1',
           '2026-03-01', 'staff', N'Test CREATED order 1', 'CREATED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-002')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-02', N'Supplier Minh Chau', 'IMP-TST-002', N'ZONE-A', N'SHELF-2', N'P2',
           '2026-03-02', 'staff', N'Test CREATED order 2', 'CREATED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-003')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-03', N'Supplier Wheat Corp', 'IMP-TST-003', N'ZONE-B', N'SHELF-1', N'P3',
           '2026-03-03', 'staff', N'Test CREATED order 3', 'CREATED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-004')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-04', N'Supplier An Phat', 'IMP-TST-004', N'ZONE-A', N'SHELF-3', N'P4',
           '2026-03-04', 'manager', N'Test PROCESSING order 1', 'PROCESSING'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-005')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-04', N'Supplier Minh Chau', 'IMP-TST-005', N'ZONE-A', N'SHELF-4', N'P5',
           '2026-03-04', 'manager', N'Test PROCESSING order 2', 'PROCESSING'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-006')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-05', N'Supplier Wheat Corp', 'IMP-TST-006', N'ZONE-B', N'SHELF-2', N'P6',
           '2026-03-05', 'manager', N'Test PROCESSING order 3', 'PROCESSING'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-007')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-05', N'Supplier Corn Hub', 'IMP-TST-007', N'ZONE-B', N'SHELF-3', N'P7',
           '2026-03-05', 'manager', N'Test PROCESSING order 4', 'PROCESSING'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-008')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-06', N'Supplier An Phat', 'IMP-TST-008', N'ZONE-A', N'SHELF-5', N'P8',
           '2026-03-06', 'manager', N'Test COMPLETED order 1', 'COMPLETED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-009')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-06', N'Supplier Minh Chau', 'IMP-TST-009', N'ZONE-A', N'SHELF-6', N'P9',
           '2026-03-06', 'manager', N'Test COMPLETED order 2', 'COMPLETED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-010')
BEGIN
    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT w.warehouse_id, '2026-03-07', N'Supplier Wheat Corp', 'IMP-TST-010', N'ZONE-B', N'SHELF-4', N'P10',
           '2026-03-07', 'manager', N'Test COMPLETED order 3', 'COMPLETED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-001'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-001', 120, N'KG', '2026-01-10', '2027-01-10', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'RICE-01'
    WHERE io.invoice_number = 'IMP-TST-001';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-002'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-002', 90, N'KG', '2026-01-12', '2027-01-12', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'CORN-01'
    WHERE io.invoice_number = 'IMP-TST-002';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-003'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-003', 60, N'KG', '2026-01-15', '2027-01-15', N'CHECK', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'WHEAT-01'
    WHERE io.invoice_number = 'IMP-TST-003';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-004'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-004', 140, N'KG', '2026-01-18', '2027-01-18', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'RICE-01'
    WHERE io.invoice_number = 'IMP-TST-004';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-005'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-005', 110, N'KG', '2026-01-20', '2027-01-20', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'CORN-01'
    WHERE io.invoice_number = 'IMP-TST-005';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-006'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-006', 80, N'KG', '2026-01-22', '2027-01-22', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'WHEAT-01'
    WHERE io.invoice_number = 'IMP-TST-006';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-007'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-007', 70, N'KG', '2026-01-25', '2027-01-25', N'CHECK', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'CORN-01'
    WHERE io.invoice_number = 'IMP-TST-007';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-008'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-008', 130, N'KG', '2026-01-27', '2027-01-27', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'RICE-01'
    WHERE io.invoice_number = 'IMP-TST-008';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-009'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-009', 95, N'KG', '2026-01-28', '2027-01-28', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'CORN-01'
    WHERE io.invoice_number = 'IMP-TST-009';
END;

IF NOT EXISTS (
    SELECT 1
    FROM IMPORT_DETAIL d
    JOIN IMPORT_ORDER io ON io.import_id = d.import_id
    WHERE io.invoice_number = 'IMP-TST-010'
)
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-010', 85, N'KG', '2026-01-30', '2027-01-30', N'PASS', N'Test detail'
    FROM IMPORT_ORDER io
    JOIN PRODUCT p ON p.product_code = 'WHEAT-01'
    WHERE io.invoice_number = 'IMP-TST-010';
END;

/* 10) Add 15 more import orders for button testing (5 per status) */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'IMP-TST-011')
BEGIN
    DECLARE @ImportSeed TABLE (
        invoice_number VARCHAR(20),
        warehouse_name NVARCHAR(100),
        import_date DATE,
        receive_date DATE,
        supplier_name NVARCHAR(100),
        zone NVARCHAR(50),
        shelf NVARCHAR(50),
        position NVARCHAR(50),
        received_by NVARCHAR(100),
        description NVARCHAR(200),
        status VARCHAR(20),
        product_code VARCHAR(20),
        batch_code VARCHAR(50),
        quantity INT,
        unit NVARCHAR(20),
        manufacturing_date DATE,
        expiry_date DATE,
        quality NVARCHAR(50),
        notes NVARCHAR(200)
    );

    INSERT INTO @ImportSeed VALUES
    ('IMP-TST-011', N'Kho Ha Noi A', '2026-03-08', '2026-03-08', N'Supplier An Phat', N'ZONE-A', N'SHELF-11', N'P11', 'staff', N'Test CREATED order 4', 'CREATED', 'RICE-01', 'BATCH-011', 100, N'KG', '2026-02-01', '2027-02-01', N'PASS', N'Test detail'),
    ('IMP-TST-012', N'Kho Ha Noi A', '2026-03-08', '2026-03-08', N'Supplier Minh Chau', N'ZONE-A', N'SHELF-12', N'P12', 'staff', N'Test CREATED order 5', 'CREATED', 'CORN-01', 'BATCH-012', 95, N'KG', '2026-02-02', '2027-02-02', N'PASS', N'Test detail'),
    ('IMP-TST-013', N'Kho Ha Noi B', '2026-03-09', '2026-03-09', N'Supplier Wheat Corp', N'ZONE-B', N'SHELF-13', N'P13', 'staff', N'Test CREATED order 6', 'CREATED', 'WHEAT-01', 'BATCH-013', 88, N'KG', '2026-02-03', '2027-02-03', N'CHECK', N'Test detail'),
    ('IMP-TST-014', N'Kho Ha Noi A', '2026-03-09', '2026-03-09', N'Supplier Corn Hub', N'ZONE-A', N'SHELF-14', N'P14', 'staff', N'Test CREATED order 7', 'CREATED', 'CORN-01', 'BATCH-014', 105, N'KG', '2026-02-04', '2027-02-04', N'PASS', N'Test detail'),
    ('IMP-TST-015', N'Kho Ha Noi B', '2026-03-10', '2026-03-10', N'Supplier An Phat', N'ZONE-B', N'SHELF-15', N'P15', 'staff', N'Test CREATED order 8', 'CREATED', 'RICE-01', 'BATCH-015', 92, N'KG', '2026-02-05', '2027-02-05', N'PASS', N'Test detail'),

    ('IMP-TST-016', N'Kho Ha Noi A', '2026-03-10', '2026-03-10', N'Supplier Minh Chau', N'ZONE-A', N'SHELF-16', N'P16', 'manager', N'Test PROCESSING order 5', 'PROCESSING', 'RICE-01', 'BATCH-016', 130, N'KG', '2026-02-06', '2027-02-06', N'PASS', N'Test detail'),
    ('IMP-TST-017', N'Kho Ha Noi A', '2026-03-11', '2026-03-11', N'Supplier Wheat Corp', N'ZONE-A', N'SHELF-17', N'P17', 'manager', N'Test PROCESSING order 6', 'PROCESSING', 'WHEAT-01', 'BATCH-017', 115, N'KG', '2026-02-07', '2027-02-07', N'PASS', N'Test detail'),
    ('IMP-TST-018', N'Kho Ha Noi B', '2026-03-11', '2026-03-11', N'Supplier Corn Hub', N'ZONE-B', N'SHELF-18', N'P18', 'manager', N'Test PROCESSING order 7', 'PROCESSING', 'CORN-01', 'BATCH-018', 122, N'KG', '2026-02-08', '2027-02-08', N'CHECK', N'Test detail'),
    ('IMP-TST-019', N'Kho Ha Noi B', '2026-03-12', '2026-03-12', N'Supplier An Phat', N'ZONE-B', N'SHELF-19', N'P19', 'manager', N'Test PROCESSING order 8', 'PROCESSING', 'RICE-01', 'BATCH-019', 118, N'KG', '2026-02-09', '2027-02-09', N'PASS', N'Test detail'),
    ('IMP-TST-020', N'Kho Ha Noi A', '2026-03-12', '2026-03-12', N'Supplier Minh Chau', N'ZONE-A', N'SHELF-20', N'P20', 'manager', N'Test PROCESSING order 9', 'PROCESSING', 'CORN-01', 'BATCH-020', 126, N'KG', '2026-02-10', '2027-02-10', N'PASS', N'Test detail'),

    ('IMP-TST-021', N'Kho Ha Noi A', '2026-03-13', '2026-03-13', N'Supplier Wheat Corp', N'ZONE-A', N'SHELF-21', N'P21', 'manager', N'Test COMPLETED order 4', 'COMPLETED', 'WHEAT-01', 'BATCH-021', 98, N'KG', '2026-02-11', '2027-02-11', N'PASS', N'Test detail'),
    ('IMP-TST-022', N'Kho Ha Noi B', '2026-03-13', '2026-03-13', N'Supplier Corn Hub', N'ZONE-B', N'SHELF-22', N'P22', 'manager', N'Test COMPLETED order 5', 'COMPLETED', 'CORN-01', 'BATCH-022', 101, N'KG', '2026-02-12', '2027-02-12', N'PASS', N'Test detail'),
    ('IMP-TST-023', N'Kho Ha Noi A', '2026-03-14', '2026-03-14', N'Supplier An Phat', N'ZONE-A', N'SHELF-23', N'P23', 'manager', N'Test COMPLETED order 6', 'COMPLETED', 'RICE-01', 'BATCH-023', 99, N'KG', '2026-02-13', '2027-02-13', N'PASS', N'Test detail'),
    ('IMP-TST-024', N'Kho Ha Noi B', '2026-03-14', '2026-03-14', N'Supplier Minh Chau', N'ZONE-B', N'SHELF-24', N'P24', 'manager', N'Test COMPLETED order 7', 'COMPLETED', 'WHEAT-01', 'BATCH-024', 97, N'KG', '2026-02-14', '2027-02-14', N'CHECK', N'Test detail'),
    ('IMP-TST-025', N'Kho Ha Noi A', '2026-03-15', '2026-03-15', N'Supplier Corn Hub', N'ZONE-A', N'SHELF-25', N'P25', 'manager', N'Test COMPLETED order 8', 'COMPLETED', 'CORN-01', 'BATCH-025', 103, N'KG', '2026-02-15', '2027-02-15', N'PASS', N'Test detail');

    INSERT INTO IMPORT_ORDER(
        warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position,
        receive_date, received_by, description, status
    )
    SELECT
        w.warehouse_id,
        s.import_date,
        s.supplier_name,
        s.invoice_number,
        s.zone,
        s.shelf,
        s.position,
        s.receive_date,
        s.received_by,
        s.description,
        s.status
    FROM @ImportSeed s
    JOIN WAREHOUSE w ON w.warehouse_name = s.warehouse_name
    WHERE NOT EXISTS (
        SELECT 1
        FROM IMPORT_ORDER io
        WHERE io.invoice_number = s.invoice_number
    );

    INSERT INTO IMPORT_DETAIL(
        import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes
    )
    SELECT
        io.import_id,
        p.product_id,
        s.batch_code,
        s.quantity,
        s.unit,
        s.manufacturing_date,
        s.expiry_date,
        s.quality,
        s.notes
    FROM @ImportSeed s
    JOIN IMPORT_ORDER io ON io.invoice_number = s.invoice_number
    JOIN PRODUCT p ON p.product_code = s.product_code
    WHERE NOT EXISTS (
        SELECT 1
        FROM IMPORT_DETAIL d
        WHERE d.import_id = io.import_id
    );
END;

/* ========================================
   SAMPLE DATA FOR IMPORT/EXPORT TESTING
   ======================================== */

/* 11) Storage zones and locations */
IF NOT EXISTS (SELECT 1 FROM STORAGE_ZONE WHERE zone_name = N'Zone A-Normal')
BEGIN
    INSERT INTO STORAGE_ZONE(warehouse_id, zone_name, zone_type, temperature_range, humidity_range, status)
    SELECT w.warehouse_id, N'Zone A-Normal', 'Normal', N'15-25°C', N'50-70%', 'ACTIVE'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM STORAGE_ZONE WHERE zone_name = N'Zone B-Dry')
BEGIN
    INSERT INTO STORAGE_ZONE(warehouse_id, zone_name, zone_type, temperature_range, humidity_range, status)
    SELECT w.warehouse_id, N'Zone B-Dry', 'Special Dry', N'10-20°C', N'30-50%', 'ACTIVE'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

IF NOT EXISTS (SELECT 1 FROM STORAGE_ZONE WHERE zone_name = N'Zone A-Special')
BEGIN
    INSERT INTO STORAGE_ZONE(warehouse_id, zone_name, zone_type, temperature_range, humidity_range, status)
    SELECT w.warehouse_id, N'Zone A-Special', 'Special Dry', N'10-20°C', N'35-55%', 'ACTIVE'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

/* Storage locations - Zone A-Normal */
IF NOT EXISTS (SELECT 1 FROM STORAGE_LOCATION WHERE location_code = 'ZONE-A-SHELF-01')
BEGIN
    INSERT INTO STORAGE_LOCATION(warehouse_id, zone_id, location_code, status)
    SELECT w.warehouse_id, z.zone_id, 'ZONE-A-SHELF-01', 'ACTIVE'
    FROM WAREHOUSE w, STORAGE_ZONE z
    WHERE w.warehouse_name = N'Kho Ha Noi A' AND z.zone_name = N'Zone A-Normal';
END;

IF NOT EXISTS (SELECT 1 FROM STORAGE_LOCATION WHERE location_code = 'ZONE-A-SHELF-02')
BEGIN
    INSERT INTO STORAGE_LOCATION(warehouse_id, zone_id, location_code, status)
    SELECT w.warehouse_id, z.zone_id, 'ZONE-A-SHELF-02', 'ACTIVE'
    FROM WAREHOUSE w, STORAGE_ZONE z
    WHERE w.warehouse_name = N'Kho Ha Noi A' AND z.zone_name = N'Zone A-Normal';
END;

IF NOT EXISTS (SELECT 1 FROM STORAGE_LOCATION WHERE location_code = 'ZONE-A-SHELF-03')
BEGIN
    INSERT INTO STORAGE_LOCATION(warehouse_id, zone_id, location_code, status)
    SELECT w.warehouse_id, z.zone_id, 'ZONE-A-SHELF-03', 'ACTIVE'
    FROM WAREHOUSE w, STORAGE_ZONE z
    WHERE w.warehouse_name = N'Kho Ha Noi A' AND z.zone_name = N'Zone A-Normal';
END;

/* Storage locations - Zone A-Special */
IF NOT EXISTS (SELECT 1 FROM STORAGE_LOCATION WHERE location_code = 'ZONE-A-DRY-01')
BEGIN
    INSERT INTO STORAGE_LOCATION(warehouse_id, zone_id, location_code, status)
    SELECT w.warehouse_id, z.zone_id, 'ZONE-A-DRY-01', 'ACTIVE'
    FROM WAREHOUSE w, STORAGE_ZONE z
    WHERE w.warehouse_name = N'Kho Ha Noi A' AND z.zone_name = N'Zone A-Special';
END;

/* Storage locations - Zone B-Dry */
IF NOT EXISTS (SELECT 1 FROM STORAGE_LOCATION WHERE location_code = 'ZONE-B-DRY-01')
BEGIN
    INSERT INTO STORAGE_LOCATION(warehouse_id, zone_id, location_code, status)
    SELECT w.warehouse_id, z.zone_id, 'ZONE-B-DRY-01', 'ACTIVE'
    FROM WAREHOUSE w, STORAGE_ZONE z
    WHERE w.warehouse_name = N'Kho Ha Noi B' AND z.zone_name = N'Zone B-Dry';
END;

/* 12) Sample IMPORT ORDERS - Multiple statuses for testing */

/* Import Order 1 - CREATED Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-001')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(GETDATE() AS DATE), N'Cong ty AAA Vietnam', 'INV-IMPORT-001', 'Zone A-Normal', 'SHELF-01', 'POS-01', DATEADD(DAY, -5, CAST(GETDATE() AS DATE)), N'Nguyen Van A', N'Nhap gao ST25 - chung loai A', 'CREATED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

/* Import Order 2 - PROCESSING Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-002')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -3, GETDATE()) AS DATE), N'Cong ty BBB Vietnam', 'INV-IMPORT-002', 'Zone A-Normal', 'SHELF-02', 'POS-02', DATEADD(DAY, -3, CAST(GETDATE() AS DATE)), N'Tran Thi B', N'Nhap bap hat kho - chat luong cao', 'PROCESSING'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

/* Import Order 3 - PROCESSING Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-003')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -7, GETDATE()) AS DATE), N'Cong ty CCC Import', 'INV-IMPORT-003', 'Zone B-Dry', 'SHELF-B1', 'POS-B1', DATEADD(DAY, -6, CAST(GETDATE() AS DATE)), N'Le Van C', N'Nhap lua mi tu Uc - dang lau', 'PROCESSING'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

/* Import Order 4 - COMPLETED Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-004')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -14, GETDATE()) AS DATE), N'Cong ty DDD Vietnam', 'INV-IMPORT-004', 'Zone A-Normal', 'SHELF-03', 'POS-03', DATEADD(DAY, -13, CAST(GETDATE() AS DATE)), N'Pham Thanh D', N'Nhap gao - tang hang hoan thanh', 'COMPLETED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

/* 13) Sample IMPORT DETAILS - For each import order */

/* Details for Import Order 1 (INV-IMPORT-001) - 2 products */
IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-001') AND batch_code = 'BATCH-RICE-001')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-RICE-001', 500, N'KG', DATEADD(DAY, -365, CAST(GETDATE() AS DATE)), DATEADD(DAY, 365, CAST(GETDATE() AS DATE)), N'Grade A', N'Hop che luong tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-001' AND p.product_code = 'RICE-01';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-001') AND batch_code = 'BATCH-RICE-002')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-RICE-002', 300, N'KG', DATEADD(DAY, -350, CAST(GETDATE() AS DATE)), DATEADD(DAY, 370, CAST(GETDATE() AS DATE)), N'Grade A', N'Hop che luong tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-001' AND p.product_code = 'RICE-01';
END;

/* Details for Import Order 2 (INV-IMPORT-002) - 1 product */
IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-002') AND batch_code = 'BATCH-CORN-001')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-CORN-001', 400, N'KG', DATEADD(DAY, -300, CAST(GETDATE() AS DATE)), DATEADD(DAY, 400, CAST(GETDATE() AS DATE)), N'Grade A', N'Bap hat kho, rat tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-002' AND p.product_code = 'CORN-01';
END;

/* Details for Import Order 3 (INV-IMPORT-003) - 1 product */
IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-003') AND batch_code = 'BATCH-WHEAT-001')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-WHEAT-001', 600, N'KG', DATEADD(DAY, -400, CAST(GETDATE() AS DATE)), DATEADD(DAY, 500, CAST(GETDATE() AS DATE)), N'Premium', N'Lua mi Uc chat long lanh'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-003' AND p.product_code = 'WHEAT-01';
END;

/* Details for Import Order 4 (INV-IMPORT-004) - 2 products */
IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-004') AND batch_code = 'BATCH-RICE-003')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-RICE-003', 700, N'KG', DATEADD(DAY, -380, CAST(GETDATE() AS DATE)), DATEADD(DAY, 350, CAST(GETDATE() AS DATE)), N'Grade A', N'Gao ST25 chat luong tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-004' AND p.product_code = 'RICE-01';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-004') AND batch_code = 'BATCH-CORN-002')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-CORN-002', 250, N'KG', DATEADD(DAY, -280, CAST(GETDATE() AS DATE)), DATEADD(DAY, 420, CAST(GETDATE() AS DATE)), N'Grade B', N'Bap hat kho, bao quan tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-004' AND p.product_code = 'CORN-01';
END;

/* 14) Sample INVENTORY BATCHES - For export testing */

/* Batch 1 - RICE in Location A-SHELF-01 */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-RICE-001', 500, DATEADD(DAY, -60, CAST(GETDATE() AS DATE)), DATEADD(DAY, 300, CAST(GETDATE() AS DATE)), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'RICE-01' AND l.location_code = 'ZONE-A-SHELF-01';
END;

/* Batch 2 - CORN in Location A-SHELF-02 */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-CORN-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-CORN-001', 400, DATEADD(DAY, -45, CAST(GETDATE() AS DATE)), DATEADD(DAY, 350, CAST(GETDATE() AS DATE)), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'CORN-01' AND l.location_code = 'ZONE-A-SHELF-02';
END;

/* Batch 3 - WHEAT in Location B-DRY-01 */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-WHEAT-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-WHEAT-001', 600, DATEADD(DAY, -90, CAST(GETDATE() AS DATE)), DATEADD(DAY, 400, CAST(GETDATE() AS DATE)), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'WHEAT-01' AND l.location_code = 'ZONE-B-DRY-01';
END;

/* Batch 4 - Additional RICE batch */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-002')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-RICE-002', 300, DATEADD(DAY, -30, CAST(GETDATE() AS DATE)), DATEADD(DAY, 330, CAST(GETDATE() AS DATE)), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'RICE-01' AND l.location_code = 'ZONE-A-SHELF-03';
END;

/* Batch 5 - EXPIRED RICE for testing expired inventory */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-EXPIRED-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status, issue, issue_status)
    SELECT p.product_id, l.location_id, 'BATCH-RICE-EXPIRED-001', 120,
           DATEADD(DAY, -200, CAST(GETDATE() AS DATE)),
           DATEADD(DAY, -10, CAST(GETDATE() AS DATE)),
           'EXPIRED', 'EXPIRED', 'OPEN'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'RICE-01' AND l.location_code = 'ZONE-A-SHELF-01';
END;

/* Batch 6 - DAMAGED CORN for testing damaged inventory */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-CORN-DAMAGED-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status, issue, issue_status)
    SELECT p.product_id, l.location_id, 'BATCH-CORN-DAMAGED-001', 80,
           DATEADD(DAY, -40, CAST(GETDATE() AS DATE)),
           DATEADD(DAY, 200, CAST(GETDATE() AS DATE)),
           'DAMAGED', 'DAMAGED', 'OPEN'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'CORN-01' AND l.location_code = 'ZONE-A-SHELF-02';
END;

/* 15) Sample EXPORT ORDERS - Multiple statuses for testing */

/* Export Order 1 - DRAFT Status */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-DRAFT-001')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, created_by)
    VALUES ('EXP-DRAFT-001', N'Cong ty An Phat', N'Kho Ha Noi A', 200, 'DRAFT', DATEADD(HOUR, -12, SYSDATETIME()), N'staff');
END;

/* Export Order 2 - APPROVED Status */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-APPROVED-001')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, export_date, created_by)
    VALUES ('EXP-APPROVED-001', N'Cong ty Minh Chau', N'Kho Ha Noi A', 450, 'APPROVED', DATEADD(HOUR, -24, SYSDATETIME()), CAST(DATEADD(DAY, 1, GETDATE()) AS DATE), N'manager');
END;

/* Export Order 3 - APPROVED Status */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-PROGRESS-001')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, export_date, created_by)
    VALUES ('EXP-PROGRESS-001', N'Cong ty An Phat', N'Kho Ha Noi B', 600, 'APPROVED', DATEADD(HOUR, -48, SYSDATETIME()), CAST(DATEADD(DAY, 2, GETDATE()) AS DATE), N'staff');
END;

/* Export Order 4 - COMPLETED Status */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-001')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, export_date, created_by)
    VALUES ('EXP-COMPLETED-001', N'Cong ty Minh Chau', N'Kho Ha Noi A', 350, 'COMPLETED', DATEADD(DAY, -5, SYSDATETIME()), CAST(DATEADD(DAY, -5, GETDATE()) AS DATE), N'manager');
END;

IF EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-APPROVED-001' AND export_date IS NULL)
BEGIN
    UPDATE EXPORT_ORDER
    SET export_date = CAST(DATEADD(DAY, 1, GETDATE()) AS DATE)
    WHERE export_code = 'EXP-APPROVED-001';
END;

IF EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-PROGRESS-001')
BEGIN
    UPDATE EXPORT_ORDER
    SET status = 'APPROVED',
        export_date = COALESCE(export_date, CAST(DATEADD(DAY, 2, GETDATE()) AS DATE))
    WHERE export_code = 'EXP-PROGRESS-001';
END;

IF EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-001' AND export_date IS NULL)
BEGIN
    UPDATE EXPORT_ORDER
    SET export_date = CAST(DATEADD(DAY, -5, GETDATE()) AS DATE)
    WHERE export_code = 'EXP-COMPLETED-001';
END;

/* Additional completed export orders for dashboard chart testing */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-002')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, export_date, created_by)
    VALUES ('EXP-COMPLETED-002', N'Cong ty An Phat', N'Kho Ha Noi A', 180, 'COMPLETED', DATEADD(DAY, -9, SYSDATETIME()), CAST(DATEADD(DAY, -9, GETDATE()) AS DATE), N'manager');
END;

IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-003')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, export_date, created_by)
    VALUES ('EXP-COMPLETED-003', N'Cong ty Minh Chau', N'Kho Ha Noi B', 240, 'COMPLETED', DATEADD(DAY, -7, SYSDATETIME()), CAST(DATEADD(DAY, -7, GETDATE()) AS DATE), N'manager');
END;

IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-004')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, export_date, created_by)
    VALUES ('EXP-COMPLETED-004', N'Cong ty An Phat', N'Kho Ha Noi A', 200, 'COMPLETED', DATEADD(DAY, -5, SYSDATETIME()), CAST(DATEADD(DAY, -5, GETDATE()) AS DATE), N'staff');
END;

IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-005')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, export_date, created_by)
    VALUES ('EXP-COMPLETED-005', N'Cong ty Minh Chau', N'Kho Ha Noi B', 260, 'COMPLETED', DATEADD(DAY, -3, SYSDATETIME()), CAST(DATEADD(DAY, -3, GETDATE()) AS DATE), N'staff');
END;

/* 16) Sample EXPORT ORDER ITEMS - For each export order */

/* Items for Export Order 1 (EXP-DRAFT-001) */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-DRAFT-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'RICE-01'))
BEGIN
    INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity)
    SELECT e.id, p.product_id, 200
    FROM EXPORT_ORDER e, PRODUCT p
    WHERE e.export_code = 'EXP-DRAFT-001' AND p.product_code = 'RICE-01';
END;

/* Items for Export Order 2 (EXP-APPROVED-001) */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-APPROVED-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'RICE-01'))
BEGIN
    INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity)
    SELECT e.id, p.product_id, 250
    FROM EXPORT_ORDER e, PRODUCT p
    WHERE e.export_code = 'EXP-APPROVED-001' AND p.product_code = 'RICE-01';
END;

IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-APPROVED-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'CORN-01'))
BEGIN
    INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity)
    SELECT e.id, p.product_id, 200
    FROM EXPORT_ORDER e, PRODUCT p
    WHERE e.export_code = 'EXP-APPROVED-001' AND p.product_code = 'CORN-01';
END;

/* Items for Export Order 3 (EXP-PROGRESS-001) */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-PROGRESS-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'WHEAT-01'))
BEGIN
    INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity)
    SELECT e.id, p.product_id, 600
    FROM EXPORT_ORDER e, PRODUCT p
    WHERE e.export_code = 'EXP-PROGRESS-001' AND p.product_code = 'WHEAT-01';
END;

/* Items for Export Order 4 (EXP-COMPLETED-001) */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'RICE-01'))
BEGIN
    INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity)
    SELECT e.id, p.product_id, 250
    FROM EXPORT_ORDER e, PRODUCT p
    WHERE e.export_code = 'EXP-COMPLETED-001' AND p.product_code = 'RICE-01';
END;

IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'CORN-01'))
BEGIN
    INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity)
    SELECT e.id, p.product_id, 100
    FROM EXPORT_ORDER e, PRODUCT p
    WHERE e.export_code = 'EXP-COMPLETED-001' AND p.product_code = 'CORN-01';
END;

/* ========================================
   17) SYSTEM SETTING (INVENTORY THRESHOLDS)
   ======================================== */
DECLARE @InventorySettingSeed TABLE (
    product_code VARCHAR(50),
    max_value INT,
    description NVARCHAR(255)
);

INSERT INTO @InventorySettingSeed(product_code, max_value, description)
VALUES
    ('RICE-01', 5000, N'Ngu?ng t?n t?i da cho G?o ST25'),
    ('CORN-01', 4000, N'Ngu?ng t?n t?i da cho B?p h?t khô'),
    ('WHEAT-01', 3500, N'Ngu?ng t?n t?i da cho Lúa mì');

INSERT INTO SYSTEM_SETTING(group_name, key_name, setting_value, data_type, status, description)
SELECT
    'Inventory',
    'inventory.max.threshold.' + CAST(p.product_id AS VARCHAR(20)),
    CAST(s.max_value AS VARCHAR(20)),
    'INT',
    'ACTIVE',
    s.description
FROM @InventorySettingSeed s
JOIN PRODUCT p ON p.product_code = s.product_code
WHERE NOT EXISTS (
    SELECT 1
    FROM SYSTEM_SETTING st
    WHERE st.key_name = 'inventory.max.threshold.' + CAST(p.product_id AS VARCHAR(20))
);

/* ========================================
   18) WEATHER DATA (FOR ALERTS)
   ======================================== */
IF NOT EXISTS (
    SELECT 1
    FROM WEATHER_DATA w
    JOIN CLIMATE_ZONE cz ON w.climate_zone_id = cz.climate_zone_id
    WHERE cz.zone_code = 'HN' AND w.weather_condition = N'N?ng nóng'
)
BEGIN
    INSERT INTO WEATHER_DATA(climate_zone_id, temperature, humidity, weather_condition, data_source, recorded_at)
    SELECT cz.climate_zone_id, 35.2, 62.5, N'N?ng nóng', 'Manual', DATEADD(HOUR, -6, GETDATE())
    FROM CLIMATE_ZONE cz
    WHERE cz.zone_code = 'HN';
END;

IF NOT EXISTS (
    SELECT 1
    FROM WEATHER_DATA w
    JOIN CLIMATE_ZONE cz ON w.climate_zone_id = cz.climate_zone_id
    WHERE cz.zone_code = 'HN' AND w.weather_condition = N'Mua l?n'
)
BEGIN
    INSERT INTO WEATHER_DATA(climate_zone_id, temperature, humidity, weather_condition, data_source, recorded_at)
    SELECT cz.climate_zone_id, 28.4, 88.0, N'Mua l?n', 'Manual', DATEADD(HOUR, -2, GETDATE())
    FROM CLIMATE_ZONE cz
    WHERE cz.zone_code = 'HN';
END;

/* ========================================
   19) QUALITY CHECK SAMPLES
   ======================================== */
DECLARE @QcBatchRice BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-001');
DECLARE @QcBatchCorn BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-CORN-001');
DECLARE @QcUserManager BIGINT = (SELECT TOP 1 user_id FROM [USER] WHERE username = 'manager');
DECLARE @QcUserStaff BIGINT = (SELECT TOP 1 user_id FROM [USER] WHERE username = 'staff');

IF @QcBatchRice IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM QUALITY_CHECK WHERE batch_id = @QcBatchRice AND check_result = 'Passed'
)
BEGIN
    INSERT INTO QUALITY_CHECK(batch_id, moisture_percent, pest_status, check_result, checked_by, checked_at, note)
    VALUES (@QcBatchRice, 12.4, 'None', 'Passed', @QcUserManager, DATEADD(DAY, -2, GETDATE()), N'Ð?t tiêu chu?n kho khô');
END;

IF @QcBatchCorn IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM QUALITY_CHECK WHERE batch_id = @QcBatchCorn AND check_result = 'Rejected'
)
BEGIN
    INSERT INTO QUALITY_CHECK(batch_id, moisture_percent, pest_status, check_result, checked_by, checked_at, note)
    VALUES (@QcBatchCorn, 16.8, 'Suspected', 'Rejected', @QcUserStaff, DATEADD(DAY, -1, GETDATE()), N'Ð? ?m cao, nghi ng? sâu h?i');
END;

/* ========================================
   20) INVENTORY DAMAGE SAMPLES
   ======================================== */
DECLARE @DamageRiceId BIGINT = (SELECT TOP 1 product_id FROM PRODUCT WHERE product_code = 'RICE-01');
DECLARE @DamageCornId BIGINT = (SELECT TOP 1 product_id FROM PRODUCT WHERE product_code = 'CORN-01');
DECLARE @WhA BIGINT = (SELECT TOP 1 warehouse_id FROM WAREHOUSE WHERE warehouse_name = N'Kho Ha Noi A');
DECLARE @WhB BIGINT = (SELECT TOP 1 warehouse_id FROM WAREHOUSE WHERE warehouse_name = N'Kho Ha Noi B');

IF @DamageRiceId IS NOT NULL AND @WhA IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM INVENTORY_DAMAGE WHERE product_id = @DamageRiceId AND warehouse_id = @WhA
)
BEGIN
    INSERT INTO INVENTORY_DAMAGE(product_id, warehouse_id, damaged_quantity, updated_at)
    VALUES (@DamageRiceId, @WhA, 25, DATEADD(DAY, -3, GETDATE()));
END;

IF @DamageCornId IS NOT NULL AND @WhB IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM INVENTORY_DAMAGE WHERE product_id = @DamageCornId AND warehouse_id = @WhB
)
BEGIN
    INSERT INTO INVENTORY_DAMAGE(product_id, warehouse_id, damaged_quantity, updated_at)
    VALUES (@DamageCornId, @WhB, 12, DATEADD(DAY, -1, GETDATE()));
END;

/* ========================================
   21) EXPORT RESERVATION SAMPLES
   ======================================== */
DECLARE @ExpApprovedId BIGINT = (SELECT TOP 1 id FROM EXPORT_ORDER WHERE export_code = 'EXP-APPROVED-001');
DECLARE @ExpDraftId BIGINT = (SELECT TOP 1 id FROM EXPORT_ORDER WHERE export_code = 'EXP-DRAFT-001');
DECLARE @BatchRiceId BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-001');
DECLARE @BatchCornId BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-CORN-001');
DECLARE @RiceId BIGINT = (SELECT TOP 1 product_id FROM PRODUCT WHERE product_code = 'RICE-01');
DECLARE @CornId BIGINT = (SELECT TOP 1 product_id FROM PRODUCT WHERE product_code = 'CORN-01');

IF @ExpApprovedId IS NOT NULL AND @BatchRiceId IS NOT NULL AND @RiceId IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM EXPORT_RESERVATION WHERE export_order_id = @ExpApprovedId AND batch_id = @BatchRiceId
)
BEGIN
    INSERT INTO EXPORT_RESERVATION(export_order_id, batch_id, product_id, reserved_quantity, created_at)
    VALUES (@ExpApprovedId, @BatchRiceId, @RiceId, 120, DATEADD(HOUR, -5, SYSDATETIME()));
END;

IF @ExpApprovedId IS NOT NULL AND @BatchCornId IS NOT NULL AND @CornId IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM EXPORT_RESERVATION WHERE export_order_id = @ExpApprovedId AND batch_id = @BatchCornId
)
BEGIN
    INSERT INTO EXPORT_RESERVATION(export_order_id, batch_id, product_id, reserved_quantity, created_at)
    VALUES (@ExpApprovedId, @BatchCornId, @CornId, 80, DATEADD(HOUR, -5, SYSDATETIME()));
END;

IF @ExpDraftId IS NOT NULL AND @BatchRiceId IS NOT NULL AND @RiceId IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM EXPORT_RESERVATION WHERE export_order_id = @ExpDraftId AND batch_id = @BatchRiceId
)
BEGIN
    INSERT INTO EXPORT_RESERVATION(export_order_id, batch_id, product_id, reserved_quantity, created_at)
    VALUES (@ExpDraftId, @BatchRiceId, @RiceId, 50, DATEADD(HOUR, -3, SYSDATETIME()));
END;

/* ========================================
   22) EXPORT COMPLIANCE ISSUE SAMPLES
   ======================================== */
DECLARE @AssigneeManager BIGINT = (SELECT TOP 1 user_id FROM [USER] WHERE username = 'manager');
IF @ExpApprovedId IS NOT NULL AND @AssigneeManager IS NOT NULL AND NOT EXISTS (
    SELECT 1
    FROM EXPORT_COMPLIANCE_ISSUE
    WHERE export_order_id = @ExpApprovedId AND reason_code = 'DOC_MISSING'
)
BEGIN
    INSERT INTO EXPORT_COMPLIANCE_ISSUE(
        export_order_id, check_type, reason_code, reason_message, assignee_user_id, sla_due_at, status, created_at
    )
    VALUES (
        @ExpApprovedId,
        'DOCUMENT',
        'DOC_MISSING',
        N'Thi?u ch?ng t? CO cho lô hàng.',
        @AssigneeManager,
        DATEADD(HOUR, 12, SYSDATETIME()),
        'OPEN',
        DATEADD(HOUR, -1, SYSDATETIME())
    );
END;

IF @ExpDraftId IS NOT NULL AND @AssigneeManager IS NOT NULL AND NOT EXISTS (
    SELECT 1
    FROM EXPORT_COMPLIANCE_ISSUE
    WHERE export_order_id = @ExpDraftId AND reason_code = 'HS_CODE'
)
BEGIN
    INSERT INTO EXPORT_COMPLIANCE_ISSUE(
        export_order_id, check_type, reason_code, reason_message, assignee_user_id, sla_due_at, status, created_at
    )
    VALUES (
        @ExpDraftId,
        'CUSTOMS',
        'HS_CODE',
        N'Mã HS chua du?c xác th?c.',
        @AssigneeManager,
        DATEADD(HOUR, 24, SYSDATETIME()),
        'OPEN',
        DATEADD(HOUR, -2, SYSDATETIME())
    );
END;

/* ========================================
   23) SYSTEM ALERT SAMPLES
   ======================================== */
DECLARE @ZoneHN BIGINT = (SELECT TOP 1 climate_zone_id FROM CLIMATE_ZONE WHERE zone_code = 'HN');
DECLARE @AlertBatch BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-CORN-001');
DECLARE @AlertQc BIGINT = (SELECT TOP 1 qc_id FROM QUALITY_CHECK WHERE batch_id = @QcBatchCorn);

IF @ZoneHN IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM SYSTEM_ALERT
    WHERE alert_type = 'WEATHER' AND reference_table = 'CLIMATE_ZONE' AND reference_id = @ZoneHN
          AND message = N'Ð? ?m cao vu?t ngu?ng t?i khu v?c HN'
)
BEGIN
    INSERT INTO SYSTEM_ALERT(alert_type, reference_table, reference_id, message, severity, status, created_at)
    VALUES ('WEATHER', 'CLIMATE_ZONE', @ZoneHN, N'Ð? ?m cao vu?t ngu?ng t?i khu v?c HN', 'HIGH', 'OPEN', DATEADD(HOUR, -2, GETDATE()));
END;

IF @AlertBatch IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM SYSTEM_ALERT
    WHERE alert_type = 'INVENTORY' AND reference_table = 'INVENTORY_BATCH' AND reference_id = @AlertBatch
          AND message = N'T?n kho batch th?p hon m?c t?i thi?u'
)
BEGIN
    INSERT INTO SYSTEM_ALERT(alert_type, reference_table, reference_id, message, severity, status, created_at)
    VALUES ('INVENTORY', 'INVENTORY_BATCH', @AlertBatch, N'T?n kho batch th?p hon m?c t?i thi?u', 'MEDIUM', 'OPEN', DATEADD(HOUR, -4, GETDATE()));
END;

IF @AlertQc IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM SYSTEM_ALERT
    WHERE alert_type = 'QUALITY' AND reference_table = 'QUALITY_CHECK' AND reference_id = @AlertQc
          AND message = N'K?t qu? QC b? t? ch?i c?n x? lý'
)
BEGIN
    INSERT INTO SYSTEM_ALERT(alert_type, reference_table, reference_id, message, severity, status, created_at, processed_by, processed_at)
    VALUES ('QUALITY', 'QUALITY_CHECK', @AlertQc, N'K?t qu? QC b? t? ch?i c?n x? lý', 'HIGH', 'ACKNOWLEDGED', DATEADD(HOUR, -6, GETDATE()), @AssigneeManager, DATEADD(HOUR, -5, GETDATE()));
END;

