/* Supplemental import/export test data */

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-TEST-101')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -2, GETDATE()) AS DATE), N'Cong ty Test Partner Confirmed', 'INV-IMPORT-TEST-101',
           'Zone A-Normal', 'SHELF-T1', 'POS-T1', CAST(DATEADD(DAY, -1, GETDATE()) AS DATE), N'Hoang Van E',
           N'Test import order in PARTNER_CONFIRMED status', 'PARTNER_CONFIRMED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-TEST-102')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -4, GETDATE()) AS DATE), N'Cong ty Test Manager Approved', 'INV-IMPORT-TEST-102',
           'Zone B-Dry', 'SHELF-T2', 'POS-T2', CAST(DATEADD(DAY, -3, GETDATE()) AS DATE), N'Pham Van F',
           N'Test import order in MANAGER_APPROVED status', 'MANAGER_APPROVED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi B';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-TEST-103')
BEGIN
    INSERT INTO IMPORT_ORDER(warehouse_id, import_date, supplier_name, invoice_number, zone, shelf, position, receive_date, received_by, description, status)
    SELECT w.warehouse_id, CAST(DATEADD(DAY, -8, GETDATE()) AS DATE), N'Cong ty Test Cancelled', 'INV-IMPORT-TEST-103',
           'Zone A-Normal', 'SHELF-T3', 'POS-T3', CAST(DATEADD(DAY, -7, GETDATE()) AS DATE), N'Le Thi G',
           N'Test import order in CANCELLED status', 'CANCELLED'
    FROM WAREHOUSE w
    WHERE w.warehouse_name = N'Kho Ha Noi A';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-TEST-101') AND batch_code = 'BATCH-RICE-T101')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-RICE-T101', 420, N'KG',
           DATEADD(DAY, -150, CAST(GETDATE() AS DATE)), DATEADD(DAY, 240, CAST(GETDATE() AS DATE)),
           N'Grade A', N'Detail for PARTNER_CONFIRMED test order'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-TEST-101' AND p.product_code = 'RICE-01';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-TEST-102') AND batch_code = 'BATCH-WHEAT-T102')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-WHEAT-T102', 520, N'KG',
           DATEADD(DAY, -180, CAST(GETDATE() AS DATE)), DATEADD(DAY, 320, CAST(GETDATE() AS DATE)),
           N'Premium', N'Detail for MANAGER_APPROVED test order'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-TEST-102' AND p.product_code = 'WHEAT-01';
END;

IF NOT EXISTS (SELECT 1 FROM IMPORT_DETAIL WHERE import_id = (SELECT import_id FROM IMPORT_ORDER WHERE invoice_number = 'INV-IMPORT-TEST-103') AND batch_code = 'BATCH-CORN-T103')
BEGIN
    INSERT INTO IMPORT_DETAIL(import_id, product_id, batch_code, quantity, unit, manufacturing_date, expiry_date, quality, notes)
    SELECT io.import_id, p.product_id, 'BATCH-CORN-T103', 180, N'KG',
           DATEADD(DAY, -120, CAST(GETDATE() AS DATE)), DATEADD(DAY, 260, CAST(GETDATE() AS DATE)),
           N'Grade B', N'Detail for CANCELLED test order'
    FROM IMPORT_ORDER io, PRODUCT p
    WHERE io.invoice_number = 'INV-IMPORT-TEST-103' AND p.product_code = 'CORN-01';
END;

IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'EXPORT_ORDER')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-PA-001')
    BEGIN
        INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, warehouse_id, destination_country, transport_mode, incoterm, export_date, assigned_to, total_quantity, status, created_date, created_by)
        SELECT 'EXP-TEST-PA-001', N'Cong ty Test Pending Approval', w.warehouse_name, w.warehouse_id, 'JP', 'SEA', 'FOB',
               CAST(DATEADD(DAY, 3, GETDATE()) AS DATE), u.user_id, 250, 'PENDING_APPROVAL', DATEADD(HOUR, -6, SYSDATETIME()), N'partner'
        FROM WAREHOUSE w
        LEFT JOIN [USER] u ON u.username = 'manager'
        WHERE w.warehouse_name = N'Kho Ha Noi A';
    END;

    IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-PI-001')
    BEGIN
        INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, warehouse_id, destination_country, transport_mode, incoterm, export_date, assigned_to, total_quantity, status, created_date, created_by)
        SELECT 'EXP-TEST-PI-001', N'Cong ty Test Pending Import', w.warehouse_name, w.warehouse_id, 'KR', 'ROAD', 'DAP',
               CAST(DATEADD(DAY, 5, GETDATE()) AS DATE), u.user_id, 900, 'PENDING_IMPORT', DATEADD(HOUR, -10, SYSDATETIME()), N'manager'
        FROM WAREHOUSE w
        LEFT JOIN [USER] u ON u.username = 'manager'
        WHERE w.warehouse_name = N'Kho Ha Noi B';
    END;

    IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-CAN-001')
    BEGIN
        INSERT INTO EXPORT_ORDER(export_code, partner_name, warehouse_name, warehouse_id, destination_country, transport_mode, incoterm, export_date, assigned_to, total_quantity, status, created_date, created_by)
        SELECT 'EXP-TEST-CAN-001', N'Cong ty Test Cancelled', w.warehouse_name, w.warehouse_id, 'SG', 'SEA', 'CIF',
               CAST(DATEADD(DAY, -1, GETDATE()) AS DATE), u.user_id, 100, 'CANCELLED', DATEADD(DAY, -2, SYSDATETIME()), N'manager'
        FROM WAREHOUSE w
        LEFT JOIN [USER] u ON u.username = 'staff'
        WHERE w.warehouse_name = N'Kho Ha Noi A';
    END;
