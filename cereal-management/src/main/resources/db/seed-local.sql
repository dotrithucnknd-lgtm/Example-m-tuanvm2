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
