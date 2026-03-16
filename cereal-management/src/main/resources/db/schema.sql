/* =========================
   1. USER & AUTHORIZATION
========================= */

CREATE TABLE [USER] (
    user_id BIGINT IDENTITY PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    full_name NVARCHAR(100),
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
    status VARCHAR(20),
    CONSTRAINT FK_LOCATION_WAREHOUSE FOREIGN KEY (warehouse_id) REFERENCES WAREHOUSE(warehouse_id),
    CONSTRAINT FK_LOCATION_ZONE FOREIGN KEY (zone_id) REFERENCES STORAGE_ZONE(zone_id)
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
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);

CREATE TABLE NOTIFICATION_ASSIGNMENT (
    assignment_id BIGINT IDENTITY PRIMARY KEY,
    notification_id BIGINT NOT NULL,
    sender_user_id BIGINT NOT NULL,
    receiver_user_id BIGINT NOT NULL,
    task_status VARCHAR(20) NOT NULL DEFAULT 'OPEN', -- OPEN / IN_PROGRESS / DONE
    due_date DATE NULL,
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT FK_NOTIFICATION_ASSIGNMENT_NOTIFICATION FOREIGN KEY (notification_id) REFERENCES NOTIFICATION(id),
    CONSTRAINT FK_NOTIFICATION_ASSIGNMENT_SENDER FOREIGN KEY (sender_user_id) REFERENCES [USER](user_id),
    CONSTRAINT FK_NOTIFICATION_ASSIGNMENT_RECEIVER FOREIGN KEY (receiver_user_id) REFERENCES [USER](user_id)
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
    CONSTRAINT FK_AUDIT_USER FOREIGN KEY (user_id) REFERENCES [USER](user_id)
);
