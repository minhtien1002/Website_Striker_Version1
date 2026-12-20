/* =========================================================================
   Database_STRIKER_Final - FILE DATABASE MOI (SCHEMA + DU LIEU)
   Cap nhat schema: 2026-12-20
   Chi dung cho database moi/dev/test; script dung neu database da ton tai.
   ========================================================================= */
USE [master]
GO
IF DB_ID(N'Database_STRIKER_Final') IS NOT NULL
BEGIN
    THROW 51000, N'Database_STRIKER_Final already exists. This fresh-install script stopped to preserve existing data; use reviewed migrations for an upgrade.', 1;
END;
GO
CREATE DATABASE [Database_STRIKER_Final]
GO
USE [Database_STRIKER_Final]
GO

/* ============================ TABLES ============================ */
CREATE TABLE [dbo].[anh_san_pham] (
    [id] int IDENTITY(1,1) NOT NULL,
    [url_anh] nvarchar(max) NULL,
    [la_anh_dai_dien] bit NULL CONSTRAINT [DF__anh_san_p__la_an__6754599E] DEFAULT ((0)),
    [ngay_tao] datetime NULL CONSTRAINT [DF__anh_san_p__ngay___68487DD7] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__anh_san_p__ngay___693CA210] DEFAULT (getdate()),
    [deleted] bit NOT NULL CONSTRAINT [DF__anh_san_p__delet__6A30C649] DEFAULT ((0)),
    CONSTRAINT [PK__anh_san___3213E83F3275A2D9] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[chat_lieu] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ten_chat_lieu] nvarchar(100) NOT NULL,
    [ma_chat_lieu] nvarchar(255) NULL,
    [ngay_tao] datetime NULL CONSTRAINT [DF__chat_lieu__ngay___6B24EA82] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__chat_lieu__ngay___6C190EBB] DEFAULT (getdate()),
    [deleted] bit NOT NULL CONSTRAINT [DF__chat_lieu__delet__6D0D32F4] DEFAULT ((0)),
    [mo_ta] nvarchar(500) NULL,
    CONSTRAINT [PK__chat_lie__3213E83FAC800801] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[chi_tiet_dot_giam_gia] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_dot_giam_gia] int NOT NULL,
    [id_chi_tiet_sp] int NOT NULL,
    [ma] nvarchar(255) NULL,
    [gia_ban_dau] decimal(18, 2) NOT NULL,
    [gia_sau_khi_giam] decimal(18, 2) NOT NULL,
    [deleted] bit NOT NULL,
    CONSTRAINT [PK__chi_tiet__3213E83F288AF11B] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[chi_tiet_san_pham] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_mau_sac] int NULL,
    [id_kich_co] int NULL,
    [id_san_pham] int NULL,
    [ma] nvarchar(255) NULL,
    [so_luong_ton_kho] int NOT NULL CONSTRAINT [DF__chi_tiet___so_lu__6E01572D] DEFAULT ((0)),
    [mo_ta_chi_tiet] nvarchar(500) NULL,
    [gia_ban] decimal(19, 2) NOT NULL,
    [ngay_nhap] datetime NULL CONSTRAINT [DF__chi_tiet___ngay___6EF57B66] DEFAULT (getdate()),
    [ngay_tao] datetime NULL CONSTRAINT [DF__chi_tiet___ngay___6FE99F9F] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__chi_tiet___ngay___70DDC3D8] DEFAULT (getdate()),
    [deleted] bit NULL,
    [id_anh_san_pham] int NULL,
    [so_luong_da_ban] int NOT NULL CONSTRAINT [DF_ctsp_so_luong_da_ban] DEFAULT ((0)),
    CONSTRAINT [PK__chi_tiet__3213E83F6327DE02] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[danh_muc] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ten_danh_muc] nvarchar(100) NOT NULL,
    [ma_danh_muc] nvarchar(255) NULL,
    [ngay_tao] datetime NULL CONSTRAINT [DF__danh_muc__ngay_t__74AE54BC] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__danh_muc__ngay_c__75A278F5] DEFAULT (getdate()),
    [deleted] bit NOT NULL CONSTRAINT [DF__danh_muc__delete__76969D2E] DEFAULT ((0)),
    [mo_ta] nvarchar(500) NULL,
    CONSTRAINT [PK__danh_muc__3213E83F57A79133] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[dia_chi_khach_hang] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_khach_hang] int NOT NULL,
    [ma] nvarchar(255) NULL,
    [thanh_pho] nvarchar(255) NOT NULL,
    [quan] nvarchar(255) NOT NULL,
    [phuong] nvarchar(255) NOT NULL,
    [dia_chi_cu_the] nvarchar(255) NOT NULL,
    [ten_nguoi_nhan] nvarchar(255) NULL,
    [so_dien_thoai] varchar(255) NULL,
    [mac_dinh] bit NOT NULL CONSTRAINT [DF__dia_chi_k__mac_d__778AC167] DEFAULT ((0)),
    [deleted] bit NOT NULL,
    CONSTRAINT [PK__dia_chi___3213E83FC1D35FAB] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[dot_giam_gia] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ma] nvarchar(255) NULL,
    [ten_dot_giam_gia] nvarchar(255) NOT NULL,
    [loai_giam_gia_ap_dung] nvarchar(255) NOT NULL,
    [gia_tri_giam_gia] decimal(18, 2) NOT NULL,
    [so_tien_giam_toi_da] decimal(18, 2) NOT NULL,
    [ngay_bat_dau] date NULL,
    [ngay_ket_thuc] date NULL,
    [trang_thai] bit NOT NULL CONSTRAINT [DF__dot_giam___trang__787EE5A0] DEFAULT ((1)),
    [deleted] bit NOT NULL,
    CONSTRAINT [PK__dot_giam__3213E83FD5FC5A40] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[gio_hang] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_khach_hang] int NULL,
    [id_hoa_don] int NULL,
    [tong_tien] decimal(18, 2) NOT NULL CONSTRAINT [DF__gio_hang__tong_t__797309D9] DEFAULT ((0)),
    [created_at] datetime NULL CONSTRAINT [DF__gio_hang__create__7A672E12] DEFAULT (getdate()),
    [updated_at] datetime NULL CONSTRAINT [DF__gio_hang__update__7B5B524B] DEFAULT (getdate()),
    CONSTRAINT [PK__gio_hang__3213E83F613C7627] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[gio_hang_chi_tiet] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_gio_hang] int NOT NULL,
    [id_chi_tiet_sp] int NOT NULL,
    [so_luong] int NOT NULL CONSTRAINT [DF__gio_hang___so_lu__7C4F7684] DEFAULT ((1)),
    [gia] decimal(18, 2) NOT NULL,
    [thanh_tien] decimal(18, 2) NOT NULL,
    [created_at] datetime NULL CONSTRAINT [DF__gio_hang___creat__7D439ABD] DEFAULT (getdate()),
    CONSTRAINT [PK__gio_hang__3213E83FAF41F3F0] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[hinh_thuc_thanh_toan] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_hoa_don] int NOT NULL,
    [id_phuong_thuc_thanh_toan] int NOT NULL,
    [tien_chuyen_khoan] decimal(18, 2) NOT NULL CONSTRAINT [DF__hinh_thuc__tien___7E37BEF6] DEFAULT ((0)),
    [tien_mat] decimal(18, 2) NOT NULL CONSTRAINT [DF__hinh_thuc__tien___7F2BE32F] DEFAULT ((0)),
    [ma] nvarchar(255) NULL,
    [deleted] bit NOT NULL,
    CONSTRAINT [PK__hinh_thu__3213E83FE3D3A583] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[hoa_don] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_khach_hang] int NOT NULL,
    -- Giỏ/đơn online chưa được nhân viên xác nhận chưa có người xử lý.
    [id_nhan_vien] int NULL,
    [id_phieu_giam_gia] int NULL,
    [ma] nvarchar(255) NULL,
    [tien_san_pham] decimal(18, 2) NOT NULL,
    [loai_don] nvarchar(255) NOT NULL,
    [phi_van_chuyen] decimal(18, 2) NOT NULL CONSTRAINT [DF__hoa_don__phi_van__00200768] DEFAULT ((0)),
    [tong_tien] numeric(38, 2) NULL,
    [tong_tien_sau_giam] numeric(38, 2) NULL,
    [ghi_chu] nvarchar(255) NULL,
    [don_vi_van_chuyen] nvarchar(100) NULL,
    [ma_van_don] nvarchar(100) NULL,
    [ten_khach_hang] nvarchar(255) NOT NULL,
    [dia_chi_khach_hang] nvarchar(255) NOT NULL,
    [so_dien_thoai_khach_hang] varchar(255) NULL,
    [email] nvarchar(255) NULL,
    [ngay_tao] datetime NOT NULL CONSTRAINT [DF__hoa_don__ngay_ta__01142BA1] DEFAULT (getdate()),
    [ngay_thanh_toan] datetimeoffset(6) NULL,
    [trang_thai] tinyint NOT NULL CONSTRAINT [DF__hoa_don__trang_t__02084FDA] DEFAULT ((1)),
    [deleted] bit NOT NULL,
    [created_at] datetime NOT NULL CONSTRAINT [DF__hoa_don__created__02FC7413] DEFAULT (getdate()),
    [created_by] int NULL,
    [updated_at] datetime2(6) NULL,
    [updated_by] int NULL,
    CONSTRAINT [PK__hoa_don__3213E83F336813A2] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[hoa_don_chi_tiet] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_hoa_don] int NOT NULL,
    [id_chi_tiet_sp] int NOT NULL,
    [ma] nvarchar(255) NULL,
    [gia] decimal(18, 2) NOT NULL,
    [trang_thai] tinyint NOT NULL CONSTRAINT [DF__hoa_don_c__trang__03F0984C] DEFAULT ((1)),
    [ghi_chu] nvarchar(255) NULL,
    [deleted] bit NOT NULL,
    [so_luong] int NOT NULL CONSTRAINT [DF__hoa_don_c__so_lu__04E4BC85] DEFAULT ((1)),
    CONSTRAINT [PK__hoa_don___3213E83F6F0007B3] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[khach_hang] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_tai_khoan] int NULL,
    [ma] nvarchar(255) NULL,
    [ten] nvarchar(255) NULL,
    [gioi_tinh] tinyint NULL,
    [ngay_sinh] datetime2(6) NULL,
    [deleted] bit NULL,
    [created_at] datetime2(6) NULL,
    [created_by] int NULL,
    [updated_at] datetime2(6) NULL,
    [updated_by] int NULL,
    [cccd] nvarchar(255) NULL,
    [id_dia_chi_khach_hang] int NULL,
    CONSTRAINT [PK__khach_ha__3213E83F04C7D5E8] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[kich_co] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ten_kich_co] nvarchar(50) NOT NULL,
    [ma_kich_co] nvarchar(255) NULL,
    [ngay_tao] datetime NULL CONSTRAINT [DF__kich_co__ngay_ta__05D8E0BE] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__kich_co__ngay_ca__06CD04F7] DEFAULT (getdate()),
    [deleted] bit NOT NULL CONSTRAINT [DF__kich_co__deleted__07C12930] DEFAULT ((0)),
    [mo_ta] nvarchar(500) NULL,
    CONSTRAINT [PK__kich_co__3213E83F9BE39AA0] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[lich_su_hoa_don] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_hoa_don] int NOT NULL,
    [id_nhan_vien] int NULL,
    [ma] nvarchar(255) NULL,
    [hanh_dong] nvarchar(255) NULL,
    [thoi_gian] datetimeoffset(6) NULL,
    -- Trạng thái hóa đơn sau thao tác (0-10), không phải cờ xóa mềm.
    [deleted] smallint NULL,
    [ghi_chu] nvarchar(500) NULL,
    CONSTRAINT [PK__lich_su___3213E83F6C1D8441] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[mau_sac] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ten_mau_sac] nvarchar(100) NOT NULL,
    [ma_mau_sac] nvarchar(255) NULL,
    [ma_mau_sac_hex] nvarchar(7) NULL,
    [ngay_tao] datetime NULL CONSTRAINT [DF__mau_sac__ngay_ta__08B54D69] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__mau_sac__ngay_ca__09A971A2] DEFAULT (getdate()),
    [deleted] bit NOT NULL CONSTRAINT [DF__mau_sac__deleted__0A9D95DB] DEFAULT ((0)),
    [mo_ta] nvarchar(500) NULL,
    CONSTRAINT [PK__mau_sac__3213E83F5D28A5AB] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[nhan_vien] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_tai_khoan] int NULL,
    [ma] nvarchar(255) NULL,
    [ten_nhan_vien] nvarchar(255) NULL,
    [ngay_sinh] datetime2(6) NULL,
    [anh_nhan_vien] nvarchar(255) NULL,
    [ghi_chu] nvarchar(255) NULL,
    [thanh_pho] nvarchar(255) NULL,
    [quan] nvarchar(255) NULL,
    [phuong] nvarchar(255) NULL,
    [dia_chi_cu_the] nvarchar(255) NULL,
    [cccd] nvarchar(255) NULL,
    [deleted] bit NULL,
    [created_at] datetimeoffset(6) NULL,
    [created_by] int NULL,
    [updated_at] datetimeoffset(6) NULL,
    [updated_by] int NULL,
    [gioi_tinh] bit NULL,
    CONSTRAINT [PK__nhan_vie__3213E83FA39C3C41] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[phieu_giam_gia] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ma] nvarchar(255) NULL,
    [ten_phieu_giam_gia] nvarchar(255) NULL,
    [loai_phieu_giam_gia] nvarchar(255) NULL,
    [phan_tram_giam_gia] float NULL,
    [so_tien_giam_toi_da] float NULL,
    [hoa_don_toi_thieu] float NULL,
    [so_luong_dung] int NULL,
    [loai_ap_dung] nvarchar(30) NULL,
    [so_luong_phat_hanh] int NULL,
    [so_luot_da_dung] int NULL,
    [gioi_han_moi_khach] int NULL,
    [ngay_bat_dau] datetime2(6) NULL,
    [ngay_ket_thuc] datetime2(6) NULL,
    [trang_thai] bit NULL,
    [rieng_tu] bit NULL,
    [mo_ta] nvarchar(255) NULL,
    [deleted] bit NULL,
    CONSTRAINT [PK__phieu_gi__3213E83F31A6EFB6] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[phieu_giam_gia_ca_nhan] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_phieu_giam_gia] int NULL,
    [id_khach_hang] int NULL,
    [ma] nvarchar(255) NULL,
    [ngay_nhan] datetime2(6) NULL,
    [ngay_het_han] datetime2(6) NULL,
    [trang_thai] bit NULL,
    [deleted] bit NULL,
    CONSTRAINT [PK__phieu_gi__3213E83FF3649F63] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[phuong_thuc_thanh_toan] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ma] nvarchar(255) NULL,
    [kieu_thanh_toan] nvarchar(255) NULL,
    [deleted] bit NULL,
    CONSTRAINT [PK__phuong_t__3213E83F782C0646] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[quyen_han] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ma] nvarchar(255) NULL,
    [cap_quyen_han] int NULL,
    [deleted] bit NULL,
    CONSTRAINT [PK__quyen_ha__3213E83F645C3CAB] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[san_pham] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_danh_muc] int NULL,
    [id_thuong_hieu] int NULL,
    [ma] nvarchar(255) NULL,
    [ten_san_pham] nvarchar(255) NOT NULL,
    [mo_ta_san_pham] nvarchar(max) NULL,
    [gioi_tinh] tinyint NULL,
    [ngay_tao] datetime NULL CONSTRAINT [DF__san_pham__ngay_t__0E6E26BF] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__san_pham__ngay_c__0F624AF8] DEFAULT (getdate()),
    [deleted] bit NULL,
    [id_anh_san_pham] int NULL,
    [id_chat_lieu] int NULL,
    CONSTRAINT [PK__san_pham__3213E83F430A65C1] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[tai_khoan] (
    [id] int IDENTITY(1,1) NOT NULL,
    [id_quyen_han] int NULL,
    [ma] nvarchar(255) NULL,
    [ten_dang_nhap] nvarchar(255) NULL,
    [email] nvarchar(255) NULL,
    [so_dien_thoai] nvarchar(255) NULL,
    [mat_khau] nvarchar(255) NULL,
    [deleted] bit NULL,
    CONSTRAINT [PK__tai_khoa__3213E83F1BA6F8EB] PRIMARY KEY CLUSTERED ([id])
);
GO
CREATE TABLE [dbo].[thuong_hieu] (
    [id] int IDENTITY(1,1) NOT NULL,
    [ten_thuong_hieu] nvarchar(100) NOT NULL,
    [ma_thuong_hieu] nvarchar(255) NULL,
    [ngay_tao] datetime NULL CONSTRAINT [DF__thuong_hi__ngay___10566F31] DEFAULT (getdate()),
    [ngay_cap_nhat] datetime NULL CONSTRAINT [DF__thuong_hi__ngay___114A936A] DEFAULT (getdate()),
    [deleted] bit NOT NULL CONSTRAINT [DF__thuong_hi__delet__123EB7A3] DEFAULT ((0)),
    [mo_ta] nvarchar(500) NULL,
    CONSTRAINT [PK__thuong_h__3213E83F5BE84A93] PRIMARY KEY CLUSTERED ([id])
);
GO

