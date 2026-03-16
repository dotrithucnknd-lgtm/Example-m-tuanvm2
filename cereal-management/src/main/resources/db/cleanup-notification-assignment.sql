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
        title LIKE N'%Phân việc%'
        OR title LIKE N'%Giao việc%'
        OR title LIKE N'%Phan viec%'
        OR title LIKE N'%Giao viec%'
        OR content LIKE N'%Phân việc%'
        OR content LIKE N'%Giao việc%'
        OR content LIKE N'%Phan viec%'
        OR content LIKE N'%Giao viec%'
      );

/* 4) Drop assignment table if present. */
IF OBJECT_ID(N'NOTIFICATION_ASSIGNMENT', N'U') IS NOT NULL
BEGIN
    DROP TABLE NOTIFICATION_ASSIGNMENT;
END;

COMMIT TRANSACTION;
