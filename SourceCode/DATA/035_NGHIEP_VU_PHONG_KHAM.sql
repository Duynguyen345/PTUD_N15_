-- Chọn CSDL phòng khám đã cài bằng 034. Nâng cấp tại chỗ một lần, giữ mã cũ.
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF OBJECT_ID('dbo.DotThanhToan') IS NOT NULL RETURN;
IF OBJECT_ID('dbo.DuToanDichVu') IS NULL THROW 52001, N'Chọn cơ sở dữ liệu đã cài bộ 034.', 1;
BEGIN TRAN;

-- Dựng lại khóa liên quan theo metadata để giữ cả tên constraint do SQL Server tự sinh.
DECLARE @cols TABLE(obj int, col int, PRIMARY KEY(obj,col));
INSERT @cols SELECT c.object_id,c.column_id FROM sys.columns c JOIN sys.tables t ON t.object_id=c.object_id
WHERE t.schema_id=SCHEMA_ID('dbo') AND c.name IN ('maPhieuKham','maHoaDon','maHoaDonPhiKham','maCa') AND c.max_length<15;
DECLARE @ddl TABLE(seq int IDENTITY,phase int,stmt nvarchar(max));
INSERT @ddl(phase,stmt)
SELECT phase,stmt FROM sys.foreign_keys f
CROSS APPLY (SELECT STRING_AGG(CONVERT(nvarchar(max),QUOTENAME(COL_NAME(k.parent_object_id,k.parent_column_id))),',') WITHIN GROUP(ORDER BY k.constraint_column_id) a,
STRING_AGG(CONVERT(nvarchar(max),QUOTENAME(COL_NAME(k.referenced_object_id,k.referenced_column_id))),',') WITHIN GROUP(ORDER BY k.constraint_column_id) b
FROM sys.foreign_key_columns k WHERE k.constraint_object_id=f.object_id) names
CROSS APPLY (VALUES (10,N'ALTER TABLE dbo.'+QUOTENAME(OBJECT_NAME(f.parent_object_id))+' DROP CONSTRAINT '+QUOTENAME(f.name)),
(50,N'ALTER TABLE dbo.'+QUOTENAME(OBJECT_NAME(f.parent_object_id))+' ADD CONSTRAINT '+QUOTENAME(f.name)+' FOREIGN KEY ('+a+') REFERENCES dbo.'+QUOTENAME(OBJECT_NAME(f.referenced_object_id))+' ('+b+')'
+' ON DELETE '+REPLACE(f.delete_referential_action_desc,'_',' ')+' ON UPDATE '+REPLACE(f.update_referential_action_desc,'_',' '))) q(phase,stmt)
WHERE EXISTS(SELECT 1 FROM sys.foreign_key_columns k JOIN @cols c ON c.obj=k.parent_object_id AND c.col=k.parent_column_id WHERE k.constraint_object_id=f.object_id);
INSERT @ddl(phase,stmt)
SELECT phase,stmt FROM sys.indexes i
CROSS APPLY (SELECT STRING_AGG(CONVERT(nvarchar(max),QUOTENAME(COL_NAME(ic.object_id,ic.column_id))+CASE WHEN ic.is_descending_key=1 THEN ' DESC' ELSE ' ASC' END),',')
WITHIN GROUP(ORDER BY ic.key_ordinal) keys FROM sys.index_columns ic WHERE ic.object_id=i.object_id AND ic.index_id=i.index_id AND ic.key_ordinal>0) k
CROSS APPLY (SELECT N'dbo.'+QUOTENAME(OBJECT_NAME(i.object_id)) tbl, QUOTENAME(i.name) idx) n
CROSS APPLY (VALUES (20, CASE WHEN i.is_primary_key=1 OR i.is_unique_constraint=1 THEN 'ALTER TABLE '+tbl+' DROP CONSTRAINT '+idx ELSE 'DROP INDEX '+idx+' ON '+tbl END),
(40,CASE WHEN i.is_primary_key=1 OR i.is_unique_constraint=1 THEN 'ALTER TABLE '+tbl+' ADD CONSTRAINT '+idx+CASE WHEN i.is_primary_key=1 THEN ' PRIMARY KEY ' ELSE ' UNIQUE ' END+i.type_desc+' ('+keys+')'
ELSE 'CREATE '+CASE WHEN i.is_unique=1 THEN 'UNIQUE ' ELSE '' END+i.type_desc+' INDEX '+idx+' ON '+tbl+' ('+keys+')'+COALESCE(' WHERE '+i.filter_definition,'') END)) q(phase,stmt)
WHERE EXISTS(SELECT 1 FROM sys.index_columns j JOIN @cols c ON c.obj=j.object_id AND c.col=j.column_id WHERE j.object_id=i.object_id AND j.index_id=i.index_id);
INSERT @ddl(phase,stmt) SELECT 30,'ALTER TABLE dbo.'+QUOTENAME(OBJECT_NAME(c.obj))+' ALTER COLUMN '+QUOTENAME(s.name)+' varchar(15) '+CASE WHEN s.is_nullable=1 THEN 'NULL' ELSE 'NOT NULL' END
FROM @cols c JOIN sys.columns s ON s.object_id=c.obj AND s.column_id=c.col;
DECLARE @stmt nvarchar(max);
DECLARE dd CURSOR LOCAL FAST_FORWARD FOR SELECT stmt FROM @ddl ORDER BY phase,seq;
OPEN dd; FETCH NEXT FROM dd INTO @stmt;
WHILE @@FETCH_STATUS=0 BEGIN EXEC sys.sp_executesql @stmt; FETCH NEXT FROM dd INTO @stmt; END;
CLOSE dd; DEALLOCATE dd;