/* ============================ DATA ============================ */
-- anh_san_pham: 40 dong
SET IDENTITY_INSERT [dbo].[anh_san_pham] ON;
SET IDENTITY_INSERT [dbo].[anh_san_pham] OFF;
GO
-- chat_lieu: 16 dong
SET IDENTITY_INSERT [dbo].[chat_lieu] ON;
SET IDENTITY_INSERT [dbo].[chat_lieu] OFF;
GO
-- chi_tiet_dot_giam_gia: 23 dong
SET IDENTITY_INSERT [dbo].[chi_tiet_dot_giam_gia] ON;
SET IDENTITY_INSERT [dbo].[chi_tiet_dot_giam_gia] OFF;
GO
-- chi_tiet_san_pham: 90 dong
SET IDENTITY_INSERT [dbo].[chi_tiet_san_pham] ON;
SET IDENTITY_INSERT [dbo].[chi_tiet_san_pham] OFF;
GO
-- danh_muc: 10 dong
SET IDENTITY_INSERT [dbo].[danh_muc] ON;
SET IDENTITY_INSERT [dbo].[danh_muc] OFF;
GO
-- dia_chi_khach_hang: 24 dong
SET IDENTITY_INSERT [dbo].[dia_chi_khach_hang] ON;
SET IDENTITY_INSERT [dbo].[dia_chi_khach_hang] OFF;
GO
-- dot_giam_gia: 6 dong
SET IDENTITY_INSERT [dbo].[dot_giam_gia] ON;
SET IDENTITY_INSERT [dbo].[dot_giam_gia] OFF;
GO
-- gio_hang: 11 dong
SET IDENTITY_INSERT [dbo].[gio_hang] ON;
SET IDENTITY_INSERT [dbo].[gio_hang] OFF;
GO
-- gio_hang_chi_tiet: 23 dong
SET IDENTITY_INSERT [dbo].[gio_hang_chi_tiet] ON;
SET IDENTITY_INSERT [dbo].[gio_hang_chi_tiet] OFF;
GO
-- hinh_thuc_thanh_toan: 27 dong
SET IDENTITY_INSERT [dbo].[hinh_thuc_thanh_toan] ON;
SET IDENTITY_INSERT [dbo].[hinh_thuc_thanh_toan] OFF;
GO
-- hoa_don: 27 dong
SET IDENTITY_INSERT [dbo].[hoa_don] ON;
SET IDENTITY_INSERT [dbo].[hoa_don] OFF;
GO
-- hoa_don_chi_tiet: 42 dong
SET IDENTITY_INSERT [dbo].[hoa_don_chi_tiet] ON;
SET IDENTITY_INSERT [dbo].[hoa_don_chi_tiet] OFF;
GO
-- khach_hang: 21 dong
SET IDENTITY_INSERT [dbo].[khach_hang] ON;
SET IDENTITY_INSERT [dbo].[khach_hang] OFF;
GO
-- kich_co: 7 dong
SET IDENTITY_INSERT [dbo].[kich_co] ON;
SET IDENTITY_INSERT [dbo].[kich_co] OFF;
GO
-- lich_su_hoa_don: 65 dong
SET IDENTITY_INSERT [dbo].[lich_su_hoa_don] ON;
SET IDENTITY_INSERT [dbo].[lich_su_hoa_don] OFF;
GO
-- mau_sac: 12 dong
SET IDENTITY_INSERT [dbo].[mau_sac] ON;
SET IDENTITY_INSERT [dbo].[mau_sac] OFF;
GO
-- nhan_vien: 8 dong
SET IDENTITY_INSERT [dbo].[nhan_vien] ON;
SET IDENTITY_INSERT [dbo].[nhan_vien] OFF;
GO
-- phieu_giam_gia: 10 dong
SET IDENTITY_INSERT [dbo].[phieu_giam_gia] ON;
SET IDENTITY_INSERT [dbo].[phieu_giam_gia] OFF;
GO
-- phieu_giam_gia_ca_nhan: 16 dong
SET IDENTITY_INSERT [dbo].[phieu_giam_gia_ca_nhan] ON;
SET IDENTITY_INSERT [dbo].[phieu_giam_gia_ca_nhan] OFF;
GO
-- phuong_thuc_thanh_toan: 6 dong
SET IDENTITY_INSERT [dbo].[phuong_thuc_thanh_toan] ON;
SET IDENTITY_INSERT [dbo].[phuong_thuc_thanh_toan] OFF;
GO
-- quyen_han: 3 dong
SET IDENTITY_INSERT [dbo].[quyen_han] ON;
SET IDENTITY_INSERT [dbo].[quyen_han] OFF;
GO
-- san_pham: 30 dong
SET IDENTITY_INSERT [dbo].[san_pham] ON;
SET IDENTITY_INSERT [dbo].[san_pham] OFF;
GO
-- tai_khoan: 28 dong
SET IDENTITY_INSERT [dbo].[tai_khoan] ON;
SET IDENTITY_INSERT [dbo].[tai_khoan] OFF;
GO
-- thuong_hieu: 12 dong
SET IDENTITY_INSERT [dbo].[thuong_hieu] ON;
SET IDENTITY_INSERT [dbo].[thuong_hieu] OFF;
GO

