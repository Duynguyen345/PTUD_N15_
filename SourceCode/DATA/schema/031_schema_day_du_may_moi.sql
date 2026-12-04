-- 031: schema day du tu 000..030, CHI CAI DATABASE MOI TRONG.
-- Khong DROP/DELETE/USE database co dinh; chon database dung trong SSMS/sqlcmd.
-- sqlcmd -b -d <database_moi> -f 65001 -i schema/031_schema_day_du_may_moi.sql
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF EXISTS(SELECT 1 FROM sys.tables WHERE is_ms_shipped=0)
    THROW 51031, 'Database already has tables. Use the demo reset script, not this installer.', 1;
BEGIN TRANSACTION;
GO
-- Bo dem ma tu dong: 1 dong cho moi (loaiMa, ngay). Cap ma nguyen tu bang UPDATE ... OUTPUT
CREATE TABLE BoDem (
    loaiMa varchar(10)  NOT NULL,
    ngay   date         NOT NULL,
    giaTri int          NOT NULL DEFAULT 0,
    CONSTRAINT PK_BoDem PRIMARY KEY (loaiMa, ngay),
    CONSTRAINT CK_BoDem_GiaTri CHECK (giaTri >= 0)
);
GO
-- loaiMa: NV, BN, HS, PK, HD, DV, TH (kiem so trong ma), va 'STT-<maPhong>' cho so thu tu
PRINT N'000_hatang OK';
GO



-- 001_phongkham.sql (chủ file: Thanh)

GO
CREATE TABLE PhongKham (
    maPhong      varchar(4)   NOT NULL PRIMARY KEY,
    tenPhong     nvarchar(50) NOT NULL UNIQUE,
    dangNhanBenh bit          NOT NULL DEFAULT 0
);
GO
PRINT N'001_phongkham OK';
GO



-- 002_nhanvien_taikhoan.sql (chủ file: Duy)

GO
CREATE TABLE NhanVien (
    maNhanVien  varchar(12)   NOT NULL PRIMARY KEY,   -- NVNNNN (ma nhan su TINH, khong gan ngay)
    hoTen       nvarchar(100) NOT NULL,
    soDienThoai varchar(10)   NULL,
    ngaySinh    date          NULL,
    gioiTinh    bit           NULL,
    cccd        varchar(12)   NULL,   -- khong UNIQUE o DB (unique index khong chap nhan nhieu NULL); kiem tra o BUS khi can
    chucVu      nvarchar(10)  NOT NULL CHECK (chucVu IN (N'LE_TAN', N'BAC_SI', N'PHU_TA', N'QUAN_LY')),
    conLamViec  bit           NOT NULL DEFAULT 1
);
GO
CREATE TABLE TaiKhoan (
    tenDangNhap nvarchar(50) NOT NULL PRIMARY KEY,
    matKhau     varchar(64)  NOT NULL,                 -- hash SHA-256 (hex 64 ky tu), KHONG luu mat khau goc
    trangThai   nvarchar(10) NOT NULL DEFAULT N'HOAT_DONG' CHECK (trangThai IN (N'HOAT_DONG', N'BI_KHOA')),
    maNhanVien  varchar(12)  NOT NULL UNIQUE REFERENCES NhanVien(maNhanVien)
);
GO
PRINT N'002_nhanvien_taikhoan OK';
GO


-- 003_dichvu.sql (chủ file: Duy)

GO
CREATE TABLE DichVu (
    maDichVu       varchar(6)    NOT NULL PRIMARY KEY,  -- DVNNNN
    tenDichVu      nvarchar(100) NOT NULL UNIQUE,
    donGiaNiemYet  decimal(18,2) NOT NULL CHECK (donGiaNiemYet >= 0),
    trangThai      nvarchar(15)  NOT NULL DEFAULT N'DANG_PHUC_VU' CHECK (trangThai IN (N'DANG_PHUC_VU', N'NGUNG_PHUC_VU'))
);
GO
PRINT N'003_dichvu OK';
GO

-- 004_thuoc.sql (chủ file: Thắng)

GO
CREATE TABLE Thuoc (
    maThuoc   varchar(6)    NOT NULL PRIMARY KEY,   -- THNNNN
    tenThuoc  nvarchar(100) NOT NULL,
    donViTinh nvarchar(20)  NOT NULL
);
GO
PRINT N'004_thuoc OK';
GO


-- 005_benhnhan.sql (chủ file: Huy)
-- LUU Y: cccd KHONG dat UNIQUE o DB vi SQL Server khong cho phep unique index
-- chap nhieu gia tri NULL (cau hinh filtered index bat buoc SET option tren moi
-- phien ket noi — rui ro voi JDBC). Tinh duy nhat cccd do BenhNhan_BUS kiem tra
-- truoc khi luu (TB13), so dien thoai KHONG la ma dinh danh duy nhat (chot cua nhom).

