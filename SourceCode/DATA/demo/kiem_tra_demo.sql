-- Read-only checks for the EXACT initial 033 fixture, before manual testing.
SET NOCOUNT ON;
DECLARE @d date=COALESCE(TRY_CONVERT(date,SESSION_CONTEXT(N'NgayDemo')),CONVERT(date,GETDATE()));
IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0)<>26 THROW 51100,'Expected 26 tables.',1;
IF (SELECT COUNT(*) FROM dbo.BenhNhan)<>40 OR (SELECT COUNT(*) FROM dbo.PhieuKham)<>36 THROW 51101,'Patient/visit counts differ.',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d)<>20
 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d AND trangThai='DANG_KHAM')<>2
 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d AND trangThai='CHO_KHAM')<>14
 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d AND trangThai='HOAN_TAT')<>4 THROW 51102,'Today states differ.',1;
IF EXISTS(SELECT 1 FROM sys.foreign_keys WHERE is_disabled=1 OR is_not_trusted=1)
 OR EXISTS(SELECT 1 FROM sys.check_constraints WHERE is_disabled=1 OR is_not_trusted=1) THROW 51103,'Untrusted/disabled constraint.',1;
IF EXISTS(SELECT 1 FROM dbo.ChiTietHoaDon WHERE thanhTien<>soLuong*donGia OR soLuong<=0 OR donGia<=0) THROW 51104,'Invalid invoice line amount.',1;
IF EXISTS(SELECT 1 FROM dbo.HoaDon h LEFT JOIN dbo.ChiTietHoaDon c ON c.maHoaDon=h.maHoaDon
 GROUP BY h.maHoaDon,h.tienKhachDua HAVING COUNT(c.maDichVu)=0 OR h.tienKhachDua<SUM(c.thanhTien)) THROW 51105,'Missing lines/underpaid invoice.',1;
IF EXISTS(SELECT 1 FROM dbo.PhieuKham p LEFT JOIN dbo.HoaDon h ON h.maHoaDon=p.maHoaDonPhiKham
 WHERE h.maHoaDon IS NULL OR h.maBenhNhan<>p.maBenhNhan OR h.daThanhToan<>1 OR h.maPhieuKham IS NOT NULL) THROW 51106,'Invalid consultation fee link.',1;
IF EXISTS(SELECT maHoaDonPhiKham FROM dbo.PhieuKham GROUP BY maHoaDonPhiKham HAVING COUNT(*)>1) THROW 51107,'Reused consultation fee.',1;
IF EXISTS(SELECT 1 FROM dbo.HoaDon h JOIN dbo.PhieuKham p ON p.maPhieuKham=h.maPhieuKham WHERE p.maBenhNhan<>h.maBenhNhan OR p.trangThai<>'HOAN_TAT') THROW 51108,'Wrong final invoice visit.',1;
IF EXISTS(SELECT h.maHoaDon,c.maDichVu FROM dbo.HoaDon h JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=h.maPhieuKham
 LEFT JOIN dbo.ChiTietHoaDon t ON t.maHoaDon=h.maHoaDon AND t.maDichVu=c.maDichVu
 WHERE t.maDichVu IS NULL OR t.soLuong<>c.soLuong OR t.donGia<>c.donGia) THROW 51109,'Final invoice differs from service snapshot.',1;
IF EXISTS(SELECT 1 FROM dbo.ChiDinhDichVu c LEFT JOIN dbo.ChiDinhGhiNhan l ON l.maPhieuKham=c.maPhieuKham AND l.maDichVu=c.maDichVu AND l.maGhiNhan=c.maGhiNhan
 WHERE l.maGhiNhan IS NULL) THROW 51110,'Missing clinical/service link.',1;
IF EXISTS(SELECT 1 FROM dbo.GhiNhanKham g JOIN dbo.HangMucDieuTri h ON h.maHangMuc=g.maHangMuc
 JOIN dbo.KeHoachDieuTri k ON k.maKeHoach=h.maKeHoach JOIN dbo.PhieuKham p ON p.maPhieuKham=g.maPhieuKham
 WHERE k.maBenhNhan<>p.maBenhNhan OR k.maBacSi<>p.maNhanVien) THROW 51111,'Plan linked to wrong patient/doctor.',1;