ALTER TABLE dbo.PhieuKham ADD maLeTan varchar(12) REFERENCES dbo.NhanVien(maNhanVien);
ALTER TABLE dbo.NhanVien ADD chuyenKhoa nvarchar(100);
ALTER TABLE dbo.BenhNhan ADD gioiTinh nvarchar(12), ngayTao date;
EXEC(N'UPDATE dbo.BenhNhan SET ngayTao=TRY_CONVERT(date,''20''+SUBSTRING(maBenhNhan,3,6),112)
 WHERE LEN(maBenhNhan)=12 AND maBenhNhan LIKE ''BN[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]''');
ALTER TABLE dbo.BenhNhan ADD DEFAULT (CONVERT(date,GETDATE())) FOR ngayTao;
ALTER TABLE dbo.HoaDon ADD giamGia decimal(18,2) NOT NULL DEFAULT 0 CHECK(giamGia>=0);
CREATE UNIQUE INDEX UX_HoaDon_Phieu ON dbo.HoaDon(maPhieuKham) WHERE maPhieuKham IS NOT NULL;
ALTER TABLE dbo.CaThuNgan ADD nguoiNhan nvarchar(100), tienMat decimal(18,2), chuyenKhoan decimal(18,2), the decimal(18,2);
CREATE UNIQUE INDEX UX_CaThuNgan_Mo ON dbo.CaThuNgan(trangThai) WHERE trangThai=N'DANG_MO';

CREATE TABLE dbo.DongDieuTri(
 id bigint IDENTITY PRIMARY KEY, maHoaDon varchar(15) NOT NULL REFERENCES dbo.HoaDon,
 maDichVu varchar(6) NOT NULL REFERENCES dbo.DichVu, tenDichVu nvarchar(100) NOT NULL,
 soRang nvarchar(100), soLuong int NOT NULL CHECK(soLuong>0), donGia decimal(18,2) NOT NULL CHECK(donGia>=0));
CREATE INDEX IX_DongDieuTri_HD ON dbo.DongDieuTri(maHoaDon);
CREATE TABLE dbo.DotThanhToan(
 id bigint IDENTITY PRIMARY KEY, maHoaDon varchar(15) NOT NULL REFERENCES dbo.HoaDon,
 thoiDiem datetime2 NOT NULL DEFAULT SYSDATETIME(), soTien decimal(18,2) NOT NULL CHECK(soTien>0),
 hinhThuc varchar(15) NOT NULL CHECK(hinhThuc IN ('TIEN_MAT','CHUYEN_KHOAN','THE')),
 maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien, maCa varchar(15) NULL REFERENCES dbo.CaThuNgan);
CREATE INDEX IX_DotThanhToan_HD ON dbo.DotThanhToan(maHoaDon);
CREATE INDEX IX_DotThanhToan_Ca ON dbo.DotThanhToan(maCa,maNhanVien);
CREATE TABLE dbo.LichHen(maLich varchar(15) PRIMARY KEY, maBenhNhan varchar(12) NOT NULL REFERENCES dbo.BenhNhan,
 maBacSi varchar(12) NOT NULL REFERENCES dbo.NhanVien, batDau datetime2(0) NOT NULL, ketThuc datetime2(0) NOT NULL,
 ghiChu nvarchar(500), trangThai nvarchar(12) NOT NULL DEFAULT 'DA_HEN' CHECK(trangThai IN ('DA_HEN','DA_DEN','DA_HUY','VANG_MAT')),
 maPhieuKham varchar(15) NULL REFERENCES dbo.PhieuKham, CHECK(ketThuc>batDau));
CREATE INDEX IX_LichHen_BacSi ON dbo.LichHen(maBacSi,batDau);
CREATE UNIQUE INDEX UX_LichHen_Phieu ON dbo.LichHen(maPhieuKham) WHERE maPhieuKham IS NOT NULL;
CREATE TABLE dbo.LichLam(maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien, ngay date NOT NULL, ca nvarchar(20) NOT NULL, ghiChu nvarchar(250), PRIMARY KEY(maNhanVien,ngay,ca));
ALTER TABLE dbo.HangHoa ADD loai nvarchar(20), giaNhap decimal(18,2);
CREATE TABLE dbo.PhieuNhap(maPhieu varchar(15) PRIMARY KEY, ngay date NOT NULL, nhaCungCap nvarchar(120) NOT NULL, maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien);
CREATE TABLE dbo.DongNhap(maPhieu varchar(15) REFERENCES dbo.PhieuNhap, maHangHoa varchar(10) REFERENCES dbo.HangHoa,
 soLuong int NOT NULL CHECK(soLuong>0), donGia decimal(18,2) NOT NULL CHECK(donGia>=0), PRIMARY KEY(maPhieu,maHangHoa));
CREATE TABLE dbo.PhieuChi(maPhieu varchar(15) PRIMARY KEY, ngay date NOT NULL, noiDung nvarchar(250) NOT NULL,
 soTien decimal(18,2) NOT NULL CHECK(soTien>0), maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien);

-- Giữ nguyên từng hóa đơn cũ (cả phí đầu vào), dùng số thực thu đã ghi nhận.
INSERT dbo.DongDieuTri(maHoaDon,maDichVu,tenDichVu,soRang,soLuong,donGia)
SELECT d.maHoaDon,d.maDichVu,v.tenDichVu,c.soRang,d.soLuong,d.donGia FROM dbo.ChiTietHoaDon d
JOIN dbo.HoaDon h ON h.maHoaDon=d.maHoaDon JOIN dbo.DichVu v ON v.maDichVu=d.maDichVu
LEFT JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=h.maPhieuKham AND c.maDichVu=d.maDichVu;
INSERT dbo.DotThanhToan(maHoaDon,thoiDiem,soTien,hinhThuc,maNhanVien,maCa)
SELECT h.maHoaDon,h.ngayThu,t.tong,h.hinhThucThanhToan,h.maNhanVien,ca.maCa FROM dbo.HoaDon h
CROSS APPLY (SELECT SUM(thanhTien) tong FROM dbo.ChiTietHoaDon d WHERE d.maHoaDon=h.maHoaDon)t
OUTER APPLY (SELECT TOP 1 c.maCa FROM dbo.CaThuNgan c WHERE c.maNhanVien=h.maNhanVien AND h.ngayThu>=c.thoiGianMo
 AND (c.thoiGianChot IS NULL OR h.ngayThu<=c.thoiGianChot) ORDER BY c.thoiGianMo DESC)ca
WHERE h.daThanhToan=1 AND t.tong>0;

-- Phát hành hóa đơn còn thiếu của các lượt cũ đã khám, theo đúng dòng chỉ định.
DECLARE @today date=CONVERT(date,GETDATE()), @base int=0;
DECLARE @old TABLE(n int PRIMARY KEY,pk varchar(15),hd varchar(15),bn varchar(12),nv varchar(12),ngay date);
SELECT @base=COALESCE(MAX(giaTri),0) FROM dbo.BoDem WITH(UPDLOCK,HOLDLOCK) WHERE loaiMa='HD-V2' AND ngay=@today;
INSERT @old(n,pk,bn,nv,ngay)
SELECT ROW_NUMBER() OVER(ORDER BY p.maPhieuKham),p.maPhieuKham,p.maBenhNhan,p.maNhanVien,p.ngayKham
FROM dbo.PhieuKham p WHERE p.trangThai='HOAN_TAT' AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maPhieuKham=p.maPhieuKham);
IF @base+(SELECT COUNT(*) FROM @old)>99999 THROW 52002,N'Hết dải mã HD.',1;
UPDATE @old SET hd='HD'+CONVERT(char(8),@today,112)+RIGHT('00000'+CONVERT(varchar(10),@base+n),5);
IF EXISTS(SELECT 1 FROM @old) BEGIN
 MERGE dbo.BoDem AS b USING(SELECT 'HD-V2' loaiMa,@today ngay,@base+MAX(n) giaTri FROM @old)s ON b.loaiMa=s.loaiMa AND b.ngay=s.ngay
 WHEN MATCHED THEN UPDATE SET giaTri=s.giaTri WHEN NOT MATCHED THEN INSERT VALUES(s.loaiMa,s.ngay,s.giaTri);
END;
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,maBenhNhan,maNhanVien,maPhieuKham)
SELECT hd,ngay,'TIEN_MAT',bn,nv,pk FROM @old;
INSERT dbo.DongDieuTri(maHoaDon,maDichVu,tenDichVu,soRang,soLuong,donGia)
SELECT o.hd,c.maDichVu,d.tenDichVu,c.soRang,c.soLuong,COALESCE(c.donGia,d.donGiaNiemYet)
FROM @old o JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=o.pk JOIN dbo.DichVu d ON d.maDichVu=c.maDichVu;
EXEC(N'CREATE VIEW dbo.SoHoaDon AS
SELECT h.maHoaDon,h.maBenhNhan,b.hoTen,h.maPhieuKham,h.ngayThu ngayLap,h.giamGia,
 t.giaTri-h.giamGia tong, a.daThu,t.giaTri-h.giamGia-a.daThu conNo,
 CASE WHEN t.giaTri-h.giamGia=a.daThu THEN N''Đã thanh toán'' WHEN a.daThu>0 THEN N''Còn nợ'' ELSE N''Chưa thanh toán'' END trangThai
FROM dbo.HoaDon h JOIN dbo.BenhNhan b ON b.maBenhNhan=h.maBenhNhan
CROSS APPLY(SELECT COALESCE(SUM(d.soLuong*d.donGia),0) giaTri FROM dbo.DongDieuTri d WHERE d.maHoaDon=h.maHoaDon)t
CROSS APPLY(SELECT COALESCE(SUM(d.soTien),0) daThu FROM dbo.DotThanhToan d WHERE d.maHoaDon=h.maHoaDon)a');
EXEC(N'CREATE TRIGGER dbo.KiemTraCaThu ON dbo.DotThanhToan AFTER INSERT AS
BEGIN IF EXISTS(SELECT 1 FROM inserted i LEFT JOIN dbo.CaThuNgan c WITH(UPDLOCK,HOLDLOCK) ON c.maCa=i.maCa
 WHERE c.maCa IS NULL OR c.trangThai<>''DANG_MO'' OR c.maNhanVien<>i.maNhanVien)
 THROW 52004,N''Ca đã chốt hoặc không thuộc người thu.'',1; END');
EXEC(N'CREATE TRIGGER dbo.KhoaDotThu ON dbo.DotThanhToan AFTER UPDATE,DELETE AS
BEGIN IF EXISTS(SELECT 1 FROM deleted) THROW 52003,N''Khoản thu đã ghi sổ.'',1; END');
EXEC(N'UPDATE h SET daThanhToan=1 FROM dbo.HoaDon h JOIN dbo.SoHoaDon s ON s.maHoaDon=h.maHoaDon WHERE s.conNo=0');
COMMIT;