END;

IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'EXPORT_ORDER_ITEM')
BEGIN
    IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-PA-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'RICE-01'))
    BEGIN
        INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity, hs_code, eccn_code)
        SELECT e.id, p.product_id, 150, '1006.30.00', 'EAR99'
        FROM EXPORT_ORDER e, PRODUCT p
        WHERE e.export_code = 'EXP-TEST-PA-001' AND p.product_code = 'RICE-01';
    END;

    IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-PA-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'CORN-01'))
    BEGIN
        INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity, hs_code, eccn_code)
        SELECT e.id, p.product_id, 100, '1005.90.00', 'EAR99'
        FROM EXPORT_ORDER e, PRODUCT p
        WHERE e.export_code = 'EXP-TEST-PA-001' AND p.product_code = 'CORN-01';
    END;

    IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-PI-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'WHEAT-01'))
    BEGIN
        INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity, hs_code, eccn_code)
        SELECT e.id, p.product_id, 900, '1001.99.00', 'EAR99'
        FROM EXPORT_ORDER e, PRODUCT p
        WHERE e.export_code = 'EXP-TEST-PI-001' AND p.product_code = 'WHEAT-01';
    END;

    IF NOT EXISTS (SELECT 1 FROM EXPORT_ORDER_ITEM WHERE export_order_id = (SELECT id FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-CAN-001') AND product_id = (SELECT product_id FROM PRODUCT WHERE product_code = 'RICE-01'))
    BEGIN
        INSERT INTO EXPORT_ORDER_ITEM(export_order_id, product_id, quantity, hs_code, eccn_code)
        SELECT e.id, p.product_id, 100, '1006.30.00', 'EAR99'
        FROM EXPORT_ORDER e, PRODUCT p
        WHERE e.export_code = 'EXP-TEST-CAN-001' AND p.product_code = 'RICE-01';
    END;
END;

DECLARE @ExpApprovedId BIGINT = (SELECT TOP 1 id FROM EXPORT_ORDER WHERE export_code = 'EXP-APPROVED-001');
DECLARE @ExpDraftId BIGINT = (SELECT TOP 1 id FROM EXPORT_ORDER WHERE export_code = 'EXP-DRAFT-001');
DECLARE @ExpTestPendingApprovalId BIGINT = (SELECT TOP 1 id FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-PA-001');
DECLARE @ExpTestPendingImportId BIGINT = (SELECT TOP 1 id FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-PI-001');
DECLARE @ExpTestCancelledId BIGINT = (SELECT TOP 1 id FROM EXPORT_ORDER WHERE export_code = 'EXP-TEST-CAN-001');
DECLARE @BatchRiceId BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-001');
DECLARE @BatchRiceTest2Id BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-RICE-002');
DECLARE @BatchCornId BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-CORN-001');
DECLARE @BatchWheatId BIGINT = (SELECT TOP 1 batch_id FROM INVENTORY_BATCH WHERE batch_code = 'BATCH-WHEAT-001');
DECLARE @RiceId BIGINT = (SELECT TOP 1 product_id FROM PRODUCT WHERE product_code = 'RICE-01');
DECLARE @CornId BIGINT = (SELECT TOP 1 product_id FROM PRODUCT WHERE product_code = 'CORN-01');
DECLARE @WheatId BIGINT = (SELECT TOP 1 product_id FROM PRODUCT WHERE product_code = 'WHEAT-01');
DECLARE @AssigneeManager BIGINT = (SELECT TOP 1 user_id FROM [USER] WHERE username = 'manager');

IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'EXPORT_RESERVATION')
BEGIN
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

    IF @ExpTestPendingApprovalId IS NOT NULL AND @BatchRiceTest2Id IS NOT NULL AND @RiceId IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM EXPORT_RESERVATION WHERE export_order_id = @ExpTestPendingApprovalId AND batch_id = @BatchRiceTest2Id
    )
    BEGIN
        INSERT INTO EXPORT_RESERVATION(export_order_id, batch_id, product_id, reserved_quantity, created_at)
        VALUES (@ExpTestPendingApprovalId, @BatchRiceTest2Id, @RiceId, 90, DATEADD(HOUR, -2, SYSDATETIME()));
    END;

    IF @ExpTestPendingImportId IS NOT NULL AND @BatchWheatId IS NOT NULL AND @WheatId IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM EXPORT_RESERVATION WHERE export_order_id = @ExpTestPendingImportId AND batch_id = @BatchWheatId
    )
    BEGIN
        INSERT INTO EXPORT_RESERVATION(export_order_id, batch_id, product_id, reserved_quantity, created_at)
        VALUES (@ExpTestPendingImportId, @BatchWheatId, @WheatId, 220, DATEADD(HOUR, -4, SYSDATETIME()));
    END;

    IF @ExpTestCancelledId IS NOT NULL AND @BatchRiceId IS NOT NULL AND @RiceId IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM EXPORT_RESERVATION WHERE export_order_id = @ExpTestCancelledId AND batch_id = @BatchRiceId
    )
    BEGIN
        INSERT INTO EXPORT_RESERVATION(export_order_id, batch_id, product_id, reserved_quantity, created_at)
        VALUES (@ExpTestCancelledId, @BatchRiceId, @RiceId, 40, DATEADD(DAY, -1, SYSDATETIME()));
    END;
