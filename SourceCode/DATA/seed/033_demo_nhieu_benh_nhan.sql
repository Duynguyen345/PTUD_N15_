-- 033: dữ liệu GIẢ LẬP để kiểm thử giao diện, không dùng như hồ sơ/tư vấn y khoa.
-- Chạy qua DATA/demo/chuan_bi_demo.ps1. Không sửa các schema/seed lịch sử.
-- Mặc định không xóa dữ liệu; reset phải bật rõ ràng và backup trước trên DB hiện tại.
SET NOCOUNT ON;
SET XACT_ABORT ON;
DECLARE @NgayDemo date=COALESCE(TRY_CONVERT(date,SESSION_CONTEXT(N'NgayDemo')),CONVERT(date,GETDATE()));
DECLARE @Reset bit=COALESCE(TRY_CONVERT(bit,SESSION_CONTEXT(N'ChoPhepResetDemo')),0);
IF OBJECT_ID('dbo.DuToanDichVu','U') IS NULL THROW 51040,'Missing full schema through 030.',1;
IF EXISTS(SELECT 1 FROM dbo.BenhNhan) AND @Reset=0
BEGIN
    IF EXISTS(SELECT 1 FROM sys.extended_properties WHERE class=0 AND name='N15_DEMO_033')
    BEGIN PRINT 'Demo already initialized. Existing data retained; use explicit ResetDemo to restart.'; RETURN; END;
    THROW 51041,'Existing patient data: explicit reset and backup required.',1;
END;
IF @Reset=1 AND DB_NAME() NOT LIKE '%[_]TEST[_]%'
BEGIN
    IF DB_NAME()<>N'N15_PTUD_DB' THROW 51042,'Reset only allowed on named clinic/demo database.',1;
    IF COALESCE(TRY_CONVERT(bit,SESSION_CONTEXT(N'BackupDemoDaXacMinh')),0)<>1
        THROW 51043,'Run backup and RESTORE VERIFYONLY through the preparation wrapper first.',1;
    IF NOT EXISTS(SELECT 1 FROM msdb.dbo.backupset WHERE database_name=DB_NAME() AND type='D'
        AND backup_finish_date>=DATEADD(hour,-2,GETDATE())) THROW 51044,'Recent full backup missing.',1;
END;
BEGIN TRY
BEGIN TRANSACTION;
DECLARE @lock int;
EXEC @lock=sys.sp_getapplock @Resource=N'N15_PREPARE_DEMO',@LockMode='Exclusive',@LockOwner='Transaction',@LockTimeout=0;
IF @lock<0 THROW 51045,'Another preparation is running.',1;

-- Xóa đúng dữ liệu giao dịch demo theo FK; giữ tài khoản, mật khẩu và danh mục.
IF @Reset=1
BEGIN
    DELETE dbo.KetQuaKhaoSat;
    DELETE dbo.ChiDinhGhiNhan;
    DELETE dbo.PhiHangMuc;
    DELETE dbo.DuToanDichVu;
    DELETE dbo.GhiNhanRang;
    DELETE dbo.ChiDinhDichVu;
    DELETE dbo.ChiTietCapThuoc;
    DELETE dbo.GhiNhanKham;
    DELETE dbo.NhatKyBenhAn;
    DELETE dbo.NhatKyKeHoach;
    DELETE dbo.HangMucDieuTri;
    DELETE dbo.KeHoachDieuTri;
    DELETE dbo.ChiTietHoaDon;
    UPDATE dbo.PhieuKham SET maHoaDonPhiKham=NULL WHERE maHoaDonPhiKham IS NOT NULL;
    DELETE dbo.HoaDon;
    DELETE dbo.PhieuKham;
    DELETE dbo.HoSoBenhAn;
    DELETE dbo.BenhNhan;
    DELETE dbo.CaThuNgan;
    DELETE dbo.BoDem WHERE loaiMa IN('BN','HS','PK','HD','GN','KH','HM','KQ','CT') OR loaiMa LIKE 'STT-%';
END;

-- Danh mục: chỉ chèn mã chưa có, không sửa tên/giá/mật khẩu có sẵn.
INSERT dbo.NhanVien(maNhanVien,hoTen,soDienThoai,ngaySinh,gioiTinh,cccd,chucVu,conLamViec)
SELECT s.maNhanVien,s.hoTen,s.soDienThoai,s.ngaySinh,s.gioiTinh,s.cccd,s.chucVu,s.conLamViec FROM (VALUES
(N'NV0001', N'Hoàng Đình Huy',   N'0901234561', '1999-03-12', 0, '079199000001', N'LE_TAN',  1),
(N'NV0002', N'Huỳnh Quốc Thắng', N'0901234562', '1995-07-08', 1, '079199500002', N'BAC_SI',  1),
(N'NV0003', N'Lê Minh Châu',      N'0901234563', '1994-11-25', 1, '079199400003', N'BAC_SI',  1),
(N'NV0004', N'Phạm Thu Hà',       N'0901234564', '1997-01-30', 0, '079199700004', N'LE_TAN',  1),
(N'NV0005', N'Phan Chí Thanh',    N'0901234565', '1993-05-19', 1, '079199300005', N'PHU_TA',  1),
(N'NV0006', N'Bùi Ngọc Diệp',     N'0901234566', '1998-09-02', 0, '079199800006', N'PHU_TA',  1),
(N'NV0007', N'Nguyễn Tuấn Duy',   N'0901234567', '1990-12-15', 1, '079199000007', N'QUAN_LY', 1),
(N'NV0008', N'Đặng Hải Yến',      N'0901234568', '1996-06-21', 0, NULL,           N'BAC_SI',  0))s(maNhanVien,hoTen,soDienThoai,ngaySinh,gioiTinh,cccd,chucVu,conLamViec)
WHERE NOT EXISTS(SELECT 1 FROM dbo.NhanVien t WHERE t.maNhanVien=s.maNhanVien);