/* ============================ INDEXES ============================ */
CREATE UNIQUE NONCLUSTERED INDEX [UX_chat_lieu_ten] ON [dbo].[chat_lieu] ([ten_chat_lieu]);
GO
CREATE UNIQUE NONCLUSTERED INDEX [UX_danh_muc_ten] ON [dbo].[danh_muc] ([ten_danh_muc]);
GO
CREATE UNIQUE NONCLUSTERED INDEX [UX_kich_co_ten] ON [dbo].[kich_co] ([ten_kich_co]);
GO
CREATE UNIQUE NONCLUSTERED INDEX [UX_mau_sac_ten] ON [dbo].[mau_sac] ([ten_mau_sac]);
GO
CREATE UNIQUE NONCLUSTERED INDEX [UX_thuong_hieu_ten] ON [dbo].[thuong_hieu] ([ten_thuong_hieu]);
GO

/* ============================ FOREIGN KEYS ============================ */
ALTER TABLE [dbo].[chi_tiet_dot_giam_gia] ADD CONSTRAINT [FK_CTDGG_CTSP] FOREIGN KEY ([id_chi_tiet_sp]) REFERENCES [dbo].[chi_tiet_san_pham] ([id]);
GO
ALTER TABLE [dbo].[chi_tiet_dot_giam_gia] ADD CONSTRAINT [FK_CTDGG_DotGiamGia] FOREIGN KEY ([id_dot_giam_gia]) REFERENCES [dbo].[dot_giam_gia] ([id]);
GO
ALTER TABLE [dbo].[chi_tiet_san_pham] ADD CONSTRAINT [FK_CTSP_AnhSP] FOREIGN KEY ([id_anh_san_pham]) REFERENCES [dbo].[anh_san_pham] ([id]);
GO
ALTER TABLE [dbo].[chi_tiet_san_pham] ADD CONSTRAINT [FK_CTSP_KichCo] FOREIGN KEY ([id_kich_co]) REFERENCES [dbo].[kich_co] ([id]);
GO
ALTER TABLE [dbo].[chi_tiet_san_pham] ADD CONSTRAINT [FK_CTSP_MauSac] FOREIGN KEY ([id_mau_sac]) REFERENCES [dbo].[mau_sac] ([id]);
GO
ALTER TABLE [dbo].[chi_tiet_san_pham] ADD CONSTRAINT [FK_CTSP_SanPham] FOREIGN KEY ([id_san_pham]) REFERENCES [dbo].[san_pham] ([id]);
GO
ALTER TABLE [dbo].[dia_chi_khach_hang] ADD CONSTRAINT [FK_DiaChiKH_KhachHang] FOREIGN KEY ([id_khach_hang]) REFERENCES [dbo].[khach_hang] ([id]);
GO
ALTER TABLE [dbo].[gio_hang] ADD CONSTRAINT [FK_GioHang_HoaDon] FOREIGN KEY ([id_hoa_don]) REFERENCES [dbo].[hoa_don] ([id]);
GO
ALTER TABLE [dbo].[gio_hang] ADD CONSTRAINT [FK_GioHang_KhachHang] FOREIGN KEY ([id_khach_hang]) REFERENCES [dbo].[khach_hang] ([id]);
GO
ALTER TABLE [dbo].[gio_hang_chi_tiet] ADD CONSTRAINT [FK_GHCT_CTSP] FOREIGN KEY ([id_chi_tiet_sp]) REFERENCES [dbo].[chi_tiet_san_pham] ([id]);
GO
ALTER TABLE [dbo].[gio_hang_chi_tiet] ADD CONSTRAINT [FK_GHCT_GioHang] FOREIGN KEY ([id_gio_hang]) REFERENCES [dbo].[gio_hang] ([id]);
GO
ALTER TABLE [dbo].[hinh_thuc_thanh_toan] ADD CONSTRAINT [FK_HTTT_HoaDon] FOREIGN KEY ([id_hoa_don]) REFERENCES [dbo].[hoa_don] ([id]);
GO
ALTER TABLE [dbo].[hinh_thuc_thanh_toan] ADD CONSTRAINT [FK_HTTT_PhuongThuc] FOREIGN KEY ([id_phuong_thuc_thanh_toan]) REFERENCES [dbo].[phuong_thuc_thanh_toan] ([id]);
GO
ALTER TABLE [dbo].[hoa_don] ADD CONSTRAINT [FK_HoaDon_KhachHang] FOREIGN KEY ([id_khach_hang]) REFERENCES [dbo].[khach_hang] ([id]);
GO
ALTER TABLE [dbo].[hoa_don] ADD CONSTRAINT [FK_HoaDon_NhanVien] FOREIGN KEY ([id_nhan_vien]) REFERENCES [dbo].[nhan_vien] ([id]);
GO
ALTER TABLE [dbo].[hoa_don] ADD CONSTRAINT [FK_HoaDon_PhieuGiamGia] FOREIGN KEY ([id_phieu_giam_gia]) REFERENCES [dbo].[phieu_giam_gia] ([id]);
GO
ALTER TABLE [dbo].[hoa_don_chi_tiet] ADD CONSTRAINT [FK_HDCT_CTSP] FOREIGN KEY ([id_chi_tiet_sp]) REFERENCES [dbo].[chi_tiet_san_pham] ([id]);
GO
ALTER TABLE [dbo].[hoa_don_chi_tiet] ADD CONSTRAINT [FK_HDCT_HoaDon] FOREIGN KEY ([id_hoa_don]) REFERENCES [dbo].[hoa_don] ([id]);
GO
ALTER TABLE [dbo].[khach_hang] ADD CONSTRAINT [FK_KhachHang_DiaChi] FOREIGN KEY ([id_dia_chi_khach_hang]) REFERENCES [dbo].[dia_chi_khach_hang] ([id]);
GO
ALTER TABLE [dbo].[khach_hang] ADD CONSTRAINT [FK_KhachHang_TaiKhoan] FOREIGN KEY ([id_tai_khoan]) REFERENCES [dbo].[tai_khoan] ([id]);
GO
ALTER TABLE [dbo].[lich_su_hoa_don] ADD CONSTRAINT [FK_LSHD_HoaDon] FOREIGN KEY ([id_hoa_don]) REFERENCES [dbo].[hoa_don] ([id]);
GO
ALTER TABLE [dbo].[lich_su_hoa_don] ADD CONSTRAINT [FK_LSHD_NhanVien] FOREIGN KEY ([id_nhan_vien]) REFERENCES [dbo].[nhan_vien] ([id]);
GO
ALTER TABLE [dbo].[nhan_vien] ADD CONSTRAINT [FK_NhanVien_TaiKhoan] FOREIGN KEY ([id_tai_khoan]) REFERENCES [dbo].[tai_khoan] ([id]);
GO
ALTER TABLE [dbo].[phieu_giam_gia_ca_nhan] ADD CONSTRAINT [FK_PGGCN_KhachHang] FOREIGN KEY ([id_khach_hang]) REFERENCES [dbo].[khach_hang] ([id]);
GO
ALTER TABLE [dbo].[phieu_giam_gia_ca_nhan] ADD CONSTRAINT [FK_PGGCN_PhieuGiamGia] FOREIGN KEY ([id_phieu_giam_gia]) REFERENCES [dbo].[phieu_giam_gia] ([id]);
GO
ALTER TABLE [dbo].[san_pham] ADD CONSTRAINT [FK_SanPham_AnhSP] FOREIGN KEY ([id_anh_san_pham]) REFERENCES [dbo].[anh_san_pham] ([id]);
GO
ALTER TABLE [dbo].[san_pham] ADD CONSTRAINT [FK_SanPham_ChatLieu] FOREIGN KEY ([id_chat_lieu]) REFERENCES [dbo].[chat_lieu] ([id]);
GO
ALTER TABLE [dbo].[san_pham] ADD CONSTRAINT [FK_SanPham_DanhMuc] FOREIGN KEY ([id_danh_muc]) REFERENCES [dbo].[danh_muc] ([id]);
GO
ALTER TABLE [dbo].[san_pham] ADD CONSTRAINT [FK_SanPham_ThuongHieu] FOREIGN KEY ([id_thuong_hieu]) REFERENCES [dbo].[thuong_hieu] ([id]);
GO
ALTER TABLE [dbo].[tai_khoan] ADD CONSTRAINT [FK_TaiKhoan_QuyenHan] FOREIGN KEY ([id_quyen_han]) REFERENCES [dbo].[quyen_han] ([id]);
GO

