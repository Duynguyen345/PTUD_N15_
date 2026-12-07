-- 038_seed_baocao_luotkham.sql
-- Sinh dữ liệu mẫu cho Báo cáo lượt khám (UC008) trong 14 ngày gần nhất.
-- Idempotent: chỉ xóa/tạo lại các phiếu có tiền tố PKBC%, KHÔNG đụng dữ liệu thật.
SET ANSI_NULLS, QUOTED_IDENTIFIER ON;
SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRAN;

DELETE FROM dbo.ChiDinhDichVu WHERE maPhieuKham LIKE 'PKBC%';
DELETE FROM dbo.PhieuKham WHERE maPhieuKham LIKE 'PKBC%';

DECLARE @today date = CONVERT(date, GETDATE());

INSERT INTO dbo.PhieuKham (maPhieuKham, ngayKham, soThuTu, lyDoKham, chanDoan, trangThai, maBenhNhan, maNhanVien, maPhong, maLeTan)
VALUES
    ('PKBC01', DATEADD(day, -12, @today), 901, N'Cạo vôi định kỳ',          N'Vôi răng độ 1',       N'HOAN_TAT',  'BN2611110001', 'NV0002', 'P001', 'NV0001'),
    ('PKBC02', DATEADD(day, -10, @today), 901, N'Đau răng hàm dưới',        N'Sâu răng 36, 37',     N'HOAN_TAT',  'BN2611110002', 'NV0003', 'P002', 'NV0001'),
    ('PKBC03', DATEADD(day,  -8, @today), 901, N'Tẩy trắng thẩm mỹ',        N'Nhiễm màu men răng',  N'HOAN_TAT',  'BN2610120003', 'NV0002', 'P001', 'NV0001'),
    ('PKBC04', DATEADD(day,  -6, @today), 901, N'Khám tổng quát & cạo vôi', N'Viêm nướu nhẹ',       N'HOAN_TAT',  'BN2610120004', 'NV0002', 'P001', 'NV0001'),
    ('PKBC05', DATEADD(day,  -6, @today), 902, N'Nhổ răng khôn mọc lệch',   N'Răng 48 mọc lệch',    N'HOAN_TAT',  'BN2610120005', 'NV0003', 'P002', 'NV0001'),
    ('PKBC06', DATEADD(day,  -5, @today), 901, N'Ê buốt khi uống lạnh',     N'Sâu ngà răng 16, 26', N'HOAN_TAT',  'BN2610120006', 'NV0002', 'P001', 'NV0001'),
    ('PKBC07', DATEADD(day,  -5, @today), 902, N'Kiểm tra răng định kỳ',    N'Vôi răng độ 2',       N'HOAN_TAT',  'BN000001',     'NV0009', 'P003', 'NV0001'),
    ('PKBC08', DATEADD(day,  -5, @today), 903, N'Đau nhức kéo dài về đêm',  N'Viêm tủy răng 46',    N'HOAN_TAT',  'BN000002',     'NV0003', 'P002', 'NV0001'),
    ('PKBC09', DATEADD(day,  -4, @today), 901, N'Hàn răng cửa bị mẻ',       N'Mẻ cạnh cắn răng 11', N'HOAN_TAT',  'BN2611110001', 'NV0002', 'P001', 'NV0001'),
    ('PKBC10', DATEADD(day,  -4, @today), 902, N'Cạo vôi & đánh bóng',      N'Mảng bám dưới nướu',  N'HOAN_TAT',  'BN2611110002', 'NV0009', 'P003', 'NV0001'),
    ('PKBC11', DATEADD(day,  -3, @today), 901, N'Chụp phim & tư vấn',       N'Sâu kẽ răng 14, 15',  N'HOAN_TAT',  'BN2610120003', 'NV0002', 'P001', 'NV0001'),
    ('PKBC12', DATEADD(day,  -3, @today), 902, N'Tẩy trắng răng',           N'Răng ố vàng',         N'HOAN_TAT',  'BN2610120004', 'NV0003', 'P002', 'NV0001'),
    ('PKBC13', DATEADD(day,  -3, @today), 903, N'Nhổ răng lung lay',        N'Viêm nha chu độ 3',   N'HOAN_TAT',  'BN2610120005', 'NV0009', 'P003', 'NV0001'),
    ('PKBC14', DATEADD(day,  -3, @today), 904, N'Trám răng sâu',            N'Sâu mặt nhai 36',     N'HOAN_TAT',  'BN2610120006', 'NV0002', 'P001', 'NV0001'),
    ('PKBC15', DATEADD(day,  -2, @today), 901, N'Cạo vôi định kỳ',          N'Vôi răng nhẹ',        N'HOAN_TAT',  'BN000001',     'NV0003', 'P002', 'NV0001'),
    ('PKBC16', DATEADD(day,  -2, @today), 902, N'Lấy tủy răng hàm',         N'Viêm tủy không hồi phục', N'HOAN_TAT', 'BN000002',  'NV0002', 'P001', 'NV0001'),
    ('PKBC17', DATEADD(day,  -1, @today), 901, N'Trám 2 răng sâu',          N'Sâu răng 24, 25',     N'HOAN_TAT',  'BN2611110001', 'NV0002', 'P001', 'NV0001'),
    ('PKBC18', DATEADD(day,  -1, @today), 902, N'Chụp Panorama & cạo vôi',  N'Vôi răng toàn hàm',   N'HOAN_TAT',  'BN2611110002', 'NV0003', 'P002', 'NV0001'),
    ('PKBC19', DATEADD(day,  -1, @today), 903, N'Khám đau răng',            N'Sâu răng 47',         N'DANG_KHAM', 'BN2610120003', 'NV0009', 'P003', 'NV0001'),
    ('PKBC20', @today,                    901, N'Cạo vôi & kiểm tra tổng quát', N'Vôi răng độ 1',   N'HOAN_TAT',  'BN2610120004', 'NV0002', 'P001', 'NV0001'),
    ('PKBC21', @today,                    902, N'Hàn 3 răng sâu',           N'Sâu răng 16, 26, 36', N'HOAN_TAT',  'BN2610120005', 'NV0003', 'P002', 'NV0001'),
    ('PKBC22', @today,                    903, N'Tẩy trắng & chụp phim',    N'Nhiễm màu men',       N'HOAN_TAT',  'BN2610120006', 'NV0009', 'P003', 'NV0001'),
    ('PKBC23', @today,                    904, N'Điều trị tủy buổi 1',      N'Viêm tủy răng 15',    N'DANG_KHAM', 'BN000001',     'NV0002', 'P001', 'NV0001'),
    ('PKBC24', @today,                    905, N'Đau răng hàm',             NULL,                   N'CHO_KHAM',  'BN000002',     'NV0003', 'P002', 'NV0001');