INSERT dbo.TaiKhoan(tenDangNhap,matKhau,trangThai,maNhanVien)
SELECT s.tenDangNhap,s.matKhau,s.trangThai,s.maNhanVien FROM (VALUES
(N'NV0001',  '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'HOAT_DONG', 'NV0001'),
(N'NV0002', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'HOAT_DONG', 'NV0002'),
(N'NV0003', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'HOAT_DONG', 'NV0003'),
(N'NV0005',  '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'HOAT_DONG', 'NV0005'),
(N'NV0007', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'HOAT_DONG', 'NV0007'),
(N'NV0004','8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'BI_KHOA',   'NV0004'),
(N'NV0006','8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92',N'HOAT_DONG','NV0006'))s(tenDangNhap,matKhau,trangThai,maNhanVien)
WHERE NOT EXISTS(SELECT 1 FROM dbo.TaiKhoan t WHERE t.tenDangNhap=s.tenDangNhap);

INSERT dbo.Thuoc(maThuoc,tenThuoc,donViTinh)
SELECT s.maThuoc,s.tenThuoc,s.donViTinh FROM (VALUES
('TH0001', N'Amoxicillin 500mg',           N'Viên'),
('TH0002', N'Ibuprofen 400mg',             N'Viên'),
('TH0003', N'Paracetamol 500mg',           N'Viên'),
('TH0004', N'Chlorhexidine súc miệng',     N'Chai'),
('TH0005', N'Metronidazole 250mg',         N'Viên'),
('TH0006', N'Gel chống viêm Novol',        N'Tuýp'),
('TH0007', N'Vitamin C',                   N'Viên'),
('TH0008', N'Nước muối sinh lý 0.9%',      N'Chai'),
('TH0009', N'Xylocaine (thuốc tê)',        N'Lọ'),
('TH0010', N'Bông gạc cầm máu',            N'Hộp'))s(maThuoc,tenThuoc,donViTinh)
WHERE NOT EXISTS(SELECT 1 FROM dbo.Thuoc t WHERE t.maThuoc=s.maThuoc);

INSERT dbo.DichVu(maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,tuKhoa,phamViApDung)
SELECT s.maDichVu,s.tenDichVu,s.donGiaNiemYet,s.trangThai,s.nhomDichVu,s.donViTinh,s.tuKhoa,s.phamViApDung FROM (VALUES
('DV0001', N'Phí khám ban đầu',   50000.00,           N'DANG_PHUC_VU',N'Khám và tư vấn',N'Lần',NULL,'LINH_HOAT'),
('DV0002', N'Cạo vôi răng',       200000.00,          N'DANG_PHUC_VU',N'Nha chu và vệ sinh',N'Lần',NULL,'LINH_HOAT'),
('DV0003', N'Hàn răng composite', 350000.00,          N'DANG_PHUC_VU',N'Chữa tủy và trám',N'Răng',NULL,'THEO_RANG'),
('DV0004', N'Nhổ răng thường',    400000.00,          N'DANG_PHUC_VU',N'Nhổ răng',N'Răng',NULL,'THEO_RANG'),
('DV0005', N'Tẩy trắng răng',     1500000.00,         N'DANG_PHUC_VU',N'Thẩm mỹ',N'Lần',NULL,'LINH_HOAT'),
('DV0006', N'Chụp phim Panorama', 100000.00,          N'DANG_PHUC_VU',N'Chụp phim',N'Phim',NULL,'TOAN_CANH'),
('DV0007', N'Trát răng sâu',      250000.00,          N'DANG_PHUC_VU',N'Chữa tủy và trám',N'Răng',NULL,'THEO_RANG'),
('DV0008', N'Lấy tủy răng',       800000.00,          N'DANG_PHUC_VU',N'Chữa tủy và trám',N'Răng',NULL,'THEO_RANG'),
('DV0009', N'Đội mão răng sứ',    2000000.00,         N'DANG_PHUC_VU',N'Phục hình',N'Răng',NULL,'THEO_RANG'),
('DV0010', N'Tráng men răng',     300000.00,          N'NGUNG_PHUC_VU',N'Thẩm mỹ',N'Lần',NULL,'LINH_HOAT'),
('DV0011', N'Khám lưu động',      100000.00,          N'NGUNG_PHUC_VU',N'Khám và tư vấn',N'Lần',NULL,'LINH_HOAT'),
('DV0012', N'Tẩy trắng tại nhà (kèm máng)', 500000.00, N'DANG_PHUC_VU',N'Thẩm mỹ',N'Lần',NULL,'LINH_HOAT'),
('DV0013', N'Chỉnh nha - tái khám niềng',    200000.00, N'DANG_PHUC_VU',N'Chỉnh nha',N'Lần',NULL,'LINH_HOAT'),
('DV0014', N'Chụp phim răng vùng',            80000.00, N'DANG_PHUC_VU',N'Chụp phim',N'Phim',NULL,'LINH_HOAT'),
('DV0015',N'Chốt kim loại',150000,N'DANG_PHUC_VU',N'Cùi giả và chốt',N'Răng',NULL,'THEO_RANG'),
('DV0016',N'Chốt sợi',500000,N'DANG_PHUC_VU',N'Cùi giả và chốt',N'Răng',NULL,'THEO_RANG'))s(maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,tuKhoa,phamViApDung)
WHERE NOT EXISTS(SELECT 1 FROM dbo.DichVu t WHERE t.maDichVu=s.maDichVu);

INSERT dbo.HangHoa(maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu)
SELECT s.maHangHoa,s.tenHangHoa,s.donViTinh,s.soLuongTon,s.mucTonToiThieu FROM (VALUES
('HH0001',N'Găng tay y tế',N'Hộp',24,10),
('HH0002',N'Khẩu trang y tế',N'Hộp',15,8),
('HH0003',N'Bông gạc nha khoa',N'Gói',7,10),
('HH0004',N'Kim tiêm nha khoa',N'Hộp',12,5),
('HH0005',N'Vật liệu trám composite',N'Tuýp',4,6),
('HH0006',N'Thuốc tê Lidocaine',N'Lọ',18,8))s(maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu)
WHERE NOT EXISTS(SELECT 1 FROM dbo.HangHoa t WHERE t.maHangHoa=s.maHangHoa);

INSERT dbo.PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi,maPhuTa)
SELECT s.maPhong,s.tenPhong,s.dangNhanBenh,s.maBacSi,s.maPhuTa FROM (VALUES
('P001',N'Phòng khám 1',1,'NV0002','NV0005'),
('P002',N'Phòng khám 2',1,'NV0003','NV0006'),
('P003',N'Phòng khám 3',0,'NV0002','NV0005'),
('P004',N'Phòng khám 4',0,'NV0003','NV0006'))s(maPhong,tenPhong,dangNhanBenh,maBacSi,maPhuTa)
WHERE NOT EXISTS(SELECT 1 FROM dbo.PhongKham t WHERE t.maPhong=s.maPhong);


IF NOT EXISTS(SELECT 1 FROM dbo.PhongKham WHERE maPhong='P001' AND maBacSi='NV0002' AND maPhuTa='NV0005' AND dangNhanBenh=1)
 OR NOT EXISTS(SELECT 1 FROM dbo.PhongKham WHERE maPhong='P002' AND maBacSi='NV0003' AND maPhuTa='NV0006' AND dangNhanBenh=1)
    THROW 51046,'P001/P002 assignments differ from demo prerequisites. No changes committed.',1;

DECLARE @BN TABLE(n int PRIMARY KEY,ma varchar(12),ten nvarchar(100),sdt varchar(10),ns date,cccd varchar(12),diUng nvarchar(500));
INSERT @BN(n,ten,sdt,ns,cccd,diUng) VALUES
(1,N'Nguyễn Minh An','0990000001','1994-02-11','079194000001',N'Chưa ghi nhận dị ứng'),
(2,N'Trần Ngọc Bảo','0990000002','1988-04-22','079188000002',N'Chưa ghi nhận dị ứng'),
(3,N'Lê Gia Hân','0990000003','1995-07-09','079195000003',N'Chưa ghi nhận dị ứng'),
(4,N'Phạm Quốc Khánh','0990000004','2000-11-03','079200000004',N'Chưa ghi nhận dị ứng'),
(5,N'Võ Thanh Mai','0990000005','1987-12-18','079187000005',N'Tiền sử dị ứng cần bác sĩ kiểm tra khi kê đơn'),
(6,N'Nguyễn Thảo Vy','0990000006','1992-06-30','079192000006',N'Chưa ghi nhận dị ứng'),
(7,N'Đỗ Khánh Long','0990000007','1988-01-11','079188000007',N'Chưa ghi nhận dị ứng'),
(8,N'Bùi Thanh Hà','0990000008','1994-11-17','079194000008',N'Chưa ghi nhận dị ứng'),
(9,N'Hoàng Gia Đức','0990000009','1990-03-15','079190000009',N'Chưa ghi nhận dị ứng'),
(10,N'Phan Minh Châu','0990000010','1985-09-20','079185000010',N'Chưa ghi nhận dị ứng'),
(11,N'Trần Bảo Nhi','0990000011','2018-05-06',NULL,N'Số điện thoại liên hệ của người giám hộ'),
(12,N'Ngô Trí Hùng','0990000012','1996-06-19','079196000012',N'Chưa ghi nhận dị ứng'),
(13,N'Đặng Phương Linh','0990000013','1997-08-07','079197000013',N'Chưa ghi nhận dị ứng'),
(14,N'Nguyễn Hải Nam','0990000014','1989-01-25','079189000014',N'Chưa ghi nhận dị ứng'),
(15,N'Lý Thu Hương','0990000015','1993-10-12','079193000015',N'Chưa ghi nhận dị ứng'),
(16,N'Vũ Ngọc Ánh','0990000016','1999-02-21',NULL,NULL),
(17,N'Nguyễn Hoàng Phúc','0990000017','1994-01-12',NULL,NULL),
(18,N'Trần Mỹ Linh','0990000018','1996-03-24',NULL,NULL),
(19,N'Lê Anh Tuấn','0990000019','1990-05-08',NULL,NULL),
(20,N'Phạm Ngọc Lan','0990000020','1988-07-19',NULL,NULL),
(21,N'Võ Minh Khang','0990000021','1997-09-03',NULL,NULL),
(22,N'Đặng Thanh Trúc','0990000022','1995-11-15',NULL,NULL),
(23,N'Bùi Quốc Bảo','0990000023','1987-02-21',NULL,NULL),
(24,N'Đỗ Thảo Nguyên','0990000024','1998-04-10',NULL,NULL),
(25,N'Huỳnh Gia Huy','0990000025','1992-06-05',NULL,NULL),
(26,N'Phan Ngọc Hân','0990000026','1999-08-17',NULL,NULL),
(27,N'Ngô Đức Anh','0990000027','1991-10-22',NULL,NULL),
(28,N'Dương Khánh Vy','0990000028','1993-12-09',NULL,NULL),
(29,N'Nguyễn Nhật Minh','0990000029','1990-01-14',NULL,NULL),
(30,N'Trần Kim Ngân','0990000030','1994-03-16',NULL,NULL),
(31,N'Lê Bảo Châu','0990000031','1997-05-20',NULL,NULL),
(32,N'Phạm Minh Triết','0990000032','1989-07-23',NULL,NULL),
(33,N'Võ Ngọc Diễm','0990000033','1996-09-11',NULL,NULL),
(34,N'Đặng Hoàng Nam','0990000034','1991-11-04',NULL,NULL),
(35,N'Bùi Thanh Tâm','0990000035','1998-02-13',NULL,NULL),
(36,N'Đỗ Minh Quân','0990000036','1992-04-25',NULL,NULL),
(37,N'Huỳnh Ngọc Mai','0990000037','1995-06-18',NULL,NULL),
(38,N'Phan Gia Bảo','0990000038','1999-08-02',NULL,NULL),
(39,N'Ngô Thanh Hà','0990000039','1988-10-07',NULL,NULL),
(40,N'Dương Anh Khoa','0990000040','1993-12-28',NULL,NULL);
UPDATE @BN SET ma='BN'+CONVERT(char(6),CASE WHEN n IN(1,2,11,16) THEN @NgayDemo ELSE DATEADD(day,-30,@NgayDemo) END,12)+RIGHT('0000'+CONVERT(varchar(4),n),4);
INSERT dbo.BenhNhan(maBenhNhan,hoTen,soDienThoai,cccd,ngaySinh,diaChi,tienSuDiUng)
SELECT ma,ten,sdt,cccd,ns,CASE WHEN n=16 THEN NULL ELSE N'Địa chỉ giả lập kiểm thử, Phường Đức Nhuận, Thành phố Hồ Chí Minh' END,diUng FROM @BN;
INSERT dbo.HoSoBenhAn(maHoSo,tienSuBenhLy,ghiChuChuyenMon,maBenhNhan)
SELECT 'HS'+SUBSTRING(ma,3,10),N'Hồ sơ giả lập phục vụ kiểm thử chức năng.',N'Không sử dụng dữ liệu này để điều trị thực tế.',ma FROM @BN WHERE n NOT IN(1,2,11,16) AND n<29;

DECLARE @V TABLE(n int PRIMARY KEY,bn int,ngay date,phong varchar(4),bacsi varchar(12),stt int,tt nvarchar(10),lydo nvarchar(500),cd nvarchar(500),kq nvarchar(500),ma varchar(12),phi varchar(12));
INSERT @V(n,bn,ngay,phong,bacsi,stt,tt,lydo,cd,kq) VALUES
(1,5,@NgayDemo,'P001','NV0002',1,N'DANG_KHAM',N'Tiếp tục buổi điều trị theo phác đồ',N'Theo dõi răng 36',NULL),
(2,6,@NgayDemo,'P002','NV0003',1,N'DANG_KHAM',N'Khám và tư vấn phương án điều trị',NULL,NULL),
(3,3,@NgayDemo,'P001','NV0002',2,N'CHO_KHAM',N'Khám răng định kỳ',NULL,NULL),
(4,4,@NgayDemo,'P002','NV0003',2,N'CHO_KHAM',N'Đau răng khi nhai',NULL,NULL),
(5,7,@NgayDemo,'P001','NV0002',3,N'HOAN_TAT',N'Vệ sinh răng và kiểm tra răng 16,26',N'Cao răng và tổn thương răng 16,26',N'Đã ghi nhận hoàn tất các dịch vụ minh họa'),
(6,8,@NgayDemo,'P002','NV0003',3,N'HOAN_TAT',N'Kiểm tra răng 46',N'Theo dõi răng 46',N'Đã hoàn tất điều trị minh họa'),
(7,9,@NgayDemo,'P001','NV0002',4,N'HOAN_TAT',N'Tư vấn vệ sinh răng miệng',N'Chưa ghi nhận bất thường trong tình huống demo',N'Đã tư vấn, không phát sinh dịch vụ cuối lượt'),
(8,12,@NgayDemo,'P002','NV0003',4,N'HOAN_TAT',N'Khảo sát hình ảnh toàn cảnh',N'Đã khảo sát hình ảnh răng toàn cảnh',N'Đã chụp phim và ghi nhận kết quả khảo sát minh họa'),
(9,5,DATEADD(day,-7,@NgayDemo),'P001','NV0002',1,N'HOAN_TAT',N'Khảo sát trước khi lập phác đồ răng 36',N'Cần theo dõi răng 36',N'Đã ghi kết quả khảo sát minh họa buổi 1'),
(10,13,DATEADD(day,-1,@NgayDemo),'P001','NV0002',1,N'HOAN_TAT',N'Khám răng định kỳ',N'Cao răng',N'Đã vệ sinh răng minh họa'),
(11,14,DATEADD(day,-1,@NgayDemo),'P002','NV0003',1,N'HOAN_TAT',N'Tái khám kiểm tra răng',N'Đang theo dõi sau điều trị',N'Đã hẹn kiểm tra lần tiếp theo'),
(12,15,DATEADD(day,-2,@NgayDemo),'P002','NV0003',1,N'HOAN_TAT',N'Tư vấn chăm sóc răng',N'Đang theo dõi định kỳ',N'Đã tư vấn và hẹn lần tiếp theo');
DECLARE @i int=1;
WHILE @i<=12
BEGIN
    INSERT @V(n,bn,ngay,phong,bacsi,stt,tt,lydo,cd,kq)
    VALUES(100+@i,10,DATEADD(day,-1-@i,@NgayDemo),'P001','NV0002',20,N'HOAN_TAT',N'Hồ sơ lịch sử minh họa',N'Theo dõi răng miệng định kỳ',N'Nội dung lịch sử dùng kiểm tra tìm kiếm và phân trang');
    SET @i+=1;
END;
INSERT @V(n,bn,ngay,phong,bacsi,stt,tt,lydo,cd,kq)
SELECT 201+n-17,n,@NgayDemo,CASE WHEN n%2=1 THEN 'P001' ELSE 'P002' END,
    CASE WHEN n%2=1 THEN 'NV0002' ELSE 'NV0003' END,5+(n-17)/2,N'CHO_KHAM',
    N'Khám và tư vấn sức khỏe răng miệng',NULL,NULL FROM @BN WHERE n BETWEEN 17 AND 28;
UPDATE @V SET ma='PK'+CONVERT(char(6),ngay,12)+RIGHT('0000'+CONVERT(varchar(4),n),4),
    phi='HD'+CONVERT(char(6),ngay,12)+RIGHT('0000'+CONVERT(varchar(4),n),4);
DECLARE @giaPhi decimal(18,2)=(SELECT donGiaNiemYet FROM dbo.DichVu WHERE maDichVu='DV0001');
IF @giaPhi IS NULL OR @giaPhi<=0 THROW 51047,'Missing valid consultation fee.',1;
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien)
SELECT v.phi,DATEADD(hour,7,CAST(v.ngay AS datetime2(0))),N'TIEN_MAT',1,@giaPhi,b.ma,'NV0001' FROM @V v JOIN @BN b ON b.n=v.bn;
INSERT dbo.ChiTietHoaDon(maHoaDon,maDichVu,soLuong,donGia,thanhTien) SELECT phi,'DV0001',1,@giaPhi,@giaPhi FROM @V;
DECLARE @phiChuaDung varchar(12)='HD'+CONVERT(char(6),@NgayDemo,12)+'3000';
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien)
SELECT @phiChuaDung,DATEADD(hour,8,CAST(@NgayDemo AS datetime2(0))),N'CHUYEN_KHOAN',1,@giaPhi,ma,'NV0001' FROM @BN WHERE n=2;
INSERT dbo.ChiTietHoaDon VALUES(@phiChuaDung,'DV0001',1,@giaPhi,@giaPhi);
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien)
SELECT 'HD'+CONVERT(char(6),@NgayDemo,12)+CONVERT(varchar(4),3000+n),
    DATEADD(hour,8,CAST(@NgayDemo AS datetime2(0))),N'TIEN_MAT',1,@giaPhi,ma,'NV0001'