GO
CREATE TABLE BenhNhan (
    maBenhNhan   varchar(12)   NOT NULL PRIMARY KEY,  -- BNyyMMddNNNN
    hoTen        nvarchar(100) NOT NULL,
    soDienThoai  varchar(10)   NOT NULL CHECK (soDienThoai LIKE '0%' AND LEN(soDienThoai) = 10),
    cccd         varchar(12)   NULL CHECK (cccd IS NULL OR LEN(cccd) = 12),
    ngaySinh     date          NOT NULL,
    diaChi       nvarchar(200) NULL,
    tienSuDiUng  nvarchar(500) NULL
);
GO
PRINT N'005_benhnhan OK';
GO



-- 006_hosobenhan.sql (chủ file: Thắng) — 1 benh nhan chi co 1 ho so

GO
CREATE TABLE HoSoBenhAn (
    maHoSo           varchar(12)   NOT NULL PRIMARY KEY,   -- HSyyMMddNNNN
    tienSuBenhLy     nvarchar(500) NULL,
    ghiChuChuyenMon  nvarchar(500) NULL,
    maBenhNhan       varchar(12)   NOT NULL UNIQUE REFERENCES BenhNhan(maBenhNhan)
);
GO
PRINT N'006_hosobenhan OK';
GO


-- 007_phieukham.sql (chủ file: Huy)

GO
CREATE TABLE PhieuKham (
    maPhieuKham        varchar(12)   NOT NULL PRIMARY KEY,  -- PKyyMMddNNNN
    ngayKham           date          NOT NULL,
    soThuTu            int           NOT NULL CHECK (soThuTu > 0),
    lyDoKham           nvarchar(500) NOT NULL,
    chanDoan           nvarchar(500) NULL,
    ketQuaDieuTri      nvarchar(500) NULL,
    ghiChuThuocSuDung  nvarchar(500) NULL,
    ghiChuThuocTuMua   nvarchar(500) NULL,
    trangThai          nvarchar(10)  NOT NULL DEFAULT N'CHO_KHAM'
                       CHECK (trangThai IN (N'CHO_KHAM', N'DANG_KHAM', N'HOAN_TAT')),
    maBenhNhan         varchar(12)   NOT NULL REFERENCES BenhNhan(maBenhNhan),
    maNhanVien         varchar(12)   NOT NULL REFERENCES NhanVien(maNhanVien),  -- bac si
    maPhong            varchar(4)    NOT NULL REFERENCES PhongKham(maPhong),
    maHoSo             varchar(12)   NULL REFERENCES HoSoBenhAn(maHoSo),
    -- KHONG UNIQUE o DB: SQL Server khong cho unique index chap nhieu nhieu NULL;
    -- rang buoc "1 hoa don phi chi gan 1 phieu" do BUS kiem tra truoc khi gan.
    maHoaDonPhiKham    varchar(12)   NULL,  -- FK them o 008 (sau khi co bang HoaDon)
    CONSTRAINT UQ_PhieuKham_STT UNIQUE (ngayKham, maPhong, soThuTu)
);
GO
PRINT N'007_phieukham OK';
GO

-- 008_hoadon_chitiethoadon.sql (chủ file: Huy)

GO
CREATE TABLE HoaDon (
    maHoaDon            varchar(12)   NOT NULL PRIMARY KEY,  -- HDyyMMddNNNN
    ngayThu             datetime2(0)  NOT NULL,
    hinhThucThanhToan   nvarchar(15)  NOT NULL CHECK (hinhThucThanhToan IN (N'TIEN_MAT', N'CHUYEN_KHOAN')),
    daThanhToan         bit           NOT NULL DEFAULT 0,
    tienKhachDua        decimal(18,2) NULL,
    maBenhNhan          varchar(12)   NOT NULL REFERENCES BenhNhan(maBenhNhan),
    maNhanVien          varchar(12)   NOT NULL REFERENCES NhanVien(maNhanVien)  -- le tan thu tien
);
GO
-- thanhTien la cot thuong + CHECK nhat quan (thay cho computed PERSISTED:
-- cot computed bat buoc SET option tren moi phien ket noi — rui ro voi JDBC).
CREATE TABLE ChiTietHoaDon (
    maHoaDon  varchar(12)   NOT NULL REFERENCES HoaDon(maHoaDon),
    maDichVu  varchar(6)    NOT NULL REFERENCES DichVu(maDichVu),
    soLuong   int           NOT NULL CHECK (soLuong > 0),
    donGia    decimal(18,2) NOT NULL,                 -- snapshot gia tai thoi diem thu
    thanhTien decimal(18,2) NOT NULL,
    CONSTRAINT CK_CTHD_ThanhTien CHECK (thanhTien = soLuong * donGia),
    CONSTRAINT PK_ChiTietHoaDon PRIMARY KEY (maHoaDon, maDichVu)
);
GO
-- FK hoa don phi kham them sau vi PhieuKham tao o 007 truoc HoaDon
ALTER TABLE PhieuKham ADD CONSTRAINT FK_PhieuKham_HoaDon
    FOREIGN KEY (maHoaDonPhiKham) REFERENCES HoaDon(maHoaDon);
