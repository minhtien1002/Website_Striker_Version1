/* Forward-only additions to the independently managed exchange/return workflow. */
IF COL_LENGTH('dbo.phieu_doi_tra', 'phuong_thuc_hoan_yeu_cau') IS NULL
    ALTER TABLE dbo.phieu_doi_tra ADD phuong_thuc_hoan_yeu_cau NVARCHAR(40) NULL;

IF COL_LENGTH('dbo.phieu_doi_tra', 'huong_dan_ban_giao') IS NULL
    ALTER TABLE dbo.phieu_doi_tra ADD huong_dan_ban_giao NVARCHAR(1000) NULL;

IF COL_LENGTH('dbo.phieu_doi_tra', 'ton_kho_bien_the_da_giu') IS NULL
    ALTER TABLE dbo.phieu_doi_tra ADD ton_kho_bien_the_da_giu BIT NOT NULL
        CONSTRAINT DF_phieu_doi_tra_ton_kho_bien_the_da_giu DEFAULT (0);

IF OBJECT_ID('dbo.CK_phieu_doi_tra_trang_thai', 'C') IS NOT NULL
    ALTER TABLE dbo.phieu_doi_tra DROP CONSTRAINT CK_phieu_doi_tra_trang_thai;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_phieu_doi_tra_trang_thai')
    ALTER TABLE dbo.phieu_doi_tra ADD CONSTRAINT CK_phieu_doi_tra_trang_thai
        CHECK (trang_thai IN ('CHO_DUYET','CAN_BO_SUNG','DA_DUYET','HOAN_TAT','TU_CHOI','DA_HUY'));

IF OBJECT_ID('dbo.phieu_doi_tra_lich_su', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.phieu_doi_tra_lich_su (
        id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_phieu_doi_tra_lich_su PRIMARY KEY,
        id_phieu_doi_tra INT NOT NULL,
        trang_thai_cu VARCHAR(12) NULL,
        trang_thai_moi VARCHAR(12) NOT NULL,
        hanh_dong NVARCHAR(80) NOT NULL,
        noi_dung_khach_hang NVARCHAR(1000) NULL,
        tac_nhan VARCHAR(12) NOT NULL,
        id_nhan_vien INT NULL,
        thoi_gian DATETIME2(3) NOT NULL CONSTRAINT DF_phieu_doi_tra_lich_su_thoi_gian DEFAULT (SYSDATETIME()),
        CONSTRAINT FK_phieu_doi_tra_lich_su_phieu FOREIGN KEY (id_phieu_doi_tra) REFERENCES dbo.phieu_doi_tra(id),
        CONSTRAINT FK_phieu_doi_tra_lich_su_nhan_vien FOREIGN KEY (id_nhan_vien) REFERENCES dbo.nhan_vien(id),
        CONSTRAINT CK_phieu_doi_tra_lich_su_tac_nhan CHECK (tac_nhan IN ('KHACH_HANG','NHAN_VIEN','HE_THONG'))
    );
    CREATE INDEX IX_phieu_doi_tra_lich_su_phieu_time
        ON dbo.phieu_doi_tra_lich_su(id_phieu_doi_tra, thoi_gian, id);
END;

/* Existing tickets get one honest snapshot; the migration does not invent earlier transitions. */
INSERT INTO dbo.phieu_doi_tra_lich_su
    (id_phieu_doi_tra, trang_thai_cu, trang_thai_moi, hanh_dong, noi_dung_khach_hang, tac_nhan, id_nhan_vien, thoi_gian)
SELECT p.id, NULL, p.trang_thai, N'TRẠNG THÁI KHI TRIỂN KHAI NHẬT KÝ',
       N'Nhật ký chi tiết được bật từ thời điểm triển khai; đây là trạng thái hiện có, không phải lịch sử chuyển trạng thái trước đó.',
       'HE_THONG', NULL, COALESCE(p.ngay_cap_nhat, p.ngay_tao, SYSDATETIME())
FROM dbo.phieu_doi_tra p
WHERE NOT EXISTS (SELECT 1 FROM dbo.phieu_doi_tra_lich_su h WHERE h.id_phieu_doi_tra = p.id);
