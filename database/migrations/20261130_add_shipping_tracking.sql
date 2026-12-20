IF COL_LENGTH('dbo.hoa_don', 'don_vi_van_chuyen') IS NULL
    ALTER TABLE dbo.hoa_don ADD don_vi_van_chuyen nvarchar(100) NULL;
GO

IF COL_LENGTH('dbo.hoa_don', 'ma_van_don') IS NULL
    ALTER TABLE dbo.hoa_don ADD ma_van_don nvarchar(100) NULL;
GO
