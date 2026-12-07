-- 040: Chuẩn hóa liên kết liệu trình (maKeHoach) trên DongDieuTri để:
-- 1) Liệu trình đang điều trị (DANG) mở 1 hóa đơn duy nhất ở buổi đầu (cho phép đặt cọc / thu theo đợt).
-- 2) Các buổi tái khám tiếp theo của cùng maKeHoach KHÔNG lập hóa đơn trùng.
-- 3) Thủ thuật đã Hoàn thành (XONG) bắt buộc thu đủ 100% (không cho nợ).
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
SET NOCOUNT ON;

BEGIN TRY
BEGIN TRAN;

IF COL_LENGTH('dbo.DongDieuTri', 'maKeHoach') IS NULL
BEGIN
    ALTER TABLE dbo.DongDieuTri ADD maKeHoach varchar(36) NULL;
    EXEC(N'CREATE INDEX IX_DongDieuTri_KeHoach ON dbo.DongDieuTri(maKeHoach) WHERE maKeHoach IS NOT NULL');
END;

-- Bổ sung dịch vụ gói/liệu trình dài điển hình để demo (Niềng răng trọn gói, Implant 2 giai đoạn)
IF NOT EXISTS (SELECT 1 FROM dbo.DichVu WHERE maDichVu = 'DV0017')
    INSERT INTO dbo.DichVu(maDichVu, tenDichVu, donGiaNiemYet, trangThai, nhomDichVu, donViTinh, tuKhoa, phamViApDung)
    VALUES ('DV0017', N'Niềng răng mắc cài kim loại (Trọn gói)', 30000000.00, N'DANG_PHUC_VU', N'Chỉnh nha', N'Gói', N'nieng rang chinh nha mac cai tron goi', 'TOAN_CANH');

IF NOT EXISTS (SELECT 1 FROM dbo.DichVu WHERE maDichVu = 'DV0018')
    INSERT INTO dbo.DichVu(maDichVu, tenDichVu, donGiaNiemYet, trangThai, nhomDichVu, donViTinh, tuKhoa, phamViApDung)
    VALUES ('DV0018', N'Cấy ghép Implant (Liệu trình 2 giai đoạn)', 18000000.00, N'DANG_PHUC_VU', N'Phục hình', N'Răng', N'implant cay ghep tru rang', 'THEO_RANG');

COMMIT;
PRINT N'040_LIEU_TRINH_CONG_NO OK';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK;
    THROW;
END CATCH;