FROM @BN WHERE n BETWEEN 29 AND 34;
INSERT dbo.ChiTietHoaDon(maHoaDon,maDichVu,soLuong,donGia,thanhTien)
SELECT 'HD'+CONVERT(char(6),@NgayDemo,12)+CONVERT(varchar(4),3000+n),'DV0001',1,@giaPhi,@giaPhi
FROM @BN WHERE n BETWEEN 29 AND 34;
INSERT dbo.PhieuKham(maPhieuKham,ngayKham,soThuTu,lyDoKham,chanDoan,ketQuaDieuTri,trangThai,maBenhNhan,maNhanVien,maPhong,maHoSo,maHoaDonPhiKham,ngayHenTiep,danDo)
SELECT v.ma,v.ngay,v.stt,v.lydo,v.cd,v.kq,v.tt,b.ma,v.bacsi,v.phong,'HS'+SUBSTRING(b.ma,3,10),v.phi,
    CASE WHEN v.n=9 OR v.n=11 THEN @NgayDemo WHEN v.n=12 THEN DATEADD(day,7,@NgayDemo) ELSE NULL END,
    CASE WHEN v.tt=N'HOAN_TAT' THEN N'Lời dặn giả lập phục vụ kiểm thử.' END FROM @V v JOIN @BN b ON b.n=v.bn;