GO
PRINT N'008_hoadon_chitiethoadon OK';
GO



-- 009_chidinhdichvu.sql (chủ file: Thắng)

GO
CREATE TABLE ChiDinhDichVu (
    maPhieuKham varchar(12) NOT NULL REFERENCES PhieuKham(maPhieuKham),
    maDichVu    varchar(6)  NOT NULL REFERENCES DichVu(maDichVu),
    CONSTRAINT PK_ChiDinhDichVu PRIMARY KEY (maPhieuKham, maDichVu)
);
GO
PRINT N'009_chidinhdichvu OK';
GO


-- 010_chitietcapthuoc.sql (chủ file: Thắng)

GO
CREATE TABLE ChiTietCapThuoc (
    maPhieuKham     varchar(12)   NOT NULL REFERENCES PhieuKham(maPhieuKham),
    maThuoc         varchar(6)    NOT NULL REFERENCES Thuoc(maThuoc),
    soLuong         int           NOT NULL CHECK (soLuong > 0),
    ghiChuCapThuoc  nvarchar(300) NULL,
    CONSTRAINT PK_ChiTietCapThuoc PRIMARY KEY (maPhieuKham, maThuoc)
);
GO
PRINT N'010_chitietcapthuoc OK';
GO


-- 012_hoadon_phieukham.sql — lien ket hoa don dich vu cuoi luot voi phieu kham
-- (chuc nang "Thanh toan" + "HOA DON KHAM" trong so do luong Word — LT-06)

GO
ALTER TABLE HoaDon ADD maPhieuKham varchar(12) NULL REFERENCES PhieuKham(maPhieuKham);
GO
PRINT N'012_hoadon_phieukham OK';
GO



GO
IF OBJECT_ID(N'dbo.HangHoa', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.HangHoa (
        maHangHoa varchar(10) NOT NULL PRIMARY KEY,
        tenHangHoa nvarchar(100) NOT NULL,
        donViTinh nvarchar(30) NOT NULL,
        soLuongTon int NOT NULL CONSTRAINT CK_HangHoa_SoLuong CHECK (soLuongTon >= 0),
        mucTonToiThieu int NOT NULL CONSTRAINT CK_HangHoa_MucTon CHECK (mucTonToiThieu >= 0)
    );
END
GO
PRINT N'013_hanghoa OK';
GO



-- 014_chidinh_sorang.sql (Gop y GV 2/7: ghi ro rang so bao nhieu khi chi dinh dieu tri)

GO
ALTER TABLE ChiDinhDichVu ADD soRang nvarchar(100) NULL;   -- FDI, vd: "36,37"
GO
PRINT N'014_chidinh_sorang OK';
GO


-- Enforce one patient record per phone number, including concurrent requests.

GO

IF EXISTS (
    SELECT soDienThoai
    FROM dbo.BenhNhan
    GROUP BY soDienThoai
    HAVING COUNT(*) > 1
)
BEGIN
    SELECT soDienThoai, COUNT(*) AS soHoSo
    FROM dbo.BenhNhan
    GROUP BY soDienThoai
    HAVING COUNT(*) > 1;
    ;THROW 51020, N'Duplicate patient phone numbers exist. Resolve them before applying this constraint.', 1;
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.key_constraints WHERE name = N'UQ_BenhNhan_SoDienThoai'
)
BEGIN
    ALTER TABLE dbo.BenhNhan
        ADD CONSTRAINT UQ_BenhNhan_SoDienThoai UNIQUE (soDienThoai);
END;
GO

PRINT N'014_unique_benhnhan_sdt OK';
GO



-- 015_phacdo_hen.sql (Gop y GV 2/7: phac do dieu tri + lich hen tai kham theo tung buoi)

GO
ALTER TABLE PhieuKham ADD phacDieuTri nvarchar(500) NULL;   -- phac do bac si lap
ALTER TABLE PhieuKham ADD ngayHenTiep date NULL;            -- lich hen tai kham buoi tiep
GO
PRINT N'015_phacdo_hen OK';
GO



-- 016_tai_khoan_ca_nhan.sql — doi tai khoan vai tro (letan/bacsi1/...) thanh TAI KHOAN CA NHAN
-- (Gop y GV: tai khoan phai gan nguoi dung cu the, khong dung ten vai tro lam chung)

GO
UPDATE TaiKhoan SET tenDangNhap = N'huyhd'     WHERE tenDangNhap = N'letan';
UPDATE TaiKhoan SET tenDangNhap = N'thanghq'   WHERE tenDangNhap = N'bacsi1';
UPDATE TaiKhoan SET tenDangNhap = N'chaulm'    WHERE tenDangNhap = N'bacsi2';
UPDATE TaiKhoan SET tenDangNhap = N'thanhtpc'  WHERE tenDangNhap = N'phuta';
UPDATE TaiKhoan SET tenDangNhap = N'duynt'     WHERE tenDangNhap = N'quanly';
UPDATE TaiKhoan SET tenDangNhap = N'haph'      WHERE tenDangNhap = N'lockacc';
GO
PRINT N'016_tai_khoan_ca_nhan OK';
GO


