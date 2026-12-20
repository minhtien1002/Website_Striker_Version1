-- Persist the assigned delivery person's contact details on each invoice.
-- Safe to apply more than once (SQL Server).
IF COL_LENGTH(N'dbo.hoa_don', N'ten_shipper') IS NULL
BEGIN
    ALTER TABLE dbo.hoa_don ADD ten_shipper NVARCHAR(100) NULL;
END;

IF COL_LENGTH(N'dbo.hoa_don', N'sdt_shipper') IS NULL
BEGIN
    ALTER TABLE dbo.hoa_don ADD sdt_shipper NVARCHAR(30) NULL;
END;