DECLARE @KH1 varchar(12)='KH'+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+'0001',
    @KH2 varchar(12)='KH'+CONVERT(char(6),@NgayDemo,12)+'0002',
    @KH3 varchar(12)='KH'+CONVERT(char(6),@NgayDemo,12)+'0003',
    @KH4 varchar(12)='KH'+CONVERT(char(6),DATEADD(day,-2,@NgayDemo),12)+'0004';
INSERT dbo.KeHoachDieuTri(maKeHoach,maBenhNhan,maBacSi,tenKeHoach,chanDoan,mucTieu,tuVan,dongY,trangThai,soBuoiDuKien,thoiDiem) VALUES
(@KH1,(SELECT ma FROM @BN WHERE n=5),'NV0002',N'Theo dõi điều trị răng 36 qua ba buổi',N'Theo dõi răng 36',N'Ghi nhận tiến độ theo từng lượt khám',N'Phác đồ giả lập để kiểm thử phần mềm','DONG_Y','DANG_THUC_HIEN',3,DATEADD(hour,8,CAST(DATEADD(day,-7,@NgayDemo) AS datetime2(0)))),
(@KH2,(SELECT ma FROM @BN WHERE n=6),'NV0003',N'Phương án chăm sóc răng đã thống nhất',N'Theo dõi răng 16',N'Điều trị theo phương án đã trao đổi',N'Bệnh nhân đồng ý phương án dự kiến','DONG_Y','DU_KIEN',2,DATEADD(hour,8,CAST(@NgayDemo AS datetime2(0)))),
(@KH3,(SELECT ma FROM @BN WHERE n=6),'NV0003',N'Phương án cũ đã hủy',N'Phương án không tiếp tục',N'Giữ lịch sử phương án',N'Hủy theo tình huống kiểm thử','TU_CHOI','HUY',1,DATEADD(hour,7,CAST(@NgayDemo AS datetime2(0)))),
(@KH4,(SELECT ma FROM @BN WHERE n=10),'NV0002',N'Chăm sóc răng định kỳ đã hoàn thành',N'Theo dõi định kỳ',N'Hoàn thành hạng mục minh họa',N'Dùng kiểm tra lịch sử phác đồ','DONG_Y','HOAN_THANH',1,DATEADD(hour,8,CAST(DATEADD(day,-2,@NgayDemo) AS datetime2(0))));
DECLARE @HM TABLE(n int PRIMARY KEY,ma varchar(12),kh varchar(12),thuTu int,noidung nvarchar(2000),tt varchar(20),rang varchar(160),pv varchar(15));
INSERT @HM VALUES
(1,'HM'+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+'0001',@KH1,1,N'Khảo sát và ghi nhận tình trạng răng 36','HOAN_THANH','36','THEO_RANG'),
(2,'HM'+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+'0002',@KH1,2,N'Thực hiện nội dung điều trị răng 36 theo buổi','DU_KIEN','36','THEO_RANG'),
(3,'HM'+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+'0003',@KH1,3,N'Kiểm tra và phục hồi răng 36','DU_KIEN','36','THEO_RANG'),
(4,'HM'+CONVERT(char(6),@NgayDemo,12)+'0004',@KH2,1,N'Khảo sát và xử lý răng 16 sau khi xác nhận','DU_KIEN','16','THEO_RANG'),
(5,'HM'+CONVERT(char(6),@NgayDemo,12)+'0005',@KH3,1,N'Phương án chăm sóc không tiếp tục','HUY',NULL,'KHAC'),
(6,'HM'+CONVERT(char(6),DATEADD(day,-2,@NgayDemo),12)+'0006',@KH4,1,N'Vệ sinh răng định kỳ','HOAN_THANH',NULL,'KHAC');
INSERT dbo.HangMucDieuTri(maHangMuc,maKeHoach,thuTu,phamVi,soRang,viTriKhac,noiDung,trangThai)
SELECT ma,kh,thuTu,pv,rang,CASE WHEN pv='KHAC' THEN N'Khám chung' END,noidung,tt FROM @HM;
INSERT dbo.DuToanDichVu(maHangMuc,maDichVu,soLuong,donGia,donViTinh)
SELECT h.ma,d.maDichVu,x.sl,d.donGiaNiemYet,d.donViTinh FROM (VALUES(1,'DV0014',1),(2,'DV0008',1),(2,'DV0014',1),(3,'DV0009',1),(4,'DV0003',1),(4,'DV0014',1),(5,'DV0002',1),(6,'DV0002',1))x(hm,dv,sl)
JOIN @HM h ON h.n=x.hm JOIN dbo.DichVu d ON d.maDichVu=x.dv;

