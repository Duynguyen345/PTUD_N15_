-- Chạy sau 036 trên CSDL cần nâng cấp. Các dòng cũ tiếp tục dùng giá đã lưu.
SET XACT_ABORT ON;
BEGIN TRAN;
IF COL_LENGTH('dbo.PhieuKham','tenDonThuoc') IS NULL
    ALTER TABLE dbo.PhieuKham ADD tenDonThuoc nvarchar(200) NULL;
IF COL_LENGTH('dbo.PhieuKham','thoiDiemTiepNhan') IS NULL
    ALTER TABLE dbo.PhieuKham ADD thoiDiemTiepNhan datetime2 NOT NULL DEFAULT SYSDATETIME();
IF OBJECT_ID('dbo.ChiTietDieuTriRang') IS NULL
BEGIN
    CREATE TABLE dbo.ChiTietDieuTriRang (
        maPhieuKham varchar(15) NOT NULL,
        maDichVu varchar(6) NOT NULL,
        soRang varchar(2) NOT NULL,
        donGia decimal(18,2) NOT NULL CHECK (donGia >= 0),
        tinhTrang nvarchar(1000) NOT NULL DEFAULT N'',
        trangThai varchar(8) NOT NULL CHECK (trangThai IN ('CHO','DANG','XONG','HUY')),
        PRIMARY KEY (maPhieuKham, maDichVu, soRang),
        FOREIGN KEY (maPhieuKham, maDichVu) REFERENCES dbo.ChiDinhDichVu(maPhieuKham, maDichVu)
    );
    CREATE TABLE dbo.TienTrinhDieuTri (
        id varchar(36) NOT NULL PRIMARY KEY,
        maPhieuKham varchar(15) NOT NULL,
        maDichVu varchar(6) NOT NULL,
        soRang varchar(2) NOT NULL,
        ngay date NOT NULL,
        maBacSi varchar(12) NOT NULL REFERENCES dbo.NhanVien,
        nguoiGhi varchar(12) NOT NULL REFERENCES dbo.NhanVien,
        ghiChu nvarchar(2000) NOT NULL DEFAULT N'',
        trangThai varchar(8) NOT NULL CHECK (trangThai IN ('CHO','DANG','XONG','HUY')),
        FOREIGN KEY (maPhieuKham, maDichVu, soRang)
            REFERENCES dbo.ChiTietDieuTriRang(maPhieuKham, maDichVu, soRang)
    );
END;
IF COL_LENGTH('dbo.ChiTietDieuTriRang','maKeHoach') IS NULL
    ALTER TABLE dbo.ChiTietDieuTriRang ADD maKeHoach varchar(36) NOT NULL DEFAULT CONVERT(varchar(36),NEWID());
IF COL_LENGTH('dbo.TienTrinhDieuTri','thuTu') IS NULL
BEGIN
    ALTER TABLE dbo.TienTrinhDieuTri ADD thuTu int NOT NULL DEFAULT 0;
    EXEC(N';WITH ordered AS (
        SELECT thuTu,ROW_NUMBER() OVER(PARTITION BY maPhieuKham,maDichVu,soRang ORDER BY ngay,id) n
        FROM dbo.TienTrinhDieuTri
    ) UPDATE ordered SET thuTu=n');
END;
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.ChiTietDieuTriRang') AND name='IX_DieuTriRang_KeHoach')
    EXEC(N'CREATE INDEX IX_DieuTriRang_KeHoach ON dbo.ChiTietDieuTriRang(maKeHoach,maPhieuKham) INCLUDE(trangThai)');
COMMIT;
