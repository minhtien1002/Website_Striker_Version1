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
