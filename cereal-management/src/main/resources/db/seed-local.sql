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
    VALUES ('RICE-01', N'Gạo ST25', N'Grain', N'KG', N'VN', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'CORN-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('CORN-01', N'Bắp hạt khô', N'Grain', N'KG', N'VN', 'ACTIVE');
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
    ('RICE-02', N'Gạo trắng thường', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-03', N'Gạo thơm jasmine', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-04', N'Gạo lứt', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-05', N'Gạo nếp', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-06', N'Gạo tấm', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-07', N'Gạo basmati', N'Grain', N'KG', N'IN', 'ACTIVE'),
    ('RICE-08', N'Gạo sushi (japonica)', N'Grain', N'KG', N'JP', 'ACTIVE'),
    ('RICE-09', N'Nếp cái hoa vàng', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('RICE-10', N'Gạo tấm sấy khô', N'Grain', N'KG', N'VN', 'ACTIVE'),

    ('WHEAT-02', N'Lúa mì nguyên hạt', N'Grain', N'KG', N'VN', 'ACTIVE'),
    ('WHEAT-03', N'Lúa mì xay thô (cracked wheat)', N'Grain', N'KG', N'VN', 'ACTIVE'),

    ('FLOUR-01', N'Bột mì đa dụng', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-02', N'Bột mì nguyên cám', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-03', N'Bột mì số 8 (bánh ngọt)', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-04', N'Bột mì số 11 (bánh mì)', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-05', N'Bột mì số 13 (mì sợi)', N'Flour', N'KG', N'VN', 'ACTIVE'),
    ('FLOUR-06', N'Bột semolina', N'Flour', N'KG', N'IT', 'ACTIVE'),
    ('FLOUR-07', N'Bột yến mạch', N'Flour', N'KG', N'VN', 'ACTIVE'),

    ('NOODLE-01', N'Mì gói ăn liền', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-02', N'Mì trứng', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-03', N'Mì sợi khô (mì Ý spaghetti)', N'Noodle', N'PACK', N'IT', 'ACTIVE'),
    ('NOODLE-04', N'Mì nui', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-05', N'Bún khô', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-06', N'Miến dong', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-07', N'Phở khô', N'Noodle', N'PACK', N'VN', 'ACTIVE'),
    ('NOODLE-08', N'Hủ tiếu khô', N'Noodle', N'PACK', N'VN', 'ACTIVE'),

    ('DRY-01', N'Nấm hương khô', N'Dry', N'KG', N'VN', 'ACTIVE'),
    ('DRY-02', N'Mộc nhĩ khô', N'Dry', N'KG', N'VN', 'ACTIVE'),
    ('BEAN-01', N'Đậu xanh khô', N'Dry', N'KG', N'VN', 'ACTIVE');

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
    ('RICE-01', N'Gạo ST25'),
    ('CORN-01', N'Bắp hạt khô'),
    ('WHEAT-01', N'Lúa mì'),

    ('RICE-02', N'Gạo trắng thường'),
    ('RICE-03', N'Gạo thơm jasmine'),
    ('RICE-04', N'Gạo lứt'),
    ('RICE-05', N'Gạo nếp'),
    ('RICE-06', N'Gạo tấm'),
    ('RICE-07', N'Gạo basmati'),
    ('RICE-08', N'Gạo sushi (japonica)'),
    ('RICE-09', N'Nếp cái hoa vàng'),
    ('RICE-10', N'Gạo tấm sấy khô'),

    ('WHEAT-02', N'Lúa mì nguyên hạt'),
    ('WHEAT-03', N'Lúa mì xay thô (cracked wheat)'),

    ('FLOUR-01', N'Bột mì đa dụng'),
    ('FLOUR-02', N'Bột mì nguyên cám'),
    ('FLOUR-03', N'Bột mì số 8 (bánh ngọt)'),
    ('FLOUR-04', N'Bột mì số 11 (bánh mì)'),
    ('FLOUR-05', N'Bột mì số 13 (mì sợi)'),
    ('FLOUR-06', N'Bột semolina'),
    ('FLOUR-07', N'Bột yến mạch'),

    ('NOODLE-01', N'Mì gói ăn liền'),
    ('NOODLE-02', N'Mì trứng'),
    ('NOODLE-03', N'Mì sợi khô (mì Ý spaghetti)'),
    ('NOODLE-04', N'Mì nui'),
    ('NOODLE-05', N'Bún khô'),
    ('NOODLE-06', N'Miến dong'),
    ('NOODLE-07', N'Phở khô'),
    ('NOODLE-08', N'Hủ tiếu khô'),

    ('DRY-01', N'Nấm hương khô'),
    ('DRY-02', N'Mộc nhĩ khô'),
    ('BEAN-01', N'Đậu xanh khô');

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
    WHERE title = N'Thông báo hệ thống'
      AND content = N'Hệ thống đã sẵn sàng cho phiên làm việc hôm nay.'
)
BEGIN
    INSERT INTO NOTIFICATION(title, content, type, created_at)
    VALUES (
        N'Thông báo hệ thống',
        N'Hệ thống đã sẵn sàng cho phiên làm việc hôm nay.',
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
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, created_by)
    VALUES ('EXP-APPROVED-001', N'Cong ty Minh Chau', N'Kho Ha Noi A', 450, 'APPROVED', DATEADD(HOUR, -24, SYSDATETIME()), N'manager');
END;

/* Export Order 3 - IN_PROGRESS Status */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-PROGRESS-001')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, created_by)
    VALUES ('EXP-PROGRESS-001', N'Cong ty An Phat', N'Kho Ha Noi B', 600, 'IN_PROGRESS', DATEADD(HOUR, -48, SYSDATETIME()), N'staff');
END;

/* Export Order 4 - COMPLETED Status */
IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-COMPLETED-001')
BEGIN
    INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, total_quantity, status, created_date, created_by)
    VALUES ('EXP-COMPLETED-001', N'Cong ty Minh Chau', N'Kho Ha Noi A', 350, 'COMPLETED', DATEADD(DAY, -5, SYSDATETIME()), N'manager');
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
    ('RICE-01', 5000, N'Ngưỡng tồn tối đa cho Gạo ST25'),
    ('CORN-01', 4000, N'Ngưỡng tồn tối đa cho Bắp hạt khô'),
    ('WHEAT-01', 3500, N'Ngưỡng tồn tối đa cho Lúa mì');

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
    WHERE cz.zone_code = 'HN' AND w.weather_condition = N'Nắng nóng'
)
BEGIN
    INSERT INTO WEATHER_DATA(climate_zone_id, temperature, humidity, weather_condition, data_source, recorded_at)
    SELECT cz.climate_zone_id, 35.2, 62.5, N'Nắng nóng', 'Manual', DATEADD(HOUR, -6, GETDATE())
    FROM CLIMATE_ZONE cz
    WHERE cz.zone_code = 'HN';
END;

IF NOT EXISTS (
    SELECT 1
    FROM WEATHER_DATA w
    JOIN CLIMATE_ZONE cz ON w.climate_zone_id = cz.climate_zone_id
    WHERE cz.zone_code = 'HN' AND w.weather_condition = N'Mưa lớn'
)
BEGIN
    INSERT INTO WEATHER_DATA(climate_zone_id, temperature, humidity, weather_condition, data_source, recorded_at)
    SELECT cz.climate_zone_id, 28.4, 88.0, N'Mưa lớn', 'Manual', DATEADD(HOUR, -2, GETDATE())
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
    VALUES (@QcBatchRice, 12.4, 'None', 'Passed', @QcUserManager, DATEADD(DAY, -2, GETDATE()), N'Đạt tiêu chuẩn kho khô');
END;

IF @QcBatchCorn IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM QUALITY_CHECK WHERE batch_id = @QcBatchCorn AND check_result = 'Rejected'
)
BEGIN
    INSERT INTO QUALITY_CHECK(batch_id, moisture_percent, pest_status, check_result, checked_by, checked_at, note)
    VALUES (@QcBatchCorn, 16.8, 'Suspected', 'Rejected', @QcUserStaff, DATEADD(DAY, -1, GETDATE()), N'Độ ẩm cao, nghi ngờ sâu hại');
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
        N'Thiếu chứng từ CO cho lô hàng.',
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
        N'Mã HS chưa được xác thực.',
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
          AND message = N'Độ ẩm cao vượt ngưỡng tại khu vực HN'
)
BEGIN
    INSERT INTO SYSTEM_ALERT(alert_type, reference_table, reference_id, message, severity, status, created_at)
    VALUES ('WEATHER', 'CLIMATE_ZONE', @ZoneHN, N'Độ ẩm cao vượt ngưỡng tại khu vực HN', 'HIGH', 'OPEN', DATEADD(HOUR, -2, GETDATE()));
