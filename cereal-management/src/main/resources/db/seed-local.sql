/* Local seed data for localhost testing */

/* 1) Roles */
IF NOT EXISTS (SELECT 1 FROM ROLE WHERE role_code = 'ADMIN')
BEGIN
    INSERT INTO ROLE(role_code, role_name, description)
    VALUES ('ADMIN', N'Administrator', N'Full system access');
END;

/* 9) Add 15 more import orders for button testing (5 per status) */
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
    VALUES ('RICE-01', N'Gao ST25', N'Grain', N'KG', N'VN', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'CORN-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('CORN-01', N'Bap hat kho', N'Grain', N'KG', N'VN', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'WHEAT-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('WHEAT-01', N'Lua mi', N'Grain', N'KG', N'AU', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'RICE-BAG-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('RICE-BAG-01', N'Gao dong bao', N'Grain', N'BAO', N'VN', 'ACTIVE');
END;

IF NOT EXISTS (SELECT 1 FROM PRODUCT WHERE product_code = 'RICE-BOX-01')
BEGIN
    INSERT INTO PRODUCT(product_code, product_name, category, unit, origin, status)
    VALUES ('RICE-BOX-01', N'Gao dong thung', N'Grain', N'THUNG', N'VN', 'ACTIVE');
END;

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
    WHERE title = N'Thong bao he thong'
      AND content = N'He thong da san sang cho phien lam viec hom nay.'
)
BEGIN
    INSERT INTO NOTIFICATION(title, content, type, created_at)
    VALUES (
        N'Thong bao he thong',
        N'He thong da san sang cho phien lam viec hom nay.',
        'SYSTEM',
        SYSDATETIME()
    );
END;

IF NOT EXISTS (
    SELECT 1
    FROM NOTIFICATION
    WHERE title = N'Phan viec kiem ke kho'
      AND type = 'MANAGEMENT'
)
BEGIN
    INSERT INTO NOTIFICATION(title, content, type, created_at)
    VALUES (
        N'Phan viec kiem ke kho',
        N'Vui long kiem ke lai ton kho khu A va cap nhat truoc 17:00 hom nay.',
        'MANAGEMENT',
        SYSDATETIME()
    );
END;

/* 7) Notification assignment sample (manager -> staff) */
IF NOT EXISTS (
    SELECT 1
    FROM NOTIFICATION_ASSIGNMENT na
    JOIN NOTIFICATION n ON n.id = na.notification_id
    JOIN [USER] u_sender ON u_sender.user_id = na.sender_user_id
    JOIN [USER] u_receiver ON u_receiver.user_id = na.receiver_user_id
    WHERE n.title = N'PhÃ¢n viá»‡c kiá»ƒm kÃª kho'
      AND u_sender.username = 'manager'
      AND u_receiver.username = 'staff'
)
BEGIN
    INSERT INTO NOTIFICATION_ASSIGNMENT(
        notification_id,
        sender_user_id,
        receiver_user_id,
        task_status,
        due_date,
        created_at
    )
    SELECT
        n.id,
        u_sender.user_id,
        u_receiver.user_id,
        'OPEN',
        DATEADD(DAY, 1, CAST(GETDATE() AS DATE)),
        SYSDATETIME()
    FROM NOTIFICATION n
    JOIN [USER] u_sender ON u_sender.username = 'manager'
    JOIN [USER] u_receiver ON u_receiver.username = 'staff'
    WHERE n.title = N'PhÃ¢n viá»‡c kiá»ƒm kÃª kho';
END;

/* 8) Audit log sample data */
IF NOT EXISTS (
    SELECT 1
    FROM AUDIT_LOG a
    JOIN [USER] u ON u.user_id = a.user_id
    WHERE u.username = 'admin'
      AND a.action = 'ASSIGN_NOTIFICATION'
      AND a.entity_name = 'NOTIFICATION'
)
BEGIN
    INSERT INTO AUDIT_LOG(user_id, action, entity_name, entity_id, old_value, new_value, ip_address, created_at)
    SELECT
        u.user_id,
        'ASSIGN_NOTIFICATION',
        'NOTIFICATION',
        NULL,
        NULL,
        N'receiverUserId=3; title=Phan viec kiem ke kho; dueDate=' + CONVERT(VARCHAR(10), DATEADD(DAY, 1, CAST(GETDATE() AS DATE)), 23) + '; taskStatus=OPEN',
        '127.0.0.1',
        DATEADD(MINUTE, -90, SYSDATETIME())
    FROM [USER] u
    WHERE u.username = 'admin';
END;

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

/* 8) Import orders sample data for button testing */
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

