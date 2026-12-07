-- 039: Bổ sung dữ liệu demo sạch, đầy đủ cho mọi kịch bản kiểm thử & bảo vệ đồ án.
-- Idempotent: có thể chạy an toàn sau 034 + 038 trên N15_PTUD_DB.
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
SET NOCOUNT ON;

BEGIN TRY
BEGIN TRAN;

DECLARE @Today date = CONVERT(date, GETDATE());
DECLARE @Yesterday date = DATEADD(day, -1, @Today);
DECLARE @Tomorrow date = DATEADD(day, 1, @Today);
DECLARE @Day2 date = DATEADD(day, 2, @Today);
DECLARE @Day3 date = DATEADD(day, 3, @Today);
DECLARE @Hash123456 varchar(64) = '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92';

-- 1. Bảo đảm bảng NhatKyNghiepVu tồn tại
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

-- 2. Mở hoạt động NV0004 (Lễ tân ca chiều/tối) + thêm BS NV0009 (trực P003 đang trống) & NV0010 (BS dự phòng cho demo Thay ca)
UPDATE dbo.TaiKhoan SET trangThai = N'HOAT_DONG' WHERE maNhanVien = 'NV0004';
UPDATE dbo.NhanVien SET chuyenKhoa = N'Nha khoa tổng quát & Nội nha' WHERE maNhanVien = 'NV0002' AND chuyenKhoa IS NULL;
UPDATE dbo.NhanVien SET chuyenKhoa = N'Chỉnh nha & Nha chu' WHERE maNhanVien = 'NV0003' AND chuyenKhoa IS NULL;

IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNhanVien = 'NV0009')
BEGIN
    INSERT INTO dbo.NhanVien(maNhanVien, hoTen, soDienThoai, ngaySinh, gioiTinh, cccd, chucVu, conLamViec, chuyenKhoa)
    VALUES ('NV0009', N'Nguyễn Thị Minh Anh', '0901234569', '1993-04-18', 0, '079199300009', N'BAC_SI', 1, N'Phục hình & Thẩm mỹ');
    INSERT INTO dbo.TaiKhoan(tenDangNhap, matKhau, trangThai, maNhanVien)
    VALUES (N'NV0009', @Hash123456, N'HOAT_DONG', 'NV0009');
END;

IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNhanVien = 'NV0010')
BEGIN
    INSERT INTO dbo.NhanVien(maNhanVien, hoTen, soDienThoai, ngaySinh, gioiTinh, cccd, chucVu, conLamViec, chuyenKhoa)
    VALUES ('NV0010', N'Trần Quang Khải', '0901234570', '1992-08-22', 1, '079199200010', N'BAC_SI', 1, N'Nhổ răng & Tiểu phẫu');
    INSERT INTO dbo.TaiKhoan(tenDangNhap, matKhau, trangThai, maNhanVien)
    VALUES (N'NV0010', @Hash123456, N'HOAT_DONG', 'NV0010');
END;

-- Kích hoạt Phòng khám 3 cho BS NV0009 (để demo bác sĩ đang trống song song P001/P002 đang khám)
UPDATE dbo.PhongKham SET dangNhanBenh = 1, maBacSi = 'NV0009' WHERE maPhong = 'P003';