-- 017_tai_khoan_ma_nv.sql (Gop y GV P2-4: "moi nhan vien dung MA NHAN SU/tai khoan dinh danh rieng")
-- Username = chinh MA NHAN VIEN (NVyyMMddNNNN) — khong dung biet danh ca nhan (huyhd...), khong dung ten vai tro.

GO
UPDATE TaiKhoan SET tenDangNhap = maNhanVien;   -- 1-1: TaiKhoan.maNhanVien la UNIQUE FK
GO
PRINT N'017_tai_khoan_ma_nv OK';
GO


-- 018_ma_nv_ngan.sql (user chot 08/11: ma nhan vien ngan NV0001 — thuc te dinh, khong gan ngay)
-- NV la thuc the TINH (nhan su) -> ma NV0001..; BN/HS/PK/HD la giao dich/don -> giu yyMMddNNNN de ghi ngay phat sinh.
-- Truong maNhanVien varchar(12) giu nguyen (NV0001 < 12 ky tu).

GO
PRINT N'018: chay qua JDBC (NOCHECK FK -> doi ma -> CHECK lai) — xem script java kem theo';
GO


-- 019_ca_thu_ngan.sql (09/11 — chốt ca thu ngân như app quản lý POS)
-- Ca lam viec: mo ca -> thu trong ca -> CHOT CA (bang ke + xac nhan) -> nhan vien sau NHAN CA.

GO
CREATE TABLE CaThuNgan (
    maCa           varchar(12)   NOT NULL PRIMARY KEY,     -- CTnnnn
    maNhanVien     varchar(12)   NOT NULL REFERENCES NhanVien(maNhanVien),  -- nhan vien MO ca
    thoiGianMo     datetime2(0)  NOT NULL,
    thoiGianChot   datetime2(0)  NULL,                      -- NULL = DANG MO
    doanhThuDichVu decimal(18,2) NULL,                      -- snapshot luc chot (dich vu cuoi luot)
    phiThuHo       decimal(18,2) NULL,                      -- snapshot luc chot (phi kham dau vao)
    trangThai      nvarchar(10)  NOT NULL DEFAULT N'DANG_MO'
                   CHECK (trangThai IN (N'DANG_MO', N'DA_CHOT'))
);
GO
PRINT N'019_ca_thu_ngan OK';
GO




GO
IF COL_LENGTH('dbo.PhongKham', 'maBacSi') IS NULL
    ALTER TABLE dbo.PhongKham ADD maBacSi varchar(12) NULL;
IF COL_LENGTH('dbo.PhongKham', 'maPhuTa') IS NULL
    ALTER TABLE dbo.PhongKham ADD maPhuTa varchar(12) NULL;
GO
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_PhongKham_BacSi')
    ALTER TABLE dbo.PhongKham ADD CONSTRAINT FK_PhongKham_BacSi
        FOREIGN KEY (maBacSi) REFERENCES dbo.NhanVien(maNhanVien);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_PhongKham_PhuTa')
    ALTER TABLE dbo.PhongKham ADD CONSTRAINT FK_PhongKham_PhuTa
        FOREIGN KEY (maPhuTa) REFERENCES dbo.NhanVien(maNhanVien);
GO
PRINT N'020_phan_cong_phong OK';
GO

GO
-- Thắng: nâng cấp bổ sung, không reset hoặc ghi đè nội dung khám cũ.
-- Chạy sau sqlchung.sql + seed_gop_n15_ptud_db.sql. Chọn đúng database trước khi chạy.
-- Script giữ nguyên khóa ghép ChiDinhDichVu và ChiTietHoaDon để tương thích thu ngân.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.PhieuKham', 'phienBan') IS NULL
BEGIN
    ALTER TABLE dbo.PhieuKham ADD phienBan int NOT NULL CONSTRAINT DF_PK_PhienBan DEFAULT 0,
        trieuChung nvarchar(1000) NULL, khamLamSang nvarchar(2000) NULL,
        tienSuTaiLanKham nvarchar(1000) NULL, diUngTaiLanKham nvarchar(1000) NULL,
        thuocDangDung nvarchar(1000) NULL, danDo nvarchar(2000) NULL,
        chanDoanSoBo bit NOT NULL CONSTRAINT DF_PK_SoBo DEFAULT 0;