IF (SELECT COUNT(*) FROM dbo.KeHoachDieuTri)<>4 OR (SELECT COUNT(*) FROM dbo.HangMucDieuTri)<>6
 OR (SELECT COUNT(*) FROM dbo.DuToanDichVu)<>8 THROW 51112,'Plan fixture counts differ.',1;
IF EXISTS(SELECT 1 FROM dbo.GhiNhanKham g WHERE g.phamVi='THEO_RANG' AND NOT EXISTS(SELECT 1 FROM dbo.GhiNhanRang r WHERE r.maGhiNhan=g.maGhiNhan)) THROW 51113,'Missing selected tooth.',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham p JOIN dbo.BenhNhan b ON b.maBenhNhan=p.maBenhNhan WHERE b.soDienThoai='0990000010' AND p.trangThai='HOAN_TAT')<>12 THROW 51114,'History pagination fixture missing.',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayHenTiep=@d)<>2 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayHenTiep=DATEADD(day,7,@d))<>1 THROW 51115,'Appointment dates differ.',1;
IF (SELECT COUNT(*) FROM dbo.KetQuaKhaoSat)<>1 OR EXISTS(SELECT 1 FROM dbo.KetQuaKhaoSat
 WHERE SUBSTRING(noiDungTep,1,8)<>0x89504E470D0A1A0A OR dauVanTay<>CONVERT(varchar(64),HASHBYTES('SHA2_256',noiDungTep),2)) THROW 51116,'Attachment signature/hash mismatch.',1;
IF EXISTS(SELECT 1 FROM dbo.CaThuNgan WHERE trangThai<>'DA_CHOT') OR (SELECT COUNT(*) FROM dbo.CaThuNgan)<>1 THROW 51117,'Unexpected open cashier shift.',1;
IF EXISTS(SELECT 1 FROM dbo.CaThuNgan ca OUTER APPLY (SELECT SUM(CASE WHEN h.maPhieuKham IS NULL THEN c.thanhTien ELSE 0 END) phi,
 SUM(CASE WHEN h.maPhieuKham IS NOT NULL THEN c.thanhTien ELSE 0 END) dv FROM dbo.HoaDon h JOIN dbo.ChiTietHoaDon c ON c.maHoaDon=h.maHoaDon
 WHERE h.ngayThu BETWEEN ca.thoiGianMo AND ca.thoiGianChot AND h.maNhanVien=ca.maNhanVien) s
 WHERE ca.phiThuHo<>s.phi OR ca.doanhThuDichVu<>s.dv) THROW 51118,'Closed shift totals differ.',1;
DECLARE @codes TABLE(loai varchar(10),ma varchar(12));
INSERT @codes SELECT 'BN',maBenhNhan FROM dbo.BenhNhan UNION ALL SELECT 'HS',maHoSo FROM dbo.HoSoBenhAn
 UNION ALL SELECT 'PK',maPhieuKham FROM dbo.PhieuKham UNION ALL SELECT 'HD',maHoaDon FROM dbo.HoaDon
 UNION ALL SELECT 'GN',maGhiNhan FROM dbo.GhiNhanKham UNION ALL SELECT 'KH',maKeHoach FROM dbo.KeHoachDieuTri
 UNION ALL SELECT 'HM',maHangMuc FROM dbo.HangMucDieuTri UNION ALL SELECT 'KQ',maKetQua FROM dbo.KetQuaKhaoSat UNION ALL SELECT 'CT',maCa FROM dbo.CaThuNgan;
IF EXISTS(SELECT 1 FROM @codes c LEFT JOIN dbo.BoDem b ON b.loaiMa=c.loai AND b.ngay=CONVERT(date,SUBSTRING(c.ma,3,6),12)
 WHERE b.giaTri IS NULL OR b.giaTri<CONVERT(int,RIGHT(c.ma,4))) THROW 51119,'Identifier counter too low.',1;