-- 3. Phân ca đầy đủ & sạch cho Hôm nay + 3 ngày tới (Bác sĩ + Lễ tân)
--    NV0010 cố ý để TRỐNG ca hôm nay để Quản lý test ngay tính năng "Thay ca" cho NV0002/NV0003!
MERGE dbo.LichLam AS t
USING (VALUES
    -- Hôm nay: Lễ tân NV0001 trực cả 3 ca (để test Nhận ca / Thu tiền bất cứ giờ nào), NV0004 trực Chiều/Tối
    ('NV0001', @Today,    N'Sáng',  NULL,   N'Quầy tiếp nhận & thu ngân'),
    ('NV0001', @Today,    N'Chiều', NULL,   N'Quầy tiếp nhận & thu ngân'),
    ('NV0001', @Today,    N'Tối',   NULL,   N'Quầy tiếp nhận & thu ngân'),
    ('NV0004', @Today,    N'Chiều', NULL,   N'Hỗ trợ quầy lễ tân'),
    ('NV0004', @Today,    N'Tối',   NULL,   N'Hỗ trợ quầy lễ tân'),
    -- Hôm nay: BS NV0009 trực P003 (đang trống, 0 chờ)
    ('NV0009', @Today,    N'Sáng',  'P003', N'Khám thẩm mỹ & vãng lai'),
    ('NV0009', @Today,    N'Chiều', 'P003', N'Khám thẩm mỹ & vãng lai'),
    ('NV0009', @Today,    N'Tối',   'P003', N'Khám thẩm mỹ & vãng lai'),
    -- Ngày mai & các ngày tới: lịch trực rõ ràng phân nhóm Bác sĩ / Lễ tân
    ('NV0001', @Tomorrow, N'Sáng',  NULL,   N'Ca sáng lễ tân'),
    ('NV0004', @Tomorrow, N'Chiều', NULL,   N'Ca chiều lễ tân'),
    ('NV0002', @Tomorrow, N'Sáng',  'P001', N'Khám tổng quát'),
    ('NV0003', @Tomorrow, N'Sáng',  'P002', N'Chỉnh nha & tái khám'),
    ('NV0009', @Tomorrow, N'Chiều', 'P003', N'Phục hình sứ'),
    ('NV0010', @Tomorrow, N'Chiều', 'P001', N'Tiểu phẫu & nhổ răng'),
    ('NV0001', @Day2,     N'Sáng',  NULL,   N'Ca sáng lễ tân'),
    ('NV0002', @Day2,     N'Sáng',  'P001', N'Khám tổng quát'),
    ('NV0003', @Day2,     N'Chiều', 'P002', N'Chỉnh nha'),
    ('NV0010', @Day2,     N'Sáng',  'P003', N'Nhổ răng khôn'),
    ('NV0004', @Day3,     N'Sáng',  NULL,   N'Ca sáng lễ tân'),
    ('NV0009', @Day3,     N'Sáng',  'P003', N'Phục hình sứ')
) AS s(maNhanVien, ngay, ca, maPhong, ghiChu)
ON t.maNhanVien = s.maNhanVien AND t.ngay = s.ngay AND t.ca = s.ca
WHEN NOT MATCHED THEN
    INSERT(maNhanVien, ngay, ca, maPhong, ghiChu) VALUES(s.maNhanVien, s.ngay, s.ca, s.maPhong, s.ghiChu);