INSERT INTO dbo.ChiDinhDichVu (maPhieuKham, maDichVu, soLuong, donGia, tenDichVu)
SELECT v.pk, v.dv, v.sl, d.donGiaNiemYet, d.tenDichVu
FROM (VALUES
    ('PKBC01', 'DV0002', 1),
    ('PKBC02', 'DV0003', 2), ('PKBC02', 'DV0006', 1),
    ('PKBC03', 'DV0005', 1), ('PKBC03', 'DV0002', 1),
    ('PKBC04', 'DV0002', 1), ('PKBC04', 'DV0006', 1),
    ('PKBC05', 'DV0004', 1), ('PKBC05', 'DV0006', 1),
    ('PKBC06', 'DV0003', 2), ('PKBC06', 'DV0002', 1),
    ('PKBC07', 'DV0002', 1),
    ('PKBC08', 'DV0008', 1), ('PKBC08', 'DV0006', 1),
    ('PKBC09', 'DV0003', 1),
    ('PKBC10', 'DV0002', 1),
    ('PKBC11', 'DV0006', 1), ('PKBC11', 'DV0007', 2),
    ('PKBC12', 'DV0005', 1),
    ('PKBC13', 'DV0004', 2),
    ('PKBC14', 'DV0007', 1), ('PKBC14', 'DV0002', 1),
    ('PKBC15', 'DV0002', 1),
    ('PKBC16', 'DV0008', 1), ('PKBC16', 'DV0003', 1),
    ('PKBC17', 'DV0003', 2),
    ('PKBC18', 'DV0002', 1), ('PKBC18', 'DV0006', 1),
    ('PKBC19', 'DV0007', 1),
    ('PKBC20', 'DV0002', 1),
    ('PKBC21', 'DV0003', 3), ('PKBC21', 'DV0002', 1),
    ('PKBC22', 'DV0005', 1), ('PKBC22', 'DV0006', 1),
    ('PKBC23', 'DV0008', 1)
) v(pk, dv, sl)
JOIN dbo.DichVu d ON d.maDichVu = v.dv;

COMMIT;
SELECT COUNT(*) AS SoPhieuBaoCaoMau FROM dbo.PhieuKham WHERE maPhieuKham LIKE 'PKBC%';
SELECT COUNT(*) AS SoChiDinhBaoCaoMau FROM dbo.ChiDinhDichVu WHERE maPhieuKham LIKE 'PKBC%';