PRINT N'>>> Hoan tat tao database Database_STRIKER_Final';
GO


/* ===== Included update: migration_20261018_voucher_pham_vi_va_so_luong.sql ===== */
USE [Database_STRIKER_Final]
GO
/*
  Voucher: tách rõ số lượng phát hành, số lượt đã dùng, phạm vi giảm
  (đơn hàng / phí vận chuyển) và giới hạn theo khách.
  Có thể chạy nhiều lần trên SQL Server.
*/
IF COL_LENGTH('dbo.phieu_giam_gia', 'loai_ap_dung') IS NULL
    ALTER TABLE dbo.phieu_giam_gia ADD loai_ap_dung nvarchar(30) NULL;
IF COL_LENGTH('dbo.phieu_giam_gia', 'so_luong_phat_hanh') IS NULL
    ALTER TABLE dbo.phieu_giam_gia ADD so_luong_phat_hanh int NULL;
IF COL_LENGTH('dbo.phieu_giam_gia', 'so_luot_da_dung') IS NULL
    ALTER TABLE dbo.phieu_giam_gia ADD so_luot_da_dung int NULL;
IF COL_LENGTH('dbo.phieu_giam_gia', 'gioi_han_moi_khach') IS NULL
    ALTER TABLE dbo.phieu_giam_gia ADD gioi_han_moi_khach int NULL;
