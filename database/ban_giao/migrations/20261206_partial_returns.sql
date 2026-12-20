/* Independent partial exchange/return tickets. Apply once to the STRIKER SQL Server database. */
DECLARE @backfillReturnVoucherSnapshots BIT = CASE WHEN COL_LENGTH('dbo.hoa_don', 'tien_giam_hang_da_ap_dung') IS NULL THEN 1 ELSE 0 END;
IF COL_LENGTH('dbo.hoa_don', 'tien_giam_hang_da_ap_dung') IS NULL
    ALTER TABLE dbo.hoa_don ADD tien_giam_hang_da_ap_dung DECIMAL(18,2) NOT NULL
        CONSTRAINT DF_hoa_don_tien_giam_hang_da_ap_dung DEFAULT (0);
IF COL_LENGTH('dbo.hoa_don', 'tien_giam_ship_da_ap_dung') IS NULL
    ALTER TABLE dbo.hoa_don ADD tien_giam_ship_da_ap_dung DECIMAL(18,2) NOT NULL
        CONSTRAINT DF_hoa_don_tien_giam_ship_da_ap_dung DEFAULT (0);

/* Backfill historical voucher values from the voucher definition currently attached to each invoice. */
IF @backfillReturnVoucherSnapshots = 1
BEGIN
UPDATE hd
SET tien_giam_hang_da_ap_dung = CASE WHEN pg.id IS NULL THEN 0 ELSE
        CASE WHEN UPPER(ISNULL(pg.loai_phieu_giam_gia, '')) IN ('PHAN_TRAM', 'PERCENTAGE')
             THEN CASE WHEN pg.so_tien_giam_toi_da IS NULL
                       THEN FLOOR(ISNULL(hd.tien_san_pham, 0) * ISNULL(pg.phan_tram_giam_gia, 0) / 100.0)
                       ELSE IIF(FLOOR(ISNULL(hd.tien_san_pham, 0) * ISNULL(pg.phan_tram_giam_gia, 0) / 100.0) < pg.so_tien_giam_toi_da,
                                FLOOR(ISNULL(hd.tien_san_pham, 0) * ISNULL(pg.phan_tram_giam_gia, 0) / 100.0), pg.so_tien_giam_toi_da) END
             ELSE COALESCE(pg.so_tien_giam_toi_da, pg.phan_tram_giam_gia, 0) END
        END,
    tien_giam_ship_da_ap_dung = CASE WHEN ps.id IS NULL THEN 0 ELSE
        CASE WHEN UPPER(ISNULL(ps.loai_phieu_giam_gia, '')) IN ('PHAN_TRAM', 'PERCENTAGE')
             THEN CASE WHEN ps.so_tien_giam_toi_da IS NULL
                       THEN FLOOR(ISNULL(hd.phi_van_chuyen, 0) * ISNULL(ps.phan_tram_giam_gia, 0) / 100.0)
                       ELSE IIF(FLOOR(ISNULL(hd.phi_van_chuyen, 0) * ISNULL(ps.phan_tram_giam_gia, 0) / 100.0) < ps.so_tien_giam_toi_da,
                                FLOOR(ISNULL(hd.phi_van_chuyen, 0) * ISNULL(ps.phan_tram_giam_gia, 0) / 100.0), ps.so_tien_giam_toi_da) END
             ELSE COALESCE(ps.so_tien_giam_toi_da, ps.phan_tram_giam_gia, 0) END
        END
FROM dbo.hoa_don hd
LEFT JOIN dbo.phieu_giam_gia pg ON pg.id = hd.id_phieu_giam_gia
LEFT JOIN dbo.phieu_giam_gia ps ON ps.id = hd.id_phieu_giam_gia_phi_ship;
END;