END;

IF @AlertBatch IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM SYSTEM_ALERT
    WHERE alert_type = 'INVENTORY' AND reference_table = 'INVENTORY_BATCH' AND reference_id = @AlertBatch
          AND message = N'Tồn kho batch thấp hơn mức tối thiểu'
)
BEGIN
    INSERT INTO SYSTEM_ALERT(alert_type, reference_table, reference_id, message, severity, status, created_at)
    VALUES ('INVENTORY', 'INVENTORY_BATCH', @AlertBatch, N'Tồn kho batch thấp hơn mức tối thiểu', 'MEDIUM', 'OPEN', DATEADD(HOUR, -4, GETDATE()));
END;

IF @AlertQc IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM SYSTEM_ALERT
    WHERE alert_type = 'QUALITY' AND reference_table = 'QUALITY_CHECK' AND reference_id = @AlertQc
          AND message = N'Kết quả QC bị từ chối cần xử lý'
)
BEGIN
    INSERT INTO SYSTEM_ALERT(alert_type, reference_table, reference_id, message, severity, status, created_at, processed_by, processed_at)
    VALUES ('QUALITY', 'QUALITY_CHECK', @AlertQc, N'Kết quả QC bị từ chối cần xử lý', 'HIGH', 'ACKNOWLEDGED', DATEADD(HOUR, -6, GETDATE()), @AssigneeManager, DATEADD(HOUR, -5, GETDATE()));
END;