GO

/* Backfill an toàn cho dữ liệu cũ. FREESHIP được nhận diện từ mô tả/mã sẵn có. */
UPDATE dbo.phieu_giam_gia
SET loai_ap_dung = CASE
    WHEN UPPER(ISNULL(ma, '')) LIKE '%FREESHIP%'
      OR UPPER(ISNULL(ten_phieu_giam_gia, '')) LIKE '%PHÍ VẬN CHUYỂN%'
      OR UPPER(ISNULL(mo_ta, '')) LIKE '%PHÍ VẬN CHUYỂN%'
    THEN N'PHI_VAN_CHUYEN' ELSE N'DON_HANG' END
WHERE loai_ap_dung IS NULL;

UPDATE dbo.phieu_giam_gia
SET so_luong_phat_hanh = so_luong_dung,
    so_luot_da_dung = 0
WHERE so_luong_phat_hanh IS NULL OR so_luot_da_dung IS NULL;
GO


/* ===== Included update: 20261127_add_address_recipient_columns.sql ===== */
USE [Database_STRIKER_Final]
GO
-- The address entity and customer flows persist recipient details, but the
-- original dia_chi_khach_hang table does not contain these nullable columns.
-- Safe to run repeatedly; existing address rows remain unchanged.
IF COL_LENGTH('dbo.dia_chi_khach_hang', 'ten_nguoi_nhan') IS NULL
    ALTER TABLE dbo.dia_chi_khach_hang ADD ten_nguoi_nhan nvarchar(255) NULL;