-- 4. Seed 2 hóa đơn CÒN NỢ liệu trình (đã thanh toán đợt 1 ở ca hôm qua, còn công nợ để demo Thu nợ)
DECLARE @CaNo varchar(15) = 'KC' + CONVERT(char(8), @Yesterday, 112) + '00099';
IF NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHoaDon = 'HD2026120600901')
BEGIN
    -- Đóng tạm ca mở nếu có
    IF NOT EXISTS (SELECT 1 FROM dbo.CaThuNgan WHERE trangThai = 'DANG_MO')
    BEGIN
        INSERT INTO dbo.CaThuNgan(maCa, maNhanVien, thoiGianMo, trangThai)
        VALUES (@CaNo, 'NV0001', DATEADD(hour, 8, CAST(@Yesterday AS datetime2)), 'DANG_MO');

        -- Phiếu khám hoàn tất #1: Bọc mão răng sứ (2.000.000đ) — đã đặt cọc 800.000đ, còn nợ 1.200.000đ
        DECLARE @PkNo1 varchar(15) = 'PK2026120600901';
        IF NOT EXISTS (SELECT 1 FROM dbo.PhieuKham WHERE maPhieuKham = @PkNo1)
        BEGIN
            INSERT INTO dbo.PhieuKham(maPhieuKham, ngayKham, soThuTu, lyDoKham, chanDoan, trangThai, maBenhNhan, maNhanVien, maPhong, maLeTan)
            VALUES (@PkNo1, @Yesterday, 91, N'Mẻ răng hàm, bọc mão sứ', N'Mẻ thân răng 46 — bọc mão răng sứ', 'HOAN_TAT', 'BN2611070004', 'NV0002', 'P001', 'NV0001');
            INSERT INTO dbo.ChiDinhDichVu(maPhieuKham, maDichVu, soLuong, donGia, soRang)
            VALUES (@PkNo1, 'DV0009', 1, 2000000.00, '46');
            INSERT INTO dbo.HoaDon(maHoaDon, maPhieuKham, maBenhNhan, maNhanVien, ngayThu, hinhThucThanhToan, daThanhToan, giamGia)
            VALUES ('HD2026120600901', @PkNo1, 'BN2611070004', 'NV0002', DATEADD(hour, 10, CAST(@Yesterday AS datetime2)), 'TIEN_MAT', 0, 0);
            INSERT INTO dbo.DongDieuTri(maHoaDon, maDichVu, tenDichVu, soRang, soLuong, donGia)
            VALUES ('HD2026120600901', 'DV0009', N'Đội mão răng sứ', '46', 1, 2000000.00);
            INSERT INTO dbo.DotThanhToan(maHoaDon, thoiDiem, soTien, hinhThuc, maNhanVien, maCa)
            VALUES ('HD2026120600901', DATEADD(hour, 10, CAST(@Yesterday AS datetime2)), 800000.00, 'TIEN_MAT', 'NV0001', @CaNo);
        END;

        -- Phiếu khám hoàn tất #2: Lấy tủy + Hàn răng composite (1.150.000đ) — đã trả 500.000đ, còn nợ 650.000đ
        DECLARE @PkNo2 varchar(15) = 'PK2026120600902';
        IF NOT EXISTS (SELECT 1 FROM dbo.PhieuKham WHERE maPhieuKham = @PkNo2)
        BEGIN
            INSERT INTO dbo.PhieuKham(maPhieuKham, ngayKham, soThuTu, lyDoKham, chanDoan, trangThai, maBenhNhan, maNhanVien, maPhong, maLeTan)
            VALUES (@PkNo2, @Yesterday, 92, N'Đau nhức răng hàm trên', N'Viêm tủy răng 16 — lấy tủy & trám composite', 'HOAN_TAT', 'BN2611070006', 'NV0003', 'P002', 'NV0001');
            INSERT INTO dbo.ChiDinhDichVu(maPhieuKham, maDichVu, soLuong, donGia, soRang)
            VALUES (@PkNo2, 'DV0008', 1, 800000.00, '16'),
                   (@PkNo2, 'DV0003', 1, 350000.00, '16');
            INSERT INTO dbo.HoaDon(maHoaDon, maPhieuKham, maBenhNhan, maNhanVien, ngayThu, hinhThucThanhToan, daThanhToan, giamGia)
            VALUES ('HD2026120600902', @PkNo2, 'BN2611070006', 'NV0003', DATEADD(hour, 11, CAST(@Yesterday AS datetime2)), 'CHUYEN_KHOAN', 0, 0);
            INSERT INTO dbo.DongDieuTri(maHoaDon, maDichVu, tenDichVu, soRang, soLuong, donGia)
            VALUES ('HD2026120600902', 'DV0008', N'Lấy tủy răng', '16', 1, 800000.00),
                   ('HD2026120600902', 'DV0003', N'Hàn răng composite', '16', 1, 350000.00);
            INSERT INTO dbo.DotThanhToan(maHoaDon, thoiDiem, soTien, hinhThuc, maNhanVien, maCa)
            VALUES ('HD2026120600902', DATEADD(hour, 11, CAST(@Yesterday AS datetime2)), 500000.00, 'CHUYEN_KHOAN', 'NV0001', @CaNo);
        END;

        -- Chốt ca hôm qua sạch sẽ với tổng tiền chính xác
        UPDATE dbo.CaThuNgan
        SET trangThai = 'DA_CHOT',
            thoiGianChot = DATEADD(hour, 17, CAST(@Yesterday AS datetime2)),
            nguoiNhan = N'NV0007 · Nguyễn Tuấn Duy',
            tienMat = 800000.00,
            chuyenKhoan = 500000.00,
            the = 0,
            doanhThuDichVu = 1300000.00,
            phiThuHo = 0
        WHERE maCa = @CaNo;
    END;
