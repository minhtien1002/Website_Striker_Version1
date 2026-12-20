/* Add a separate customer-facing HEX swatch; keep ma_mau_sac (MSxxx) as the business identifier. */
IF COL_LENGTH('dbo.mau_sac', 'ma_mau_sac_hex') IS NULL
BEGIN
    EXEC(N'ALTER TABLE dbo.mau_sac ADD ma_mau_sac_hex NVARCHAR(7) NULL;');
END;

/* Backfill only the known standard palette entries. Custom/ambiguous names remain NULL
   so they can be explicitly reviewed and assigned a color in the admin screen. */
DECLARE @backfillSql NVARCHAR(MAX) = N'
UPDATE dbo.mau_sac
SET ma_mau_sac_hex = CASE LTRIM(RTRIM(ten_mau_sac))
    WHEN N''Đen'' THEN N''#181B24''
    WHEN N''Trắng'' THEN N''#F7F7F5''
    WHEN N''Đỏ'' THEN N''#CF2E2E''
    WHEN N''Xanh dương'' THEN N''#2460B2''
    WHEN N''Xanh lá'' THEN N''#6D9D28''
    WHEN N''Vàng'' THEN N''#D4AB14''
    WHEN N''Cam'' THEN N''#E6782D''
    WHEN N''Xám'' THEN N''#777D85''
    WHEN N''Tím'' THEN N''#7751A0''
    WHEN N''Hồng'' THEN N''#D77F9A''
    WHEN N''Xanh navy'' THEN N''#1D3158''
    WHEN N''Xanh ngọc'' THEN N''#1C9F9B''
    ELSE ma_mau_sac_hex
END
WHERE ma_mau_sac_hex IS NULL
  AND LTRIM(RTRIM(ten_mau_sac)) IN (
      N''Đen'', N''Trắng'', N''Đỏ'', N''Xanh dương'', N''Xanh lá'', N''Vàng'',
      N''Cam'', N''Xám'', N''Tím'', N''Hồng'', N''Xanh navy'', N''Xanh ngọc''
  );';

EXEC sys.sp_executesql @backfillSql;