DECLARE @GN TABLE(n int PRIMARY KEY,ma varchar(12),phieu varchar(12),ngay date);
INSERT @GN SELECT n,'GN'+CONVERT(char(6),ngay,12)+RIGHT('0000'+CONVERT(varchar(4),n),4),ma,ngay FROM @V WHERE tt=N'HOAN_TAT' OR n=1;
INSERT dbo.GhiNhanKham(maGhiNhan,maPhieuKham,phamVi,viTriKhac,chanDoan,noiDung,ketQua,trangThai,maNhanVien,thoiDiem,maHangMuc,ngayThucHien)
SELECT g.ma,v.ma,CASE WHEN v.n IN(1,5,6,9) THEN 'THEO_RANG' ELSE 'KHAC' END,
CASE WHEN v.n NOT IN(1,5,6,9) THEN N'Khám chung / khảo sát toàn cảnh' END,v.cd,v.lydo,
CASE WHEN v.n=1 THEN NULL ELSE v.kq END,
CASE WHEN v.n=1 THEN 'GHI_NHAN' ELSE 'DA_THUC_HIEN' END,
v.bacsi,DATEADD(hour,9,CAST(v.ngay AS datetime2(0))),
CASE WHEN v.n=1 THEN (SELECT ma FROM @HM WHERE n=2) WHEN v.n=9 THEN (SELECT ma FROM @HM WHERE n=1) WHEN v.n=101 THEN (SELECT ma FROM @HM WHERE n=6) END,
CASE WHEN v.n<>1 THEN DATEADD(hour,9,CAST(v.ngay AS datetime2(0))) END FROM @GN g JOIN @V v ON g.n=v.n;
INSERT dbo.GhiNhanRang SELECT g.ma,x.rang FROM (VALUES(1,'36'),(5,'16'),(5,'26'),(6,'46'),(9,'36'))x(n,rang) JOIN @GN g ON g.n=x.n;
DECLARE @DV TABLE(n int,dv varchar(6),sl int,rang nvarchar(160));
INSERT @DV VALUES(5,'DV0002',1,NULL),(5,'DV0003',2,N'16,26'),(6,'DV0008',1,N'46'),(8,'DV0006',1,NULL),(9,'DV0014',1,N'36'),(10,'DV0002',1,NULL);
INSERT @DV SELECT n,'DV0002',1,NULL FROM @V WHERE n BETWEEN 101 AND 112;
INSERT dbo.ChiDinhDichVu(maPhieuKham,maDichVu,soRang,soLuong,donGia,tenDichVu,donViTinh,maHangMuc,maGhiNhan)
SELECT v.ma,d.maDichVu,x.rang,x.sl,d.donGiaNiemYet,d.tenDichVu,d.donViTinh,
CASE WHEN x.n=9 THEN (SELECT ma FROM @HM WHERE n=1) WHEN x.n=101 THEN (SELECT ma FROM @HM WHERE n=6) END,g.ma
FROM @DV x JOIN @V v ON v.n=x.n JOIN dbo.DichVu d ON d.maDichVu=x.dv JOIN @GN g ON g.n=x.n;
INSERT dbo.ChiDinhGhiNhan SELECT maPhieuKham,maDichVu,maGhiNhan FROM dbo.ChiDinhDichVu WHERE maGhiNhan IS NOT NULL;
INSERT dbo.PhiHangMuc SELECT maHangMuc,maDichVu,maPhieuKham FROM dbo.ChiDinhDichVu WHERE maHangMuc IS NOT NULL;