END;

-- 5. Seed 1 phiếu CHO_KHAM ngày hôm qua để test chặn Bác sĩ khám bệnh nhân ngày quá khứ
IF NOT EXISTS (SELECT 1 FROM dbo.PhieuKham WHERE maPhieuKham = 'PK2026120600999')
BEGIN
    INSERT INTO dbo.PhieuKham(maPhieuKham, ngayKham, soThuTu, lyDoKham, trangThai, maBenhNhan, maNhanVien, maPhong, maLeTan)
    VALUES ('PK2026120600999', @Yesterday, 99, N'Khách không tới lượt hôm qua (dùng test khóa ngày quá khứ)', 'CHO_KHAM', 'BN2611070008', 'NV0002', 'P001', 'NV0001');
END;

-- 6. Seed lịch hẹn sạch hôm nay (khung giờ ca tối/chiều sắp tới) & ngày mai để test Lễ tân + Thay ca
DECLARE @CurHour int = DATEPART(hour, GETDATE());
DECLARE @ShiftStart datetime2(0) = CASE
    WHEN @CurHour < 11 THEN DATEADD(hour, 10, CAST(@Today AS datetime2(0)))
    WHEN @CurHour < 17 THEN DATEADD(hour, 16, CAST(@Today AS datetime2(0)))
    ELSE DATEADD(hour, 20, CAST(@Today AS datetime2(0)))
END;

IF NOT EXISTS (SELECT 1 FROM dbo.LichHen WHERE maLich = 'LH2026120700901')
BEGIN
    INSERT INTO dbo.LichHen(maLich, maBenhNhan, maBacSi, batDau, ketThuc, ghiChu, datTruoc, choGio, trangThai)
    VALUES
        ('LH2026120700901', 'BN2611070010', 'NV0002', @ShiftStart, DATEADD(minute, 30, @ShiftStart), N'Tái khám sau trám răng', 1, 0, 'DA_HEN'),
        ('LH2026120700902', 'BN2611070013', 'NV0002', DATEADD(minute, 45, @ShiftStart), DATEADD(minute, 75, @ShiftStart), N'Tư vấn bọc răng sứ', 1, 0, 'DA_HEN'),
        ('LH2026120700903', 'BN2611070014', 'NV0003', @ShiftStart, DATEADD(minute, 30, @ShiftStart), N'Siết mắc cài chỉnh nha định kỳ', 1, 0, 'DA_HEN'),
        ('LH2026120800904', 'BN2611070018', 'NV0002', DATEADD(hour, 9, CAST(@Tomorrow AS datetime2(0))), DATEADD(minute, 30, DATEADD(hour, 9, CAST(@Tomorrow AS datetime2(0)))), N'Lấy cao răng định kỳ', 1, 0, 'DA_HEN'),
        ('LH2026120800905', 'BN2611070020', 'NV0009', DATEADD(hour, 14, CAST(@Tomorrow AS datetime2(0))), DATEADD(minute, 45, DATEADD(hour, 14, CAST(@Tomorrow AS datetime2(0)))), N'Thử sườn răng sứ', 1, 0, 'DA_HEN');
END;

COMMIT;
PRINT N'039_BO_SUNG_DEMO_SACH OK';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK;
    THROW;
END CATCH;