END;
IF COL_LENGTH('dbo.ChiDinhDichVu', 'soLuong') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD soLuong int NOT NULL CONSTRAINT DF_CD_SoLuong DEFAULT 1,
        donGia decimal(18,2) NULL, tenDichVu nvarchar(100) NULL, donViTinh nvarchar(20) NULL;
    -- SQL Server compiles a batch before executing ALTER ADD. Compile the checks after the columns exist.
    EXEC(N'ALTER TABLE dbo.ChiDinhDichVu ADD CONSTRAINT CK_CD_SoLuong CHECK (soLuong > 0),
        CONSTRAINT CK_CD_DonGia CHECK (donGia IS NULL OR donGia >= 0)');
END;
IF OBJECT_ID('dbo.GhiNhanKham','U') IS NULL
BEGIN
    CREATE TABLE dbo.GhiNhanKham (
        maGhiNhan varchar(12) NOT NULL PRIMARY KEY,
        maPhieuKham varchar(12) NOT NULL REFERENCES dbo.PhieuKham(maPhieuKham),
        phamVi varchar(15) NOT NULL CHECK (phamVi IN ('THEO_RANG','HAM_TREN','HAM_DUOI','HAI_HAM','KHAC')),
        viTriKhac nvarchar(300) NULL,
        chanDoan nvarchar(1000) NULL, noiDung nvarchar(2000) NULL, ketQua nvarchar(2000) NULL,
        trangThai varchar(20) NOT NULL CHECK (trangThai IN ('GHI_NHAN','CHO_THUC_HIEN','DANG_THUC_HIEN','DA_THUC_HIEN','CO_KET_QUA','HUY')),
        maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien), thoiDiem datetime2(0) NOT NULL,
        CONSTRAINT UQ_GNK_Phieu UNIQUE (maGhiNhan,maPhieuKham)
    );
    CREATE INDEX IX_GNK_Phieu ON dbo.GhiNhanKham(maPhieuKham,thoiDiem,maGhiNhan);
    CREATE TABLE dbo.GhiNhanRang (
        maGhiNhan varchar(12) NOT NULL REFERENCES dbo.GhiNhanKham(maGhiNhan),
        soRang varchar(2) NOT NULL,
        CONSTRAINT PK_GhiNhanRang PRIMARY KEY (maGhiNhan,soRang),
        CONSTRAINT CK_GhiNhanRang_FDI CHECK (
            soRang IN ('11','12','13','14','15','16','17','18','21','22','23','24','25','26','27','28',
            '31','32','33','34','35','36','37','38','41','42','43','44','45','46','47','48',
            '51','52','53','54','55','61','62','63','64','65','71','72','73','74','75','81','82','83','84','85'))
    );
END;
IF OBJECT_ID('dbo.NhatKyBenhAn','U') IS NULL
BEGIN
    CREATE TABLE dbo.NhatKyBenhAn (
        maNhatKy bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,
        maPhieuKham varchar(12) NOT NULL REFERENCES dbo.PhieuKham(maPhieuKham),
        maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        thoiDiem datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
        thaoTac nvarchar(30) NOT NULL, lyDo nvarchar(1000) NULL,
        noiDung nvarchar(max) NOT NULL
    );
    CREATE INDEX IX_NKBA_Phieu ON dbo.NhatKyBenhAn(maPhieuKham,maNhatKy);
END;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.PhieuKham') AND name='IX_PK_BenhNhanNgay')
    CREATE INDEX IX_PK_BenhNhanNgay ON dbo.PhieuKham(maBenhNhan,ngayKham DESC,maPhieuKham DESC);
COMMIT;
GO
PRINT N'021: giữ nguyên dữ liệu cũ; chưa suy diễn giá lịch sử, số buổi hoặc kết quả điều trị.';

GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.ChiTietCapThuoc','tenThuoc') IS NULL
    ALTER TABLE dbo.ChiTietCapThuoc ADD tenThuoc nvarchar(100) NULL, donViTinh nvarchar(20) NULL;
COMMIT;
GO

GO
-- Phân nhóm chỉ các dịch vụ có sẵn, đối chiếu cả mã và tên. Không sửa tên/giá/trạng thái.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.DichVu','nhomDichVu') IS NULL
    ALTER TABLE dbo.DichVu ADD nhomDichVu nvarchar(100) NOT NULL CONSTRAINT DF_DV_Nhom DEFAULT N'Chưa phân nhóm',
        donViTinh nvarchar(20) NOT NULL CONSTRAINT DF_DV_DonVi DEFAULT N'Lần',tuKhoa nvarchar(300) NULL;
