-- The address entity and customer flows persist recipient details, but the
-- original dia_chi_khach_hang table does not contain these nullable columns.
-- Safe to run repeatedly; existing address rows remain unchanged.
IF COL_LENGTH('dbo.dia_chi_khach_hang', 'ten_nguoi_nhan') IS NULL
    ALTER TABLE dbo.dia_chi_khach_hang ADD ten_nguoi_nhan nvarchar(255) NULL;
GO
IF COL_LENGTH('dbo.dia_chi_khach_hang', 'so_dien_thoai') IS NULL
    ALTER TABLE dbo.dia_chi_khach_hang ADD so_dien_thoai varchar(255) NULL;
GO