IF OBJECT_ID('dbo.phieu_doi_tra', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.phieu_doi_tra (
        id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_phieu_doi_tra PRIMARY KEY,
        id_hoa_don INT NOT NULL,
        nguon_tao VARCHAR(10) NOT NULL,
        loai_yeu_cau VARCHAR(12) NOT NULL,
        trang_thai VARCHAR(12) NOT NULL CONSTRAINT DF_phieu_doi_tra_trang_thai DEFAULT ('CHO_DUYET'),
        ly_do NVARCHAR(1000) NOT NULL,
        ghi_chu_xu_ly NVARCHAR(1000) NULL,
        tong_tien_hoan DECIMAL(18,2) NOT NULL CONSTRAINT DF_phieu_doi_tra_tien_hoan DEFAULT (0),
        tong_tien_thu_them DECIMAL(18,2) NOT NULL CONSTRAINT DF_phieu_doi_tra_tien_thu_them DEFAULT (0),
        phuong_thuc_hoan NVARCHAR(40) NULL,
        phuong_thuc_thu_them NVARCHAR(40) NULL,
        da_xac_nhan_hoan_tien BIT NOT NULL CONSTRAINT DF_phieu_doi_tra_xac_nhan_hoan DEFAULT (0),
        da_xac_nhan_thu_them BIT NOT NULL CONSTRAINT DF_phieu_doi_tra_xac_nhan_thu DEFAULT (0),
        id_nhan_vien_xu_ly INT NULL,
        ngay_tao DATETIME2(3) NOT NULL CONSTRAINT DF_phieu_doi_tra_ngay_tao DEFAULT (SYSDATETIME()),
        ngay_cap_nhat DATETIME2(3) NOT NULL CONSTRAINT DF_phieu_doi_tra_ngay_cap_nhat DEFAULT (SYSDATETIME()),
        ngay_hoan_tat DATETIME2(3) NULL,
        CONSTRAINT FK_phieu_doi_tra_hoa_don FOREIGN KEY (id_hoa_don) REFERENCES dbo.hoa_don(id),
        CONSTRAINT FK_phieu_doi_tra_nhan_vien FOREIGN KEY (id_nhan_vien_xu_ly) REFERENCES dbo.nhan_vien(id),
        CONSTRAINT CK_phieu_doi_tra_nguon CHECK (nguon_tao IN ('ONLINE','POS')),
        CONSTRAINT CK_phieu_doi_tra_loai CHECK (loai_yeu_cau IN ('DOI_HANG','TRA_HANG')),
        CONSTRAINT CK_phieu_doi_tra_trang_thai CHECK (trang_thai IN ('CHO_DUYET','DA_DUYET','HOAN_TAT','TU_CHOI','DA_HUY')),
        CONSTRAINT CK_phieu_doi_tra_tien CHECK (tong_tien_hoan >= 0 AND tong_tien_thu_them >= 0)
    );
    CREATE INDEX IX_phieu_doi_tra_hoa_don_status ON dbo.phieu_doi_tra(id_hoa_don, trang_thai);
    CREATE INDEX IX_phieu_doi_tra_status_date ON dbo.phieu_doi_tra(trang_thai, ngay_tao DESC);
END;

IF OBJECT_ID('dbo.phieu_doi_tra_chi_tiet', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.phieu_doi_tra_chi_tiet (
        id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_phieu_doi_tra_chi_tiet PRIMARY KEY,
        id_phieu_doi_tra INT NOT NULL,
        id_hoa_don_chi_tiet INT NOT NULL,
        id_ctsp_cu INT NOT NULL,
        id_ctsp_moi INT NULL,
        so_luong_tra INT NOT NULL,
        don_gia_hoan DECIMAL(18,2) NOT NULL,
        don_gia_hang_doi DECIMAL(18,2) NOT NULL CONSTRAINT DF_phieu_doi_tra_ct_gia_doi DEFAULT (0),
        tinh_trang_hang VARCHAR(12) NULL,
        CONSTRAINT FK_phieu_doi_tra_ct_phieu FOREIGN KEY (id_phieu_doi_tra) REFERENCES dbo.phieu_doi_tra(id),
        CONSTRAINT FK_phieu_doi_tra_ct_hdct FOREIGN KEY (id_hoa_don_chi_tiet) REFERENCES dbo.hoa_don_chi_tiet(id),
        CONSTRAINT FK_phieu_doi_tra_ct_ctsp_cu FOREIGN KEY (id_ctsp_cu) REFERENCES dbo.chi_tiet_san_pham(id),
        CONSTRAINT FK_phieu_doi_tra_ct_ctsp_moi FOREIGN KEY (id_ctsp_moi) REFERENCES dbo.chi_tiet_san_pham(id),
        CONSTRAINT CK_phieu_doi_tra_ct_so_luong CHECK (so_luong_tra > 0),
        CONSTRAINT CK_phieu_doi_tra_ct_tien CHECK (don_gia_hoan >= 0 AND don_gia_hang_doi >= 0),
        CONSTRAINT CK_phieu_doi_tra_ct_tinh_trang CHECK (tinh_trang_hang IS NULL OR tinh_trang_hang IN ('DAT_CHUAN','HANG_LOI'))
    );
    CREATE INDEX IX_phieu_doi_tra_ct_hdct ON dbo.phieu_doi_tra_chi_tiet(id_hoa_don_chi_tiet);
END;

IF OBJECT_ID('dbo.anh_doi_tra', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.anh_doi_tra (
        id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_anh_doi_tra PRIMARY KEY,
        id_phieu_doi_tra INT NOT NULL,
        duong_dan NVARCHAR(1000) NOT NULL,
        ngay_tao DATETIME2(3) NOT NULL CONSTRAINT DF_anh_doi_tra_ngay_tao DEFAULT (SYSDATETIME()),
        CONSTRAINT FK_anh_doi_tra_phieu FOREIGN KEY (id_phieu_doi_tra) REFERENCES dbo.phieu_doi_tra(id)
    );
    CREATE INDEX IX_anh_doi_tra_phieu ON dbo.anh_doi_tra(id_phieu_doi_tra);
END;