COMMIT;
GO
UPDATE dbo.DichVu SET nhomDichVu=N'Khám và tư vấn',donViTinh=N'Lần',tuKhoa=N'khám' WHERE maDichVu='DV0001' AND tenDichVu=N'Phí khám ban đầu' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Nha chu và vệ sinh',donViTinh=N'Lần',tuKhoa=N'lấy cao răng' WHERE maDichVu='DV0002' AND tenDichVu=N'Cạo vôi răng' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Chữa tủy và trám',donViTinh=N'Răng',tuKhoa=N'trám răng composite' WHERE maDichVu='DV0003' AND tenDichVu=N'Hàn răng composite' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Nhổ răng',donViTinh=N'Răng',tuKhoa=N'nhổ răng' WHERE maDichVu='DV0004' AND tenDichVu=N'Nhổ răng thường' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Thẩm mỹ',donViTinh=N'Lần',tuKhoa=N'tẩy trắng' WHERE maDichVu='DV0005' AND tenDichVu=N'Tẩy trắng răng' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Chụp phim',donViTinh=N'Phim',tuKhoa=N'panorex toàn cảnh' WHERE maDichVu='DV0006' AND tenDichVu=N'Chụp phim Panorama' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Chữa tủy và trám',donViTinh=N'Răng',tuKhoa=N'trám răng hàn răng' WHERE maDichVu='DV0007' AND tenDichVu=N'Trát răng sâu' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Chữa tủy và trám',donViTinh=N'Răng',tuKhoa=N'chữa tủy điều trị nội nha' WHERE maDichVu='DV0008' AND tenDichVu=N'Lấy tủy răng' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Phục hình',donViTinh=N'Răng',tuKhoa=N'bọc răng mão răng' WHERE maDichVu='DV0009' AND tenDichVu=N'Đội mão răng sứ' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Thẩm mỹ',donViTinh=N'Gói',tuKhoa=N'tẩy trắng' WHERE maDichVu='DV0012' AND tenDichVu=N'Tẩy trắng tại nhà (kèm máng)' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Chỉnh nha',donViTinh=N'Lần',tuKhoa=N'niềng răng' WHERE maDichVu='DV0013' AND tenDichVu=N'Chỉnh nha - tái khám niềng' AND nhomDichVu=N'Chưa phân nhóm';
UPDATE dbo.DichVu SET nhomDichVu=N'Chụp phim',donViTinh=N'Phim',tuKhoa=N'x quang tại chỗ' WHERE maDichVu='DV0014' AND tenDichVu=N'Chụp phim răng vùng' AND nhomDichVu=N'Chưa phân nhóm';
GO

