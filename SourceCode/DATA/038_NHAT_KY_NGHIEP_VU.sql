-- 038: Bảng NhatKyNghiepVu phục vụ đối soát thay ca bác sĩ và thao tác điều hành.
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
SET NOCOUNT ON;

BEGIN TRAN;

IF OBJECT_ID('dbo.NhatKyNghiepVu', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.NhatKyNghiepVu (
        id                  bigint IDENTITY(1,1) PRIMARY KEY,
        thoiDiem            datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
        maNhanVienThucHien  varchar(12)  NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        loaiNghiepVu        varchar(40)  NOT NULL,
        doiTuong            nvarchar(120) NULL,
        chiTiet             nvarchar(2000) NOT NULL,
        lyDo                nvarchar(500) NOT NULL
    );
    CREATE INDEX IX_NhatKyNghiepVu_ThoiDiem ON dbo.NhatKyNghiepVu(thoiDiem DESC, loaiNghiepVu);
END;

COMMIT;
PRINT N'038_NHAT_KY_NGHIEP_VU OK';