END;

IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'EXPORT_COMPLIANCE_ISSUE')
BEGIN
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
            N'Missing CO document for approved export order.',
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
            N'HS code has not been validated yet.',
            @AssigneeManager,
            DATEADD(HOUR, 24, SYSDATETIME()),
            'OPEN',
            DATEADD(HOUR, -2, SYSDATETIME())
        );
    END;

    IF @ExpTestPendingApprovalId IS NOT NULL AND @AssigneeManager IS NOT NULL AND NOT EXISTS (
        SELECT 1
        FROM EXPORT_COMPLIANCE_ISSUE
        WHERE export_order_id = @ExpTestPendingApprovalId AND reason_code = 'PACKING_LIST'
    )
    BEGIN
        INSERT INTO EXPORT_COMPLIANCE_ISSUE(
            export_order_id, check_type, reason_code, reason_message, assignee_user_id, sla_due_at, status, created_at
        )
        VALUES (
            @ExpTestPendingApprovalId,
            'DOCUMENT',
            'PACKING_LIST',
            N'Missing packing list detail for pending approval export order.',
            @AssigneeManager,
            DATEADD(HOUR, 18, SYSDATETIME()),
            'OPEN',
            DATEADD(MINUTE, -45, SYSDATETIME())
        );
    END;

    IF @ExpTestPendingImportId IS NOT NULL AND @AssigneeManager IS NOT NULL AND NOT EXISTS (
        SELECT 1
        FROM EXPORT_COMPLIANCE_ISSUE
        WHERE export_order_id = @ExpTestPendingImportId AND reason_code = 'STOCK_SHORTAGE'
    )
    BEGIN
        INSERT INTO EXPORT_COMPLIANCE_ISSUE(
            export_order_id, check_type, reason_code, reason_message, assignee_user_id, sla_due_at, status, created_at
        )
        VALUES (
            @ExpTestPendingImportId,
            'INVENTORY',
            'STOCK_SHORTAGE',
            N'Projected stock is not enough for this pending import export order.',
            @AssigneeManager,
            DATEADD(HOUR, 10, SYSDATETIME()),
            'OPEN',
            DATEADD(HOUR, -3, SYSDATETIME())
        );
    END;

    IF @ExpTestCancelledId IS NOT NULL AND @AssigneeManager IS NOT NULL AND NOT EXISTS (
        SELECT 1
        FROM EXPORT_COMPLIANCE_ISSUE
        WHERE export_order_id = @ExpTestCancelledId AND reason_code = 'CUSTOMS_HOLD'
    )
    BEGIN
        INSERT INTO EXPORT_COMPLIANCE_ISSUE(
            export_order_id, check_type, reason_code, reason_message, assignee_user_id, sla_due_at, status, created_at
        )
        VALUES (
            @ExpTestCancelledId,
            'CUSTOMS',
            'CUSTOMS_HOLD',
            N'Cancelled export order due to customs hold review.',
            @AssigneeManager,
            DATEADD(HOUR, -6, SYSDATETIME()),
            'RESOLVED',
            DATEADD(DAY, -1, SYSDATETIME())
        );
    END;
END;
