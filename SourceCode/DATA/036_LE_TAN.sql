-- Nâng cấp CSDL đã có 035. Không thay đổi chứng từ hoặc tài khoản lịch sử.
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
SET NOCOUNT ON;
IF OBJECT_ID('dbo.DotThanhToan') IS NULL THROW 52010,N'Cần cài nghiệp vụ 035 trước.',1;
IF COL_LENGTH('dbo.LichHen','choGio') IS NOT NULL RETURN;
BEGIN TRAN;
ALTER TABLE dbo.LichLam ADD maPhong varchar(4) NULL REFERENCES dbo.PhongKham;
ALTER TABLE dbo.LichHen ADD datTruoc bit NOT NULL DEFAULT 0, choGio bit NOT NULL DEFAULT 0,
    phieuChiDinh varchar(15) NULL REFERENCES dbo.PhieuKham;
EXEC(N'CREATE UNIQUE INDEX UX_LichHen_ChiDinh ON dbo.LichHen(phieuChiDinh) WHERE phieuChiDinh IS NOT NULL');
-- Liên kết hẹn cũ cùng bệnh nhân, bác sĩ và ngày. Giữ cả lịch đã xử lý.
EXEC(N'WITH hen AS (
 SELECT maLich, ROW_NUMBER() OVER(PARTITION BY maBenhNhan,maBacSi,CAST(batDau AS date) ORDER BY batDau,maLich) rn,
 maBenhNhan,maBacSi,CAST(batDau AS date) ngay FROM dbo.LichHen
), pk AS (
 SELECT p.*,ROW_NUMBER() OVER(PARTITION BY maBenhNhan,maNhanVien,ngayHenTiep ORDER BY ngayKham DESC,maPhieuKham DESC) rn
 FROM dbo.PhieuKham p WHERE trangThai=''HOAN_TAT'' AND ngayHenTiep IS NOT NULL
)
UPDATE l SET phieuChiDinh=p.maPhieuKham FROM dbo.LichHen l JOIN hen h ON h.maLich=l.maLich
JOIN pk p ON p.maBenhNhan=h.maBenhNhan AND p.maNhanVien=h.maBacSi AND p.ngayHenTiep=h.ngay AND p.rn=h.rn;
INSERT dbo.LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,ghiChu,choGio,phieuChiDinh)
SELECT ''TK''+SUBSTRING(maPhieuKham,3,13),maBenhNhan,maNhanVien,CAST(ngayHenTiep AS datetime2),
 DATEADD(minute,1,CAST(ngayHenTiep AS datetime2)),N''Tái khám'',1,maPhieuKham
FROM dbo.PhieuKham p WHERE trangThai=''HOAN_TAT'' AND ngayHenTiep IS NOT NULL
AND NOT EXISTS(SELECT 1 FROM dbo.LichHen l WHERE l.phieuChiDinh=p.maPhieuKham)');
COMMIT;