-- 5 và 8 chờ thanh toán; các dòng còn lại có hóa đơn đủ chi tiết/snapshot.
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien,maPhieuKham)
SELECT 'HD'+CONVERT(char(6),v.ngay,12)+RIGHT('0000'+CONVERT(varchar(4),2000+v.n),4),DATEADD(hour,10,CAST(v.ngay AS datetime2(0))),
CASE WHEN v.n%2=0 THEN N'CHUYEN_KHOAN' ELSE N'TIEN_MAT' END,1,SUM(c.soLuong*c.donGia),b.ma,'NV0001',v.ma
FROM @V v JOIN @BN b ON b.n=v.bn JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=v.ma
WHERE v.n NOT IN(5,8) GROUP BY v.n,v.ngay,v.ma,b.ma;
INSERT dbo.ChiTietHoaDon(maHoaDon,maDichVu,soLuong,donGia,thanhTien)
SELECT h.maHoaDon,c.maDichVu,c.soLuong,c.donGia,c.soLuong*c.donGia FROM dbo.HoaDon h JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=h.maPhieuKham;

-- Kết quả minh họa có tệp PNG hợp lệ, dùng test mở/tải tệp, không phải ảnh y khoa.
DECLARE @png varbinary(max)=0x89504E470D0A1A0A0000000D49484452000000010000000108060000001F15C4890000000D49444154789C63506878F01F0004C40280734D33980000000049454E44AE426082;
INSERT dbo.KetQuaKhaoSat(maKetQua,maGhiNhan,maPhieuKham,maNguoiGhi,ngayThucHien,thoiDiemGhi,nhanXet,tenTep,loaiTep,noiDungTep,dauVanTay)
SELECT 'KQ'+CONVERT(char(6),g.ngay,12)+'0001',g.ma,g.phieu,'NV0002',DATEADD(hour,9,CAST(g.ngay AS datetime2(0))),DATEADD(hour,9,CAST(g.ngay AS datetime2(0))),
N'Tệp kiểm thử định dạng; không phải kết quả chẩn đoán.',N'anh_kiem_thu_dinh_dang.png','image/png',@png,CONVERT(varchar(64),HASHBYTES('SHA2_256',@png),2) FROM @GN g WHERE n=101;