GO
-- Thắng / BS-03: kế hoạch nhiều buổi. Không tạo buổi giả từ lịch hẹn hoặc số lượt khám.
-- Sau 021, 022, 023. Chọn database đích; không CREATE/DROP database.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.KeHoachDieuTri','U') IS NULL
BEGIN
    CREATE TABLE dbo.KeHoachDieuTri (
        maKeHoach varchar(12) NOT NULL PRIMARY KEY,
        maBenhNhan varchar(12) NOT NULL REFERENCES dbo.BenhNhan(maBenhNhan),
        maBacSi varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        tenKeHoach nvarchar(200) NOT NULL, chanDoan nvarchar(1000) NULL, mucTieu nvarchar(1000) NULL,
        tuVan nvarchar(2000) NULL, lyDoThayDoi nvarchar(1000) NULL, ghiChu nvarchar(1000) NULL,
        dongY varchar(20) NOT NULL CHECK(dongY IN ('CHUA_XAC_NHAN','DONG_Y','TU_CHOI','TRI_HOAN')),
        trangThai varchar(20) NOT NULL CHECK(trangThai IN ('DU_KIEN','DANG_THUC_HIEN','HOAN_THANH','TAM_HOAN','HUY')),
        soBuoiDuKien int NULL CHECK(soBuoiDuKien > 0), phienBan int NOT NULL DEFAULT 0,
        thoiDiem datetime2(0) NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE INDEX IX_KH_BenhNhan ON dbo.KeHoachDieuTri(maBenhNhan,thoiDiem DESC);
    CREATE TABLE dbo.HangMucDieuTri (
        maHangMuc varchar(12) NOT NULL PRIMARY KEY,
        maKeHoach varchar(12) NOT NULL REFERENCES dbo.KeHoachDieuTri(maKeHoach),
        thuTu int NOT NULL CHECK(thuTu > 0),
        phamVi varchar(15) NOT NULL CHECK(phamVi IN ('THEO_RANG','HAM_TREN','HAM_DUOI','HAI_HAM','KHAC')),
        soRang varchar(160) NULL, viTriKhac nvarchar(300) NULL,
        noiDung nvarchar(2000) NOT NULL, ghiChu nvarchar(1000) NULL,
        trangThai varchar(20) NOT NULL CHECK(trangThai IN ('DU_KIEN','DANG_THUC_HIEN','HOAN_THANH','TAM_HOAN','HUY')),
        maDichVu varchar(6) NULL REFERENCES dbo.DichVu(maDichVu), duToan decimal(18,2) NULL CHECK(duToan >= 0),
        CONSTRAINT CK_HM_ViTri CHECK((phamVi='THEO_RANG' AND LEN(soRang)>0) OR (phamVi<>'THEO_RANG' AND soRang IS NULL))
    );
    CREATE INDEX IX_HM_KeHoach ON dbo.HangMucDieuTri(maKeHoach,thuTu);
    CREATE TABLE dbo.NhatKyKeHoach (
        maNhatKy bigint IDENTITY PRIMARY KEY,
        maKeHoach varchar(12) NOT NULL REFERENCES dbo.KeHoachDieuTri(maKeHoach),
        maPhieuKham varchar(12) NOT NULL REFERENCES dbo.PhieuKham(maPhieuKham),
        maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        thoiDiem datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
        thaoTac nvarchar(30) NOT NULL, lyDo nvarchar(1000) NULL, noiDung nvarchar(max) NOT NULL
    );
END;
IF COL_LENGTH('dbo.GhiNhanKham','maHangMuc') IS NULL
    ALTER TABLE dbo.GhiNhanKham ADD maHangMuc varchar(12) NULL REFERENCES dbo.HangMucDieuTri(maHangMuc),
        ngayThucHien datetime2(0) NULL;
IF COL_LENGTH('dbo.ChiDinhDichVu','maHangMuc') IS NULL
    ALTER TABLE dbo.ChiDinhDichVu ADD maHangMuc varchar(12) NULL REFERENCES dbo.HangMucDieuTri(maHangMuc),
        maGhiNhan varchar(12) NULL REFERENCES dbo.GhiNhanKham(maGhiNhan);
IF OBJECT_ID('dbo.PhiHangMuc','U') IS NULL
    CREATE TABLE dbo.PhiHangMuc (
        maHangMuc varchar(12) NOT NULL REFERENCES dbo.HangMucDieuTri(maHangMuc),
        maDichVu varchar(6) NOT NULL, maPhieuKham varchar(12) NOT NULL,
        CONSTRAINT PK_PhiHangMuc PRIMARY KEY (maHangMuc,maDichVu),
        CONSTRAINT FK_PhiHM_ChiDinh FOREIGN KEY (maPhieuKham,maDichVu) REFERENCES dbo.ChiDinhDichVu(maPhieuKham,maDichVu)
    );
COMMIT;
GO

GO
-- Thắng: trường toa thuốc là dữ liệu bác sĩ nhập, không tự tính liều hoặc suy diễn chỉ định.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
ALTER TABLE dbo.ChiDinhDichVu ALTER COLUMN soRang nvarchar(160) NULL;
IF COL_LENGTH('dbo.ChiTietCapThuoc','lieuMoiLan') IS NULL
    ALTER TABLE dbo.ChiTietCapThuoc ADD hamLuongDangDung nvarchar(100) NULL,lieuMoiLan nvarchar(100) NULL,
        duongDung nvarchar(50) NULL,soLanNgay int NULL CHECK(soLanNgay>0),soNgay int NULL CHECK(soNgay>0),
        buoiDung nvarchar(100) NULL,chanDoanLienQuan nvarchar(500) NULL,ngayKe datetime2(0) NULL;
IF COL_LENGTH('dbo.DichVu','phamViApDung') IS NULL
    ALTER TABLE dbo.DichVu ADD phamViApDung varchar(20) NOT NULL DEFAULT 'LINH_HOAT'
        CHECK(phamViApDung IN ('LINH_HOAT','THEO_RANG','TOAN_CANH'));
COMMIT;
GO
-- Chỉ phân loại chính xác mã + tên đã có; không sửa đơn giá hoặc nội dung bệnh án cũ.
UPDATE dbo.DichVu SET phamViApDung='THEO_RANG' WHERE phamViApDung='LINH_HOAT' AND (
 (maDichVu='DV0003' AND tenDichVu=N'Hàn răng composite') OR (maDichVu='DV0004' AND tenDichVu=N'Nhổ răng thường') OR
 (maDichVu='DV0007' AND tenDichVu=N'Trát răng sâu') OR (maDichVu='DV0008' AND tenDichVu=N'Lấy tủy răng') OR
 (maDichVu='DV0009' AND tenDichVu=N'Đội mão răng sứ'));
UPDATE dbo.DichVu SET phamViApDung='TOAN_CANH' WHERE phamViApDung='LINH_HOAT' AND maDichVu='DV0006' AND tenDichVu=N'Chụp phim Panorama';
GO

GO
-- Mẫu do bác sĩ chủ động lưu. Không seed toa thuốc hoặc phác đồ chuyên môn tự suy diễn.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.MauChuyenMon','U') IS NULL
    CREATE TABLE dbo.MauChuyenMon (
        maMau varchar(12) NOT NULL PRIMARY KEY,
        loai varchar(15) NOT NULL CHECK(loai IN ('KE_HOACH','TOA_THUOC')),
        tenMau nvarchar(200) NOT NULL, noiDung nvarchar(max) NOT NULL,
        maNguoiLap varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        phienBan int NOT NULL DEFAULT 0, thoiDiem datetime2(0) NOT NULL DEFAULT SYSDATETIME()
    );
COMMIT;
GO

GO
-- Thắng: kết quả gắn đúng ghi nhận + phiếu. Không tự tạo dữ liệu y khoa.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.KetQuaKhaoSat','U') IS NULL
    CREATE TABLE dbo.KetQuaKhaoSat (
        maKetQua varchar(12) NOT NULL PRIMARY KEY,
        maGhiNhan varchar(12) NOT NULL,maPhieuKham varchar(12) NOT NULL,
        maNguoiGhi varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        ngayThucHien datetime2(0) NOT NULL,thoiDiemGhi datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
        nhanXet nvarchar(2000) NOT NULL,lyDoBoSung nvarchar(1000) NULL,
        tenTep nvarchar(200) NULL,loaiTep varchar(30) NULL,noiDungTep varbinary(max) NULL,
        dauVanTay varchar(64) NOT NULL,
        CONSTRAINT FK_KQ_GhiNhan FOREIGN KEY(maGhiNhan,maPhieuKham) REFERENCES dbo.GhiNhanKham(maGhiNhan,maPhieuKham),
        CONSTRAINT UQ_KQ_NoDung UNIQUE(maGhiNhan,dauVanTay),
        CONSTRAINT CK_KQ_Tep CHECK((tenTep IS NULL AND loaiTep IS NULL AND noiDungTep IS NULL) OR
            (tenTep IS NOT NULL AND loaiTep IN ('image/png','image/jpeg','application/pdf') AND DATALENGTH(noiDungTep) BETWEEN 1 AND 10485760))
    );
COMMIT;
GO

GO
-- Một dòng tính phí có thể liên kết nhiều ghi nhận răng riêng; không nhân giá theo số liên kết.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.ChiDinhGhiNhan','U') IS NULL
BEGIN
    CREATE TABLE dbo.ChiDinhGhiNhan (
        maPhieuKham varchar(12) NOT NULL,maDichVu varchar(6) NOT NULL,maGhiNhan varchar(12) NOT NULL,
        CONSTRAINT PK_ChiDinhGhiNhan PRIMARY KEY(maPhieuKham,maDichVu,maGhiNhan),
        CONSTRAINT FK_CDGN_ChiDinh FOREIGN KEY(maPhieuKham,maDichVu) REFERENCES dbo.ChiDinhDichVu(maPhieuKham,maDichVu),
        CONSTRAINT FK_CDGN_GhiNhan FOREIGN KEY(maGhiNhan,maPhieuKham) REFERENCES dbo.GhiNhanKham(maGhiNhan,maPhieuKham)
    );
END;
INSERT INTO dbo.ChiDinhGhiNhan(maPhieuKham,maDichVu,maGhiNhan)
SELECT c.maPhieuKham,c.maDichVu,c.maGhiNhan FROM dbo.ChiDinhDichVu c WHERE c.maGhiNhan IS NOT NULL
AND NOT EXISTS(SELECT 1 FROM dbo.ChiDinhGhiNhan x WHERE x.maPhieuKham=c.maPhieuKham AND x.maDichVu=c.maDichVu AND x.maGhiNhan=c.maGhiNhan);
COMMIT;
GO

GO
-- Sau 024 và 028. Chọn database đích, dừng app cũ trước khi triển khai.
-- Chỉ bổ sung bảng; không sửa/xóa cột cũ hoặc nhật ký đã lưu.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('dbo.HangMucDieuTri','U') IS NULL
    THROW 51030, 'Missing migration 024. Stop; do not reset data.', 1;
IF OBJECT_ID('dbo.DuToanDichVu','U') IS NULL
BEGIN
    IF EXISTS (SELECT 1 FROM dbo.HangMucDieuTri WHERE maDichVu IS NULL AND duToan > 0)
        THROW 51031, 'Unmapped legacy estimate. Review before migration.', 1;
    CREATE TABLE dbo.DuToanDichVu (
        maHangMuc varchar(12) NOT NULL REFERENCES dbo.HangMucDieuTri(maHangMuc),
        maDichVu varchar(6) NOT NULL REFERENCES dbo.DichVu(maDichVu),
        soLuong int NOT NULL CHECK (soLuong BETWEEN 1 AND 9999),
        donGia decimal(18,2) NOT NULL CHECK (donGia >= 0),
        donViTinh nvarchar(30) NULL,
        CONSTRAINT PK_DuToanDichVu PRIMARY KEY (maHangMuc,maDichVu)
    );
    -- Bản cũ chỉ lưu thành tiền, không lưu số lượng: giữ nguyên thành tiền với SL=1.
    INSERT INTO dbo.DuToanDichVu(maHangMuc,maDichVu,soLuong,donGia,donViTinh)
        SELECT h.maHangMuc,h.maDichVu,1,COALESCE(h.duToan,d.donGiaNiemYet),d.donViTinh
        FROM dbo.HangMucDieuTri h JOIN dbo.DichVu d ON d.maDichVu=h.maDichVu;
END;
COMMIT;
GO

IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0)<>26
    THROW 51032, 'Expected 26 clinic tables.', 1;
COMMIT TRANSACTION;
PRINT 'PASS: 26 tables, schema compatible with application and migration 030.';
GO
