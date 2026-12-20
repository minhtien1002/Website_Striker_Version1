-- Store product and shipping vouchers independently for online orders.
-- Safe to run more than once on SQL Server.
IF COL_LENGTH(N'dbo.hoa_don', N'id_phieu_giam_gia_phi_ship') IS NULL
BEGIN
    ALTER TABLE dbo.hoa_don ADD id_phieu_giam_gia_phi_ship INT NULL;
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.foreign_keys
    WHERE name = N'FK_HoaDon_PhieuGiamGiaPhiShip'
      AND parent_object_id = OBJECT_ID(N'dbo.hoa_don')
)
BEGIN
    ALTER TABLE dbo.hoa_don
        ADD CONSTRAINT FK_HoaDon_PhieuGiamGiaPhiShip
        FOREIGN KEY (id_phieu_giam_gia_phi_ship)
        REFERENCES dbo.phieu_giam_gia(id);
END;
GO