-- Toa mẫu chỉ kiểm hiển thị trường dữ liệu; liều thực tế do bác sĩ nhập khi thao tác.
INSERT dbo.ChiTietCapThuoc(maPhieuKham,maThuoc,soLuong,ghiChuCapThuoc,tenThuoc,donViTinh,chanDoanLienQuan,ngayKe)
SELECT v.ma,t.maThuoc,1,N'Dữ liệu giả lập kiểm thử; không dùng làm hướng dẫn điều trị.',t.tenThuoc,t.donViTinh,N'Kiểm tra hiển thị toa cũ',DATEADD(hour,9,CAST(v.ngay AS datetime2(0))) FROM @V v CROSS JOIN dbo.Thuoc t WHERE v.n=6 AND t.maThuoc='TH0008';

INSERT dbo.NhatKyBenhAn(maPhieuKham,maNhanVien,thoiDiem,thaoTac,noiDung)
SELECT v.ma,v.bacsi,DATEADD(minute,550+v.n%10,CAST(v.ngay AS datetime2(0))),N'HOAN_TAT',
    CONVERT(nvarchar(max),(SELECT p.maPhieuKham,p.trangThai,p.chanDoan,p.ketQuaDieuTri
        FROM dbo.PhieuKham p WHERE p.maPhieuKham=v.ma FOR XML PATH('phieu'),TYPE))