IF EXISTS(SELECT 1 FROM dbo.PhieuKham p LEFT JOIN dbo.BoDem b ON b.loaiMa='STT-'+p.maPhong AND b.ngay=p.ngayKham WHERE b.giaTri IS NULL OR b.giaTri<p.soThuTu) THROW 51120,'Queue counter too low.',1;
IF EXISTS(SELECT 1 FROM dbo.KeHoachDieuTri WHERE tenKeHoach LIKE '%fsfs%' OR tenKeHoach LIKE '%gdfg%' OR tenKeHoach LIKE '%dbajd%')
 OR EXISTS(SELECT 1 FROM dbo.HangMucDieuTri WHERE noiDung LIKE '%fsfs%' OR noiDung LIKE '%dsgsg%') THROW 51121,'Old junk data remains.',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham p WHERE p.trangThai='HOAN_TAT' AND EXISTS(SELECT 1 FROM dbo.ChiDinhDichVu c WHERE c.maPhieuKham=p.maPhieuKham)
 AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maPhieuKham=p.maPhieuKham AND h.daThanhToan=1))<>2 THROW 51122,'Expected two unpaid service visits.',1;
IF EXISTS(SELECT maPhong FROM dbo.PhieuKham WHERE trangThai='DANG_KHAM' GROUP BY maPhong HAVING COUNT(*)>1)
 OR EXISTS(SELECT maNhanVien FROM dbo.PhieuKham WHERE trangThai='DANG_KHAM' GROUP BY maNhanVien HAVING COUNT(*)>1) THROW 51123,'Duplicate ongoing room/doctor.',1;
IF EXISTS(SELECT 1 FROM dbo.GhiNhanKham WHERE trangThai NOT IN ('GHI_NHAN','DA_THUC_HIEN'))
 OR EXISTS(SELECT 1 FROM dbo.KeHoachDieuTri WHERE dongY NOT IN ('DONG_Y','TU_CHOI')) THROW 51124,'Obsolete demo choices.',1;
IF EXISTS(SELECT 1 FROM dbo.ChiDinhDichVu c JOIN dbo.PhieuKham p ON p.maPhieuKham=c.maPhieuKham
 JOIN dbo.GhiNhanKham g ON g.maGhiNhan=c.maGhiNhan WHERE p.trangThai='HOAN_TAT' AND g.trangThai<>'DA_THUC_HIEN') THROW 51125,'Completed visit has unfinished billed service.',1;
IF EXISTS(SELECT 1 FROM dbo.PhieuKham p WHERE p.trangThai='HOAN_TAT' AND NOT EXISTS(
 SELECT 1 FROM dbo.NhatKyBenhAn n WHERE n.maPhieuKham=p.maPhieuKham AND n.thaoTac='HOAN_TAT')) THROW 51126,'Missing completion time.',1;
IF EXISTS(SELECT 1 FROM dbo.NhatKyBenhAn n JOIN dbo.PhieuKham p ON p.maPhieuKham=n.maPhieuKham
 WHERE n.thaoTac='HOAN_TAT' AND (p.trangThai<>'HOAN_TAT' OR CONVERT(date,n.thoiDiem)<>p.ngayKham)) THROW 51127,'Invalid completion log.',1;
IF (SELECT COUNT(*) FROM dbo.BenhNhan b WHERE NOT EXISTS(SELECT 1 FROM dbo.PhieuKham p WHERE p.maBenhNhan=b.maBenhNhan)
 AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maBenhNhan=b.maBenhNhan))<>9 THROW 51128,'Expected nine unused patients without payment.',1;
IF (SELECT COUNT(*) FROM dbo.HoaDon h WHERE h.maPhieuKham IS NULL AND h.daThanhToan=1
 AND NOT EXISTS(SELECT 1 FROM dbo.PhieuKham p WHERE p.maHoaDonPhiKham=h.maHoaDon))<>7 THROW 51129,'Expected seven unused consultation payments.',1;
PRINT 'PASS: 30 clean-fixture integrity groups (tables, states, FKs, money, links, plans, appointments, attachment, shifts, counters).';
SELECT b.hoTen,SUM(c.soLuong*c.donGia) AS dich_vu_chua_thanh_toan FROM dbo.PhieuKham p JOIN dbo.BenhNhan b ON b.maBenhNhan=p.maBenhNhan
 JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=p.maPhieuKham WHERE p.trangThai='HOAN_TAT'
 AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maPhieuKham=p.maPhieuKham AND h.daThanhToan=1) GROUP BY b.hoTen;