GO
IF COL_LENGTH('dbo.dia_chi_khach_hang', 'so_dien_thoai') IS NULL
    ALTER TABLE dbo.dia_chi_khach_hang ADD so_dien_thoai varchar(255) NULL;
GO


/* ===== Included update: 20261130_add_customer_favorites.sql ===== */
USE [Database_STRIKER_Final]
GO
IF OBJECT_ID(N'dbo.khach_hang_san_pham_yeu_thich', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.khach_hang_san_pham_yeu_thich (
        id INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_khach_hang_san_pham_yeu_thich PRIMARY KEY,
        id_khach_hang INT NOT NULL,
        id_san_pham INT NOT NULL,
        created_at DATETIME2(7) NOT NULL CONSTRAINT DF_kh_sp_yeu_thich_created_at DEFAULT SYSUTCDATETIME(),
        CONSTRAINT UQ_kh_sp_yeu_thich UNIQUE (id_khach_hang, id_san_pham),
        CONSTRAINT FK_kh_sp_yeu_thich_khach_hang FOREIGN KEY (id_khach_hang) REFERENCES dbo.khach_hang(id),
        CONSTRAINT FK_kh_sp_yeu_thich_san_pham FOREIGN KEY (id_san_pham) REFERENCES dbo.san_pham(id)
    );
END;


/* ===== Included update: 20261130_add_shipping_tracking.sql ===== */
USE [Database_STRIKER_Final]
GO
IF COL_LENGTH('dbo.hoa_don', 'don_vi_van_chuyen') IS NULL
    ALTER TABLE dbo.hoa_don ADD don_vi_van_chuyen nvarchar(100) NULL;
GO

IF COL_LENGTH('dbo.hoa_don', 'ma_van_don') IS NULL
    ALTER TABLE dbo.hoa_don ADD ma_van_don nvarchar(100) NULL;
GO


/* ===== Included update: migration_20261130_shipper_contact.sql ===== */
USE [Database_STRIKER_Final]
GO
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


/* ===== Included update: migration_20261203_tach_voucher_phi_ship.sql ===== */
USE [Database_STRIKER_Final]
GO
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


/* ===== Included update: 20261206_partial_returns.sql ===== */
USE [Database_STRIKER_Final]
GO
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

-- The imported demo customer rows use deleted=0, while the current customer
-- service interprets deleted=1 as active. Correct only those original seed rows
-- so sales lookup and dashboard counts work after a fresh database install.
UPDATE dbo.khach_hang
SET deleted = 1
WHERE id BETWEEN 1 AND 20 AND deleted = 0 AND ma <> 'KHACH_LE';

/* ===== Included update: 20261215_return_workflow_completion.sql ===== */
-- Bring clean installs to the same return workflow schema as upgraded databases.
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

/* Existing tickets get one honest snapshot; no historical transitions are fabricated. */
GO
