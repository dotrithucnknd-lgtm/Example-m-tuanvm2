/* Local seed data for localhost testing */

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

/* ========================================
   SAMPLE DATA FOR IMPORT/EXPORT TESTING
   ======================================== */

/* 9) Storage zones and locations */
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

/* 10) Sample IMPORT ORDERS - Multiple statuses for testing */

/* Import Order 1 - CREATED Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-001')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(GETDATE() AS DATE), N'Cong ty AAA Vietnam', 'INV-IMPORT-001', 'Zone A-Normal', 'SHELF-01', 'POS-01', DATEADD(DAY, -5, CAST(GETDATE() AS DATE)), N'Nguyen Van A', N'Nhap gao ST25 - chung loai A', 'CREATED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

/* Import Order 2 - APPROVED Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-002')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -3, GETDATE()) AS DATE), N'Cong ty BBB Vietnam', 'INV-IMPORT-002', 'Zone A-Normal', 'SHELF-02', 'POS-02', DATEADD(DAY, -3, CAST(GETDATE() AS DATE)), N'Tran Thi B', N'Nhap bap hat kho - chat luong cao', 'APPROVED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

/* Import Order 3 - RECEIVED Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-003')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -7, GETDATE()) AS DATE), N'Cong ty CCC Import', 'INV-IMPORT-003', 'Zone B-Dry', 'SHELF-B1', 'POS-B1', DATEADD(DAY, -6, CAST(GETDATE() AS DATE)), N'Le Van C', N'Nhap lua mi tu Uc - dang lau', 'RECEIVED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

/* Import Order 4 - COMPLETED Status */
IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-004')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -14, GETDATE()) AS DATE), N'Cong ty DDD Vietnam', 'INV-IMPORT-004', 'Zone A-Normal', 'SHELF-03', 'POS-03', DATEADD(DAY, -13, CAST(GETDATE()) AS DATE), N'Pham Thanh D', N'Nhap gao - tang hang hoan thanh', 'COMPLETED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

/* 11) Sample IMPORT DETAILS - For each import order */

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
    SELECT io.import_id, p.product_id, 'BATCH-RICE-002', 300, N'KG', DATEADD(DAY, -350, CAST(GETDATE()) AS DATE), DATEADD(DAY, 370, CAST(GETDATE()) AS DATE), N'Grade A', N'Hop che luong tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-001' AND p.product_code = 'RICE-01';
END;

/* Details for Import Order 2 (INV-IMPORT-002) - 1 product */
IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-002') AND batch_code = 'BATCH-CORN-001')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-CORN-001', 400, N'KG', DATEADD(DAY, -300, CAST(GETDATE()) AS DATE), DATEADD(DAY, 400, CAST(GETDATE()) AS DATE), N'Grade A', N'Bap hat kho, rat tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-002' AND p.product_code = 'CORN-01';
END;

/* Details for Import Order 3 (INV-IMPORT-003) - 1 product */
IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-003') AND batch_code = 'BATCH-WHEAT-001')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-WHEAT-001', 600, N'KG', DATEADD(DAY, -400, CAST(GETDATE()) AS DATE), DATEADD(DAY, 500, CAST(GETDATE()) AS DATE), N'Premium', N'Lua mi Uc chat long lanh'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-003' AND p.product_code = 'WHEAT-01';
END;

/* Details for Import Order 4 (INV-IMPORT-004) - 2 products */
IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-004') AND batch_code = 'BATCH-RICE-003')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-RICE-003', 700, N'KG', DATEADD(DAY, -380, CAST(GETDATE()) AS DATE), DATEADD(DAY, 350, CAST(GETDATE()) AS DATE), N'Grade A', N'Gao ST25 chat luong tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-004' AND p.product_code = 'RICE-01';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-004') AND batch_code = 'BATCH-CORN-002')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-CORN-002', 250, N'KG', DATEADD(DAY, -280, CAST(GETDATE()) AS DATE), DATEADD(DAY, 420, CAST(GETDATE()) AS DATE), N'Grade B', N'Bap hat kho, bao quan tot'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-004' AND p.product_code = 'CORN-01';
END;

/* 12) Sample INVENTORY BATCHES - For export testing */

/* Batch 1 - RICE in Location A-SHELF-01 */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-RICE-001', 500, DATEADD(DAY, -60, CAST(GETDATE()) AS DATE), DATEADD(DAY, 300, CAST(GETDATE()) AS DATE), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'RICE-01' AND l.location_code = 'ZONE-A-SHELF-01';
END;

/* Batch 2 - CORN in Location A-SHELF-02 */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-CORN-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-CORN-001', 400, DATEADD(DAY, -45, CAST(GETDATE()) AS DATE), DATEADD(DAY, 350, CAST(GETDATE()) AS DATE), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'CORN-01' AND l.location_code = 'ZONE-A-SHELF-02';
END;

/* Batch 3 - WHEAT in Location B-DRY-01 */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-WHEAT-001')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-WHEAT-001', 600, DATEADD(DAY, -90, CAST(GETDATE()) AS DATE), DATEADD(DAY, 400, CAST(GETDATE()) AS DATE), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'WHEAT-01' AND l.location_code = 'ZONE-B-DRY-01';
END;

/* Batch 4 - Additional RICE batch */
IF NOT EXISTS (SELECT 1 FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-002')
BEGIN
    INSERT INTO INVENTORY_BATCH(product_id, location_id, batch_code, quantity, import_date, expiry_date, status)
    SELECT p.product_id, l.location_id, 'BATCH-RICE-002', 300, DATEADD(DAY, -30, CAST(GETDATE()) AS DATE), DATEADD(DAY, 330, CAST(GETDATE()) AS DATE), 'AVAILABLE'
    FROM PRODUCT p, STORAGE_LOCATION l
    WHERE p.product_code = 'RICE-01' AND l.location_code = 'ZONE-A-SHELF-03';
END;

/* 13) Sample EXPORT ORDERS - Multiple statuses for testing */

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

/* 14) Sample EXPORT ORDER ITEMS - For each export order */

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
