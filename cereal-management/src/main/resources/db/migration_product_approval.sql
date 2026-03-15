-- Migration: Add approval and image support to Product table
-- Purpose: Support product approval workflow for Manager and Staff

ALTER TABLE [product] 
ADD 
    [image_path] NVARCHAR(500),
    [approval_status] VARCHAR(20) DEFAULT 'APPROVED',
    [created_by] BIGINT,
    [created_date] DATETIME2 DEFAULT GETDATE();

-- Create index for approval_status for faster queries
CREATE INDEX idx_product_approval_status ON [product]([approval_status]);

-- Add foreign key constraint if user table exists
IF EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = '[USER]')
BEGIN
    ALTER TABLE [product]
    ADD CONSTRAINT fk_product_created_by 
    FOREIGN KEY ([created_by]) 
    REFERENCES [user]([user_id]);
END