FROM @V v WHERE v.tt=N'HOAN_TAT';

DECLARE @mo datetime2(0)=DATEADD(hour,6,CAST(DATEADD(day,-1,@NgayDemo) AS datetime2(0))),@chot datetime2(0)=DATEADD(hour,18,CAST(DATEADD(day,-1,@NgayDemo) AS datetime2(0)));
INSERT dbo.CaThuNgan(maCa,maNhanVien,thoiGianMo,thoiGianChot,doanhThuDichVu,phiThuHo,trangThai)
SELECT 'CT'+CONVERT(char(6),DATEADD(day,-1,@NgayDemo),12)+'0001','NV0001',@mo,@chot,
COALESCE(SUM(CASE WHEN h.maPhieuKham IS NOT NULL THEN c.thanhTien ELSE 0 END),0),
COALESCE(SUM(CASE WHEN h.maPhieuKham IS NULL THEN c.thanhTien ELSE 0 END),0),N'DA_CHOT'
FROM dbo.HoaDon h JOIN dbo.ChiTietHoaDon c ON c.maHoaDon=h.maHoaDon WHERE h.ngayThu BETWEEN @mo AND @chot;

-- Đồng bộ theo mã CÓ SẴN sau nạp fixture, không dùng MAX+1 để cấp mã nghiệp vụ.
DECLARE @Ma TABLE(loai varchar(10),ma varchar(12));
INSERT @Ma SELECT 'BN',maBenhNhan FROM dbo.BenhNhan UNION ALL SELECT 'HS',maHoSo FROM dbo.HoSoBenhAn UNION ALL SELECT 'PK',maPhieuKham FROM dbo.PhieuKham
UNION ALL SELECT 'HD',maHoaDon FROM dbo.HoaDon UNION ALL SELECT 'GN',maGhiNhan FROM dbo.GhiNhanKham UNION ALL SELECT 'KH',maKeHoach FROM dbo.KeHoachDieuTri
UNION ALL SELECT 'HM',maHangMuc FROM dbo.HangMucDieuTri UNION ALL SELECT 'KQ',maKetQua FROM dbo.KetQuaKhaoSat UNION ALL SELECT 'CT',maCa FROM dbo.CaThuNgan;
INSERT dbo.BoDem(loaiMa,ngay,giaTri) SELECT loai,CONVERT(date,SUBSTRING(ma,3,6),12),MAX(CONVERT(int,RIGHT(ma,4))) FROM @Ma GROUP BY loai,SUBSTRING(ma,3,6);
INSERT dbo.BoDem(loaiMa,ngay,giaTri) SELECT 'STT-'+maPhong,ngayKham,MAX(soThuTu) FROM dbo.PhieuKham GROUP BY maPhong,ngayKham;
DECLARE @Static TABLE(loai varchar(10),n int);
INSERT @Static SELECT 'NV',MAX(TRY_CONVERT(int,SUBSTRING(maNhanVien,3,10))) FROM dbo.NhanVien UNION ALL
SELECT 'DV',MAX(TRY_CONVERT(int,SUBSTRING(maDichVu,3,10))) FROM dbo.DichVu UNION ALL
SELECT 'TH',MAX(TRY_CONVERT(int,SUBSTRING(maThuoc,3,10))) FROM dbo.Thuoc UNION ALL
SELECT 'HH',MAX(TRY_CONVERT(int,SUBSTRING(maHangHoa,3,10))) FROM dbo.HangHoa;
UPDATE b SET giaTri=CASE WHEN b.giaTri<s.n THEN s.n ELSE b.giaTri END FROM dbo.BoDem b JOIN @Static s ON s.loai=b.loaiMa WHERE b.ngay='19700101';
INSERT dbo.BoDem SELECT s.loai,'19700101',s.n FROM @Static s WHERE NOT EXISTS(SELECT 1 FROM dbo.BoDem b WHERE b.loaiMa=s.loai AND b.ngay='19700101');
DECLARE @stamp nvarchar(100)=CONVERT(nvarchar(10),@NgayDemo,23)+N' | DEMO SACH 033';
IF EXISTS(SELECT 1 FROM sys.extended_properties WHERE class=0 AND name='N15_DEMO_033')
 EXEC sys.sp_updateextendedproperty @name=N'N15_DEMO_033',@value=@stamp;
ELSE EXEC sys.sp_addextendedproperty @name=N'N15_DEMO_033',@value=@stamp;
IF (SELECT COUNT(*) FROM dbo.BenhNhan)<>40 OR (SELECT COUNT(*) FROM dbo.PhieuKham)<>36 THROW 51048,'Demo fixture count mismatch.',1;
IF EXISTS(SELECT maPhong FROM dbo.PhieuKham WHERE trangThai='DANG_KHAM' GROUP BY maPhong HAVING COUNT(*)>1)
    THROW 51049,'More than one ongoing patient in a room.',1;
IF EXISTS(SELECT maNhanVien FROM dbo.PhieuKham WHERE trangThai='DANG_KHAM' GROUP BY maNhanVien HAVING COUNT(*)>1)
    THROW 51050,'More than one ongoing patient per doctor.',1;
COMMIT TRANSACTION;
PRINT 'PASS: clean demo dataset initialized; personal accounts and existing catalogs preserved.';
SELECT @NgayDemo AS ngay_demo,40 AS benh_nhan,36 AS luot_kham,4 AS phac_do;
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
