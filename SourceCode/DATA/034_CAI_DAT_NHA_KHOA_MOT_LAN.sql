-- CÀI ĐẶT & NÂNG CẤP NHA KHOA BẰNG MỘT FILE DUY NHẤT (ĐÃ TÍCH HỢP ĐỦ 034 -> 042):
-- Mở file này trong SSMS, chọn đúng SQL Server, bấm F5 (Execute toàn bộ file).
-- Không cần SQLCMD Mode, không cần chạy thêm bất kỳ file SQL lẻ nào khác.
-- 1) Nếu database chưa có bảng: tạo đầy đủ schema 042, tài khoản, danh mục liệu trình, 40 BN & dữ liệu demo sạch.
-- 2) Nếu database đã có dữ liệu (035+): GIỮ NGUYÊN dữ liệu cũ và tự động bổ sung bảng/cột/danh mục còn thiếu lên bản 042.
-- Mật khẩu tài khoản demo TRONG ỨNG DỤNG: 123456 (không phải mật khẩu SQL Server).
SET NOCOUNT ON;
SET XACT_ABORT ON;
DECLARE @TenCSDL sysname = N'N15_PTUD_DB';
DECLARE @NgayDuLieu date = CONVERT(date, GETDATE()); -- Có thể đổi thành '2026-11-11'.

IF @TenCSDL IS NULL OR LEN(LTRIM(RTRIM(@TenCSDL)))=0
    OR LOWER(@TenCSDL) IN (N'master',N'model',N'msdb',N'tempdb')
    THROW 51200, N'Tên database cài đặt không hợp lệ.', 1;
IF @@TRANCOUNT<>0
    THROW 51201, N'Hãy hoàn tất transaction đang mở trước khi chạy file cài đặt.', 1;

DECLARE @ThucThi nvarchar(300)=QUOTENAME(@TenCSDL)+N'.sys.sp_executesql';
DECLARE @CoBang bit=0;
DECLARE @NgayChuoi nvarchar(10)=CONVERT(nvarchar(10),@NgayDuLieu,23);
BEGIN TRY
    IF DB_ID(@TenCSDL) IS NULL
    BEGIN
        DECLARE @TaoCSDL nvarchar(max)=N'CREATE DATABASE '+QUOTENAME(@TenCSDL)+N';';
        EXEC sys.sp_executesql @TaoCSDL;
    END;
    EXEC @ThucThi N'SELECT @CoBang=CASE WHEN EXISTS(SELECT 1 FROM sys.tables WHERE is_ms_shipped=0) THEN 1 ELSE 0 END;',
        N'@CoBang bit OUTPUT', @CoBang=@CoBang OUTPUT;
    IF @CoBang=1
    BEGIN
        DECLARE @DaCo035 bit=0;
        EXEC @ThucThi N'SELECT @DaCo035=CASE WHEN OBJECT_ID(''dbo.DotThanhToan'',''U'') IS NOT NULL THEN 1 ELSE 0 END;',
            N'@DaCo035 bit OUTPUT', @DaCo035=@DaCo035 OUTPUT;
        IF @DaCo035=0
        BEGIN
            PRINT N'Database '+QUOTENAME(@TenCSDL)+N' đã có bảng cũ (trước 035). GIỮ NGUYÊN dữ liệu; hãy đổi @TenCSDL sang tên mới nếu muốn cài bộ 042 đầy đủ.';
            RETURN;
        END;
        PRINT N'Database '+QUOTENAME(@TenCSDL)+N' đã có dữ liệu: GIỮ NGUYÊN toàn bộ chứng từ cũ, tự động kiểm tra và nâng cấp lên bản 042...';
    END;

    EXEC sys.sp_set_session_context @key=N'NgayDemo', @value=@NgayChuoi;
    EXEC sys.sp_set_session_context @key=N'ChoPhepResetDemo', @value=0;
    EXEC sys.sp_set_session_context @key=N'BackupDemoDaXacMinh', @value=0;
    EXEC sys.sp_set_session_context @key=N'DanhMucMoi', @value=1;
    BEGIN TRANSACTION;
    IF @CoBang=0
    BEGIN

-- 1. Schema đầy đủ 031. Các batch dùng chung transaction cài đặt bên ngoài.
    EXEC @ThucThi N'-- 031: schema day du tu 000..030, CHI CAI DATABASE MOI TRONG.
-- Khong DROP/DELETE/USE database co dinh; chon database dung trong SSMS/sqlcmd.
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF EXISTS(SELECT 1 FROM sys.tables WHERE is_ms_shipped=0)
    THROW 51031, ''Database already has tables. Use the demo reset script, not this installer.'', 1;';

    EXEC @ThucThi N'-- Bo dem ma tu dong: 1 dong cho moi (loaiMa, ngay). Cap ma nguyen tu bang UPDATE ... OUTPUT
CREATE TABLE BoDem (
    loaiMa varchar(10)  NOT NULL,
    ngay   date         NOT NULL,
    giaTri int          NOT NULL DEFAULT 0,
    CONSTRAINT PK_BoDem PRIMARY KEY (loaiMa, ngay),
    CONSTRAINT CK_BoDem_GiaTri CHECK (giaTri >= 0)
);';

    EXEC @ThucThi N'-- loaiMa: NV, BN, HS, PK, HD, DV, TH (kiem so trong ma), va ''STT-<maPhong>'' cho so thu tu
PRINT N''000_hatang OK'';';

    EXEC @ThucThi N'-- 001_phongkham.sql (chủ file: Thanh)';

    EXEC @ThucThi N'CREATE TABLE PhongKham (
    maPhong      varchar(4)   NOT NULL PRIMARY KEY,
    tenPhong     nvarchar(50) NOT NULL UNIQUE,
    dangNhanBenh bit          NOT NULL DEFAULT 0
);';

    EXEC @ThucThi N'PRINT N''001_phongkham OK'';';

    EXEC @ThucThi N'-- 002_nhanvien_taikhoan.sql (chủ file: Duy)';

    EXEC @ThucThi N'CREATE TABLE NhanVien (
    maNhanVien  varchar(12)   NOT NULL PRIMARY KEY,   -- NVNNNN (ma nhan su TINH, khong gan ngay)
    hoTen       nvarchar(100) NOT NULL,
    soDienThoai varchar(10)   NULL,
    ngaySinh    date          NULL,
    gioiTinh    bit           NULL,
    cccd        varchar(12)   NULL,   -- khong UNIQUE o DB (unique index khong chap nhan nhieu NULL); kiem tra o BUS khi can
    chucVu      nvarchar(10)  NOT NULL CHECK (chucVu IN (N''LE_TAN'', N''BAC_SI'', N''QUAN_LY'')),
    conLamViec  bit           NOT NULL DEFAULT 1
);';

    EXEC @ThucThi N'CREATE TABLE TaiKhoan (
    tenDangNhap nvarchar(50) NOT NULL PRIMARY KEY,
    matKhau     varchar(64)  NOT NULL,                 -- hash SHA-256 (hex 64 ky tu), KHONG luu mat khau goc
    trangThai   nvarchar(10) NOT NULL DEFAULT N''HOAT_DONG'' CHECK (trangThai IN (N''HOAT_DONG'', N''BI_KHOA'')),
    maNhanVien  varchar(12)  NOT NULL UNIQUE REFERENCES NhanVien(maNhanVien)
);';

    EXEC @ThucThi N'PRINT N''002_nhanvien_taikhoan OK'';';

    EXEC @ThucThi N'-- 003_dichvu.sql (chủ file: Duy)';

    EXEC @ThucThi N'CREATE TABLE DichVu (
    maDichVu       varchar(6)    NOT NULL PRIMARY KEY,  -- DVNNNN
    tenDichVu      nvarchar(100) NOT NULL UNIQUE,
    donGiaNiemYet  decimal(18,2) NOT NULL CHECK (donGiaNiemYet >= 0),
    trangThai      nvarchar(15)  NOT NULL DEFAULT N''DANG_PHUC_VU'' CHECK (trangThai IN (N''DANG_PHUC_VU'', N''NGUNG_PHUC_VU''))
);';

    EXEC @ThucThi N'PRINT N''003_dichvu OK'';';

    EXEC @ThucThi N'-- 004_thuoc.sql (chủ file: Thắng)';

    EXEC @ThucThi N'CREATE TABLE Thuoc (
    maThuoc   varchar(6)    NOT NULL PRIMARY KEY,   -- THNNNN
    tenThuoc  nvarchar(100) NOT NULL,
    donViTinh nvarchar(20)  NOT NULL
);';

    EXEC @ThucThi N'PRINT N''004_thuoc OK'';';

    EXEC @ThucThi N'-- 005_benhnhan.sql (chủ file: Huy)
-- LUU Y: cccd KHONG dat UNIQUE o DB vi SQL Server khong cho phep unique index
-- chap nhieu gia tri NULL (cau hinh filtered index bat buoc SET option tren moi
-- phien ket noi — rui ro voi JDBC). Tinh duy nhat cccd do BenhNhan_BUS kiem tra
-- truoc khi luu (TB13), so dien thoai KHONG la ma dinh danh duy nhat (chot cua nhom).';

    EXEC @ThucThi N'CREATE TABLE BenhNhan (
    maBenhNhan   varchar(12)   NOT NULL PRIMARY KEY,  -- BNyyMMddNNNN
    hoTen        nvarchar(100) NOT NULL,
    soDienThoai  varchar(10)   NOT NULL CHECK (soDienThoai LIKE ''0%'' AND LEN(soDienThoai) = 10),
    cccd         varchar(12)   NULL CHECK (cccd IS NULL OR LEN(cccd) = 12),
    ngaySinh     date          NOT NULL,
    diaChi       nvarchar(200) NULL,
    tienSuDiUng  nvarchar(500) NULL
);';

    EXEC @ThucThi N'PRINT N''005_benhnhan OK'';';

    EXEC @ThucThi N'-- 006_hosobenhan.sql (chủ file: Thắng) — 1 benh nhan chi co 1 ho so';

    EXEC @ThucThi N'CREATE TABLE HoSoBenhAn (
    maHoSo           varchar(12)   NOT NULL PRIMARY KEY,   -- HSyyMMddNNNN
    tienSuBenhLy     nvarchar(500) NULL,
    ghiChuChuyenMon  nvarchar(500) NULL,
    maBenhNhan       varchar(12)   NOT NULL UNIQUE REFERENCES BenhNhan(maBenhNhan)
);';

    EXEC @ThucThi N'PRINT N''006_hosobenhan OK'';';

    EXEC @ThucThi N'-- 007_phieukham.sql (chủ file: Huy)';

    EXEC @ThucThi N'CREATE TABLE PhieuKham (
    maPhieuKham        varchar(12)   NOT NULL PRIMARY KEY,  -- PKyyMMddNNNN
    ngayKham           date          NOT NULL,
    soThuTu            int           NOT NULL CHECK (soThuTu > 0),
    lyDoKham           nvarchar(500) NOT NULL,
    chanDoan           nvarchar(500) NULL,
    ketQuaDieuTri      nvarchar(500) NULL,
    ghiChuThuocSuDung  nvarchar(500) NULL,
    ghiChuThuocTuMua   nvarchar(500) NULL,
    trangThai          nvarchar(10)  NOT NULL DEFAULT N''CHO_KHAM''
                       CHECK (trangThai IN (N''CHO_KHAM'', N''DANG_KHAM'', N''HOAN_TAT'')),
    maBenhNhan         varchar(12)   NOT NULL REFERENCES BenhNhan(maBenhNhan),
    maNhanVien         varchar(12)   NOT NULL REFERENCES NhanVien(maNhanVien),  -- bac si
    maPhong            varchar(4)    NOT NULL REFERENCES PhongKham(maPhong),
    maHoSo             varchar(12)   NULL REFERENCES HoSoBenhAn(maHoSo),
    -- KHONG UNIQUE o DB: SQL Server khong cho unique index chap nhieu nhieu NULL;
    -- rang buoc "1 hoa don phi chi gan 1 phieu" do BUS kiem tra truoc khi gan.
    maHoaDonPhiKham    varchar(12)   NULL,  -- FK them o 008 (sau khi co bang HoaDon)
    CONSTRAINT UQ_PhieuKham_STT UNIQUE (ngayKham, maPhong, soThuTu)
);';

    EXEC @ThucThi N'PRINT N''007_phieukham OK'';';

    EXEC @ThucThi N'-- 008_hoadon_chitiethoadon.sql (chủ file: Huy)';

    EXEC @ThucThi N'CREATE TABLE HoaDon (
    maHoaDon            varchar(12)   NOT NULL PRIMARY KEY,  -- HDyyMMddNNNN
    ngayThu             datetime2(0)  NOT NULL,
    hinhThucThanhToan   nvarchar(15)  NOT NULL CHECK (hinhThucThanhToan IN (N''TIEN_MAT'', N''CHUYEN_KHOAN'')),
    daThanhToan         bit           NOT NULL DEFAULT 0,
    tienKhachDua        decimal(18,2) NULL,
    maBenhNhan          varchar(12)   NOT NULL REFERENCES BenhNhan(maBenhNhan),
    maNhanVien          varchar(12)   NOT NULL REFERENCES NhanVien(maNhanVien)  -- le tan thu tien
);';

    EXEC @ThucThi N'-- thanhTien la cot thuong + CHECK nhat quan (thay cho computed PERSISTED:
-- cot computed bat buoc SET option tren moi phien ket noi — rui ro voi JDBC).
CREATE TABLE ChiTietHoaDon (
    maHoaDon  varchar(12)   NOT NULL REFERENCES HoaDon(maHoaDon),
    maDichVu  varchar(6)    NOT NULL REFERENCES DichVu(maDichVu),
    soLuong   int           NOT NULL CHECK (soLuong > 0),
    donGia    decimal(18,2) NOT NULL,                 -- snapshot gia tai thoi diem thu
    thanhTien decimal(18,2) NOT NULL,
    CONSTRAINT CK_CTHD_ThanhTien CHECK (thanhTien = soLuong * donGia),
    CONSTRAINT PK_ChiTietHoaDon PRIMARY KEY (maHoaDon, maDichVu)
);';

    EXEC @ThucThi N'-- FK hoa don phi kham them sau vi PhieuKham tao o 007 truoc HoaDon
ALTER TABLE PhieuKham ADD CONSTRAINT FK_PhieuKham_HoaDon
    FOREIGN KEY (maHoaDonPhiKham) REFERENCES HoaDon(maHoaDon);';

    EXEC @ThucThi N'PRINT N''008_hoadon_chitiethoadon OK'';';

    EXEC @ThucThi N'-- 009_chidinhdichvu.sql (chủ file: Thắng)';

    EXEC @ThucThi N'CREATE TABLE ChiDinhDichVu (
    maPhieuKham varchar(12) NOT NULL REFERENCES PhieuKham(maPhieuKham),
    maDichVu    varchar(6)  NOT NULL REFERENCES DichVu(maDichVu),
    CONSTRAINT PK_ChiDinhDichVu PRIMARY KEY (maPhieuKham, maDichVu)
);';

    EXEC @ThucThi N'PRINT N''009_chidinhdichvu OK'';';

    EXEC @ThucThi N'-- 010_chitietcapthuoc.sql (chủ file: Thắng)';

    EXEC @ThucThi N'CREATE TABLE ChiTietCapThuoc (
    maPhieuKham     varchar(12)   NOT NULL REFERENCES PhieuKham(maPhieuKham),
    maThuoc         varchar(6)    NOT NULL REFERENCES Thuoc(maThuoc),
    soLuong         int           NOT NULL CHECK (soLuong > 0),
    ghiChuCapThuoc  nvarchar(300) NULL,
    CONSTRAINT PK_ChiTietCapThuoc PRIMARY KEY (maPhieuKham, maThuoc)
);';

    EXEC @ThucThi N'PRINT N''010_chitietcapthuoc OK'';';

    EXEC @ThucThi N'-- 012_hoadon_phieukham.sql — lien ket hoa don dich vu cuoi luot voi phieu kham
-- (chuc nang "Thanh toan" + "HOA DON KHAM" trong so do luong Word — LT-06)';

    EXEC @ThucThi N'ALTER TABLE HoaDon ADD maPhieuKham varchar(12) NULL REFERENCES PhieuKham(maPhieuKham);';

    EXEC @ThucThi N'PRINT N''012_hoadon_phieukham OK'';';

    EXEC @ThucThi N'IF OBJECT_ID(N''dbo.HangHoa'', N''U'') IS NULL
BEGIN
    CREATE TABLE dbo.HangHoa (
        maHangHoa varchar(10) NOT NULL PRIMARY KEY,
        tenHangHoa nvarchar(100) NOT NULL,
        donViTinh nvarchar(30) NOT NULL,
        soLuongTon int NOT NULL CONSTRAINT CK_HangHoa_SoLuong CHECK (soLuongTon >= 0),
        mucTonToiThieu int NOT NULL CONSTRAINT CK_HangHoa_MucTon CHECK (mucTonToiThieu >= 0)
    );
END';

    EXEC @ThucThi N'PRINT N''013_hanghoa OK'';';

    EXEC @ThucThi N'-- 014_chidinh_sorang.sql (Gop y GV 2/7: ghi ro rang so bao nhieu khi chi dinh dieu tri)';

    EXEC @ThucThi N'ALTER TABLE ChiDinhDichVu ADD soRang nvarchar(100) NULL;   -- FDI, vd: "36,37"';

    EXEC @ThucThi N'PRINT N''014_chidinh_sorang OK'';';

    EXEC @ThucThi N'-- Enforce one patient record per phone number, including concurrent requests.';

    EXEC @ThucThi N'IF EXISTS (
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
    ;THROW 51020, N''Duplicate patient phone numbers exist. Resolve them before applying this constraint.'', 1;
END;';

    EXEC @ThucThi N'IF NOT EXISTS (
    SELECT 1 FROM sys.key_constraints WHERE name = N''UQ_BenhNhan_SoDienThoai''
)
BEGIN
    ALTER TABLE dbo.BenhNhan
        ADD CONSTRAINT UQ_BenhNhan_SoDienThoai UNIQUE (soDienThoai);
END;';

    EXEC @ThucThi N'PRINT N''014_unique_benhnhan_sdt OK'';';

    EXEC @ThucThi N'-- 015_phacdo_hen.sql (Gop y GV 2/7: phac do dieu tri + lich hen tai kham theo tung buoi)';

    EXEC @ThucThi N'ALTER TABLE PhieuKham ADD phacDieuTri nvarchar(500) NULL;   -- phac do bac si lap
ALTER TABLE PhieuKham ADD ngayHenTiep date NULL;            -- lich hen tai kham buoi tiep';

    EXEC @ThucThi N'PRINT N''015_phacdo_hen OK'';';

    EXEC @ThucThi N'-- 016_tai_khoan_ca_nhan.sql — doi tai khoan vai tro (letan/bacsi1/...) thanh TAI KHOAN CA NHAN
-- (Gop y GV: tai khoan phai gan nguoi dung cu the, khong dung ten vai tro lam chung)';

    EXEC @ThucThi N'UPDATE TaiKhoan SET tenDangNhap = N''huyhd''     WHERE tenDangNhap = N''letan'';
UPDATE TaiKhoan SET tenDangNhap = N''thanghq''   WHERE tenDangNhap = N''bacsi1'';
UPDATE TaiKhoan SET tenDangNhap = N''chaulm''    WHERE tenDangNhap = N''bacsi2'';
UPDATE TaiKhoan SET tenDangNhap = N''thanhtpc''  WHERE tenDangNhap = N''phuta'';
UPDATE TaiKhoan SET tenDangNhap = N''duynt''     WHERE tenDangNhap = N''quanly'';
UPDATE TaiKhoan SET tenDangNhap = N''haph''      WHERE tenDangNhap = N''lockacc'';';

    EXEC @ThucThi N'PRINT N''016_tai_khoan_ca_nhan OK'';';

    EXEC @ThucThi N'-- 017_tai_khoan_ma_nv.sql (Gop y GV P2-4: "moi nhan vien dung MA NHAN SU/tai khoan dinh danh rieng")
-- Username = chinh MA NHAN VIEN (NVyyMMddNNNN) — khong dung biet danh ca nhan (huyhd...), khong dung ten vai tro.';

    EXEC @ThucThi N'UPDATE TaiKhoan SET tenDangNhap = maNhanVien;   -- 1-1: TaiKhoan.maNhanVien la UNIQUE FK';

    EXEC @ThucThi N'PRINT N''017_tai_khoan_ma_nv OK'';';

    EXEC @ThucThi N'-- 018_ma_nv_ngan.sql (user chot 08/11: ma nhan vien ngan NV0001 — thuc te dinh, khong gan ngay)
-- NV la thuc the TINH (nhan su) -> ma NV0001..; BN/HS/PK/HD la giao dich/don -> giu yyMMddNNNN de ghi ngay phat sinh.
-- Truong maNhanVien varchar(12) giu nguyen (NV0001 < 12 ky tu).';

    EXEC @ThucThi N'PRINT N''018: schema hỗ trợ mã nhân viên ngắn; bộ dữ liệu dùng NV0001, NV0002...'';';

    EXEC @ThucThi N'-- 019_ca_thu_ngan.sql (09/11 — chốt ca thu ngân như app quản lý POS)
-- Ca lam viec: mo ca -> thu trong ca -> CHOT CA (bang ke + xac nhan) -> nhan vien sau NHAN CA.';

    EXEC @ThucThi N'CREATE TABLE CaThuNgan (
    maCa           varchar(12)   NOT NULL PRIMARY KEY,     -- CTnnnn
    maNhanVien     varchar(12)   NOT NULL REFERENCES NhanVien(maNhanVien),  -- nhan vien MO ca
    thoiGianMo     datetime2(0)  NOT NULL,
    thoiGianChot   datetime2(0)  NULL,                      -- NULL = DANG MO
    doanhThuDichVu decimal(18,2) NULL,                      -- snapshot luc chot (dich vu cuoi luot)
    phiThuHo       decimal(18,2) NULL,                      -- snapshot luc chot (phi kham dau vao)
    trangThai      nvarchar(10)  NOT NULL DEFAULT N''DANG_MO''
                   CHECK (trangThai IN (N''DANG_MO'', N''DA_CHOT''))
);';

    EXEC @ThucThi N'PRINT N''019_ca_thu_ngan OK'';';

    EXEC @ThucThi N'IF COL_LENGTH(''dbo.PhongKham'', ''maBacSi'') IS NULL
    ALTER TABLE dbo.PhongKham ADD maBacSi varchar(12) NULL;
IF COL_LENGTH(''dbo.PhongKham'', ''maPhuTa'') IS NULL
    ALTER TABLE dbo.PhongKham ADD maPhuTa varchar(12) NULL;';

    EXEC @ThucThi N'IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = ''FK_PhongKham_BacSi'')
    ALTER TABLE dbo.PhongKham ADD CONSTRAINT FK_PhongKham_BacSi
        FOREIGN KEY (maBacSi) REFERENCES dbo.NhanVien(maNhanVien);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = ''FK_PhongKham_PhuTa'')
    ALTER TABLE dbo.PhongKham ADD CONSTRAINT FK_PhongKham_PhuTa
        FOREIGN KEY (maPhuTa) REFERENCES dbo.NhanVien(maNhanVien);';

    EXEC @ThucThi N'PRINT N''020_phan_cong_phong OK'';';

    EXEC @ThucThi N'-- Thắng: nâng cấp bổ sung, không reset hoặc ghi đè nội dung khám cũ.
-- Chạy sau sqlchung.sql + seed_gop_n15_ptud_db.sql. Chọn đúng database trước khi chạy.
-- Script giữ nguyên khóa ghép ChiDinhDichVu và ChiTietHoaDon để tương thích thu ngân.
SET XACT_ABORT ON;

IF COL_LENGTH(''dbo.PhieuKham'', ''phienBan'') IS NULL
BEGIN
    ALTER TABLE dbo.PhieuKham ADD phienBan int NOT NULL CONSTRAINT DF_PK_PhienBan DEFAULT 0,
        trieuChung nvarchar(1000) NULL, khamLamSang nvarchar(2000) NULL,
        tienSuTaiLanKham nvarchar(1000) NULL, diUngTaiLanKham nvarchar(1000) NULL,
        thuocDangDung nvarchar(1000) NULL, danDo nvarchar(2000) NULL,
        chanDoanSoBo bit NOT NULL CONSTRAINT DF_PK_SoBo DEFAULT 0;
END;
IF COL_LENGTH(''dbo.ChiDinhDichVu'', ''soLuong'') IS NULL
BEGIN
    ALTER TABLE dbo.ChiDinhDichVu ADD soLuong int NOT NULL CONSTRAINT DF_CD_SoLuong DEFAULT 1,
        donGia decimal(18,2) NULL, tenDichVu nvarchar(100) NULL, donViTinh nvarchar(20) NULL;
    -- SQL Server compiles a batch before executing ALTER ADD. Compile the checks after the columns exist.
    EXEC(N''ALTER TABLE dbo.ChiDinhDichVu ADD CONSTRAINT CK_CD_SoLuong CHECK (soLuong > 0),
        CONSTRAINT CK_CD_DonGia CHECK (donGia IS NULL OR donGia >= 0)'');
END;
IF OBJECT_ID(''dbo.GhiNhanKham'',''U'') IS NULL
BEGIN
    CREATE TABLE dbo.GhiNhanKham (
        maGhiNhan varchar(12) NOT NULL PRIMARY KEY,
        maPhieuKham varchar(12) NOT NULL REFERENCES dbo.PhieuKham(maPhieuKham),
        phamVi varchar(15) NOT NULL CHECK (phamVi IN (''THEO_RANG'',''HAM_TREN'',''HAM_DUOI'',''HAI_HAM'',''KHAC'')),
        viTriKhac nvarchar(300) NULL,
        chanDoan nvarchar(1000) NULL, noiDung nvarchar(2000) NULL, ketQua nvarchar(2000) NULL,
        trangThai varchar(20) NOT NULL CHECK (trangThai IN (''GHI_NHAN'',''CHO_THUC_HIEN'',''DANG_THUC_HIEN'',''DA_THUC_HIEN'',''CO_KET_QUA'',''HUY'')),
        maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien), thoiDiem datetime2(0) NOT NULL,
        CONSTRAINT UQ_GNK_Phieu UNIQUE (maGhiNhan,maPhieuKham)
    );
    CREATE INDEX IX_GNK_Phieu ON dbo.GhiNhanKham(maPhieuKham,thoiDiem,maGhiNhan);
    CREATE TABLE dbo.GhiNhanRang (
        maGhiNhan varchar(12) NOT NULL REFERENCES dbo.GhiNhanKham(maGhiNhan),
        soRang varchar(2) NOT NULL,
        CONSTRAINT PK_GhiNhanRang PRIMARY KEY (maGhiNhan,soRang),
        CONSTRAINT CK_GhiNhanRang_FDI CHECK (
            soRang IN (''11'',''12'',''13'',''14'',''15'',''16'',''17'',''18'',''21'',''22'',''23'',''24'',''25'',''26'',''27'',''28'',
            ''31'',''32'',''33'',''34'',''35'',''36'',''37'',''38'',''41'',''42'',''43'',''44'',''45'',''46'',''47'',''48'',
            ''51'',''52'',''53'',''54'',''55'',''61'',''62'',''63'',''64'',''65'',''71'',''72'',''73'',''74'',''75'',''81'',''82'',''83'',''84'',''85''))
    );
END;
IF OBJECT_ID(''dbo.NhatKyBenhAn'',''U'') IS NULL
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
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(''dbo.PhieuKham'') AND name=''IX_PK_BenhNhanNgay'')
    CREATE INDEX IX_PK_BenhNhanNgay ON dbo.PhieuKham(maBenhNhan,ngayKham DESC,maPhieuKham DESC);';

    EXEC @ThucThi N'PRINT N''021: giữ nguyên dữ liệu cũ; chưa suy diễn giá lịch sử, số buổi hoặc kết quả điều trị.'';';

    EXEC @ThucThi N'SET XACT_ABORT ON;

IF COL_LENGTH(''dbo.ChiTietCapThuoc'',''tenThuoc'') IS NULL
    ALTER TABLE dbo.ChiTietCapThuoc ADD tenThuoc nvarchar(100) NULL, donViTinh nvarchar(20) NULL;';

    EXEC @ThucThi N'-- Phân nhóm chỉ các dịch vụ có sẵn, đối chiếu cả mã và tên. Không sửa tên/giá/trạng thái.
SET XACT_ABORT ON;

IF COL_LENGTH(''dbo.DichVu'',''nhomDichVu'') IS NULL
    ALTER TABLE dbo.DichVu ADD nhomDichVu nvarchar(100) NOT NULL CONSTRAINT DF_DV_Nhom DEFAULT N''Chưa phân nhóm'',
        donViTinh nvarchar(20) NOT NULL CONSTRAINT DF_DV_DonVi DEFAULT N''Lần'',tuKhoa nvarchar(300) NULL;';

    EXEC @ThucThi N'UPDATE dbo.DichVu SET nhomDichVu=N''Khám và tư vấn'',donViTinh=N''Lần'',tuKhoa=N''khám'' WHERE maDichVu=''DV0001'' AND tenDichVu=N''Phí khám ban đầu'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Nha chu và vệ sinh'',donViTinh=N''Lần'',tuKhoa=N''lấy cao răng'' WHERE maDichVu=''DV0002'' AND tenDichVu=N''Cạo vôi răng'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Chữa tủy và trám'',donViTinh=N''Răng'',tuKhoa=N''trám răng composite'' WHERE maDichVu=''DV0003'' AND tenDichVu=N''Hàn răng composite'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Nhổ răng'',donViTinh=N''Răng'',tuKhoa=N''nhổ răng'' WHERE maDichVu=''DV0004'' AND tenDichVu=N''Nhổ răng thường'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Thẩm mỹ'',donViTinh=N''Lần'',tuKhoa=N''tẩy trắng'' WHERE maDichVu=''DV0005'' AND tenDichVu=N''Tẩy trắng răng'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Chụp phim'',donViTinh=N''Phim'',tuKhoa=N''panorex toàn cảnh'' WHERE maDichVu=''DV0006'' AND tenDichVu=N''Chụp phim Panorama'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Chữa tủy và trám'',donViTinh=N''Răng'',tuKhoa=N''trám răng hàn răng'' WHERE maDichVu=''DV0007'' AND tenDichVu=N''Trát răng sâu'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Chữa tủy và trám'',donViTinh=N''Răng'',tuKhoa=N''chữa tủy điều trị nội nha'' WHERE maDichVu=''DV0008'' AND tenDichVu=N''Lấy tủy răng'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Phục hình'',donViTinh=N''Răng'',tuKhoa=N''bọc răng mão răng'' WHERE maDichVu=''DV0009'' AND tenDichVu=N''Đội mão răng sứ'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Thẩm mỹ'',donViTinh=N''Gói'',tuKhoa=N''tẩy trắng'' WHERE maDichVu=''DV0012'' AND tenDichVu=N''Tẩy trắng tại nhà (kèm máng)'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Chỉnh nha'',donViTinh=N''Lần'',tuKhoa=N''niềng răng'' WHERE maDichVu=''DV0013'' AND tenDichVu=N''Chỉnh nha - tái khám niềng'' AND nhomDichVu=N''Chưa phân nhóm'';
UPDATE dbo.DichVu SET nhomDichVu=N''Chụp phim'',donViTinh=N''Phim'',tuKhoa=N''x quang tại chỗ'' WHERE maDichVu=''DV0014'' AND tenDichVu=N''Chụp phim răng vùng'' AND nhomDichVu=N''Chưa phân nhóm'';';

    EXEC @ThucThi N'-- Thắng / BS-03: kế hoạch nhiều buổi. Không tạo buổi giả từ lịch hẹn hoặc số lượt khám.
-- Sau 021, 022, 023. Chọn database đích; không CREATE/DROP database.
SET XACT_ABORT ON;

IF OBJECT_ID(''dbo.KeHoachDieuTri'',''U'') IS NULL
BEGIN
    CREATE TABLE dbo.KeHoachDieuTri (
        maKeHoach varchar(12) NOT NULL PRIMARY KEY,
        maBenhNhan varchar(12) NOT NULL REFERENCES dbo.BenhNhan(maBenhNhan),
        maBacSi varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        tenKeHoach nvarchar(200) NOT NULL, chanDoan nvarchar(1000) NULL, mucTieu nvarchar(1000) NULL,
        tuVan nvarchar(2000) NULL, lyDoThayDoi nvarchar(1000) NULL, ghiChu nvarchar(1000) NULL,
        dongY varchar(20) NOT NULL CHECK(dongY IN (''CHUA_XAC_NHAN'',''DONG_Y'',''TU_CHOI'',''TRI_HOAN'')),
        trangThai varchar(20) NOT NULL CHECK(trangThai IN (''DU_KIEN'',''DANG_THUC_HIEN'',''HOAN_THANH'',''TAM_HOAN'',''HUY'')),
        soBuoiDuKien int NULL CHECK(soBuoiDuKien > 0), phienBan int NOT NULL DEFAULT 0,
        thoiDiem datetime2(0) NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE INDEX IX_KH_BenhNhan ON dbo.KeHoachDieuTri(maBenhNhan,thoiDiem DESC);
    CREATE TABLE dbo.HangMucDieuTri (
        maHangMuc varchar(12) NOT NULL PRIMARY KEY,
        maKeHoach varchar(12) NOT NULL REFERENCES dbo.KeHoachDieuTri(maKeHoach),
        thuTu int NOT NULL CHECK(thuTu > 0),
        phamVi varchar(15) NOT NULL CHECK(phamVi IN (''THEO_RANG'',''HAM_TREN'',''HAM_DUOI'',''HAI_HAM'',''KHAC'')),
        soRang varchar(160) NULL, viTriKhac nvarchar(300) NULL,
        noiDung nvarchar(2000) NOT NULL, ghiChu nvarchar(1000) NULL,
        trangThai varchar(20) NOT NULL CHECK(trangThai IN (''DU_KIEN'',''DANG_THUC_HIEN'',''HOAN_THANH'',''TAM_HOAN'',''HUY'')),
        maDichVu varchar(6) NULL REFERENCES dbo.DichVu(maDichVu), duToan decimal(18,2) NULL CHECK(duToan >= 0),
        CONSTRAINT CK_HM_ViTri CHECK((phamVi=''THEO_RANG'' AND LEN(soRang)>0) OR (phamVi<>''THEO_RANG'' AND soRang IS NULL))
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
IF COL_LENGTH(''dbo.GhiNhanKham'',''maHangMuc'') IS NULL
    ALTER TABLE dbo.GhiNhanKham ADD maHangMuc varchar(12) NULL REFERENCES dbo.HangMucDieuTri(maHangMuc),
        ngayThucHien datetime2(0) NULL;
IF COL_LENGTH(''dbo.ChiDinhDichVu'',''maHangMuc'') IS NULL
    ALTER TABLE dbo.ChiDinhDichVu ADD maHangMuc varchar(12) NULL REFERENCES dbo.HangMucDieuTri(maHangMuc),
        maGhiNhan varchar(12) NULL REFERENCES dbo.GhiNhanKham(maGhiNhan);
IF OBJECT_ID(''dbo.PhiHangMuc'',''U'') IS NULL
    CREATE TABLE dbo.PhiHangMuc (
        maHangMuc varchar(12) NOT NULL REFERENCES dbo.HangMucDieuTri(maHangMuc),
        maDichVu varchar(6) NOT NULL, maPhieuKham varchar(12) NOT NULL,
        CONSTRAINT PK_PhiHangMuc PRIMARY KEY (maHangMuc,maDichVu),
        CONSTRAINT FK_PhiHM_ChiDinh FOREIGN KEY (maPhieuKham,maDichVu) REFERENCES dbo.ChiDinhDichVu(maPhieuKham,maDichVu)
    );';

    EXEC @ThucThi N'-- Thắng: trường toa thuốc là dữ liệu bác sĩ nhập, không tự tính liều hoặc suy diễn chỉ định.
SET XACT_ABORT ON;

ALTER TABLE dbo.ChiDinhDichVu ALTER COLUMN soRang nvarchar(160) NULL;
IF COL_LENGTH(''dbo.ChiTietCapThuoc'',''lieuMoiLan'') IS NULL
    ALTER TABLE dbo.ChiTietCapThuoc ADD hamLuongDangDung nvarchar(100) NULL,lieuMoiLan nvarchar(100) NULL,
        duongDung nvarchar(50) NULL,soLanNgay int NULL CHECK(soLanNgay>0),soNgay int NULL CHECK(soNgay>0),
        buoiDung nvarchar(100) NULL,chanDoanLienQuan nvarchar(500) NULL,ngayKe datetime2(0) NULL;
IF COL_LENGTH(''dbo.DichVu'',''phamViApDung'') IS NULL
    ALTER TABLE dbo.DichVu ADD phamViApDung varchar(20) NOT NULL DEFAULT ''LINH_HOAT''
        CHECK(phamViApDung IN (''LINH_HOAT'',''THEO_RANG'',''TOAN_CANH''));';

    EXEC @ThucThi N'-- Chỉ phân loại chính xác mã + tên đã có; không sửa đơn giá hoặc nội dung bệnh án cũ.
UPDATE dbo.DichVu SET phamViApDung=''THEO_RANG'' WHERE phamViApDung=''LINH_HOAT'' AND (
 (maDichVu=''DV0003'' AND tenDichVu=N''Hàn răng composite'') OR (maDichVu=''DV0004'' AND tenDichVu=N''Nhổ răng thường'') OR
 (maDichVu=''DV0007'' AND tenDichVu=N''Trát răng sâu'') OR (maDichVu=''DV0008'' AND tenDichVu=N''Lấy tủy răng'') OR
 (maDichVu=''DV0009'' AND tenDichVu=N''Đội mão răng sứ''));
UPDATE dbo.DichVu SET phamViApDung=''TOAN_CANH'' WHERE phamViApDung=''LINH_HOAT'' AND maDichVu=''DV0006'' AND tenDichVu=N''Chụp phim Panorama'';';

    EXEC @ThucThi N'-- Mẫu do bác sĩ chủ động lưu. Không seed toa thuốc hoặc phác đồ chuyên môn tự suy diễn.
SET XACT_ABORT ON;

IF OBJECT_ID(''dbo.MauChuyenMon'',''U'') IS NULL
    CREATE TABLE dbo.MauChuyenMon (
        maMau varchar(12) NOT NULL PRIMARY KEY,
        loai varchar(15) NOT NULL CHECK(loai IN (''KE_HOACH'',''TOA_THUOC'')),
        tenMau nvarchar(200) NOT NULL, noiDung nvarchar(max) NOT NULL,
        maNguoiLap varchar(12) NOT NULL REFERENCES dbo.NhanVien(maNhanVien),
        phienBan int NOT NULL DEFAULT 0, thoiDiem datetime2(0) NOT NULL DEFAULT SYSDATETIME()
    );';

    EXEC @ThucThi N'-- Thắng: kết quả gắn đúng ghi nhận + phiếu. Không tự tạo dữ liệu y khoa.
SET XACT_ABORT ON;

IF OBJECT_ID(''dbo.KetQuaKhaoSat'',''U'') IS NULL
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
            (tenTep IS NOT NULL AND loaiTep IN (''image/png'',''image/jpeg'',''application/pdf'') AND DATALENGTH(noiDungTep) BETWEEN 1 AND 10485760))
    );';

    EXEC @ThucThi N'-- Một dòng tính phí có thể liên kết nhiều ghi nhận răng riêng; không nhân giá theo số liên kết.
SET XACT_ABORT ON;

IF OBJECT_ID(''dbo.ChiDinhGhiNhan'',''U'') IS NULL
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
AND NOT EXISTS(SELECT 1 FROM dbo.ChiDinhGhiNhan x WHERE x.maPhieuKham=c.maPhieuKham AND x.maDichVu=c.maDichVu AND x.maGhiNhan=c.maGhiNhan);';

    EXEC @ThucThi N'-- Sau 024 và 028. Chọn database đích, dừng app cũ trước khi triển khai.
-- Chỉ bổ sung bảng; không sửa/xóa cột cũ hoặc nhật ký đã lưu.
SET XACT_ABORT ON;

IF OBJECT_ID(''dbo.HangMucDieuTri'',''U'') IS NULL
    THROW 51030, ''Missing migration 024. Stop; do not reset data.'', 1;
IF OBJECT_ID(''dbo.DuToanDichVu'',''U'') IS NULL
BEGIN
    IF EXISTS (SELECT 1 FROM dbo.HangMucDieuTri WHERE maDichVu IS NULL AND duToan > 0)
        THROW 51031, ''Unmapped legacy estimate. Review before migration.'', 1;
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
END;';

    EXEC @ThucThi N'IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0)<>26
    THROW 51032, ''Expected 26 clinic tables.'', 1;

PRINT ''PASS: 26 tables, schema compatible with application and migration 030.'';';

-- 2. Dữ liệu mẫu 033: 40 bệnh nhân.
    EXEC @ThucThi N'-- 033: dữ liệu GIẢ LẬP để kiểm thử giao diện, không dùng như hồ sơ/tư vấn y khoa.
-- Mặc định không xóa dữ liệu; reset phải bật rõ ràng và backup trước trên DB hiện tại.
SET NOCOUNT ON;
SET XACT_ABORT ON;
DECLARE @NgayDemo date=COALESCE(TRY_CONVERT(date,SESSION_CONTEXT(N''NgayDemo'')),CONVERT(date,GETDATE()));
DECLARE @Reset bit=COALESCE(TRY_CONVERT(bit,SESSION_CONTEXT(N''ChoPhepResetDemo'')),0);
IF OBJECT_ID(''dbo.DuToanDichVu'',''U'') IS NULL THROW 51040,''Missing full schema through 030.'',1;
IF EXISTS(SELECT 1 FROM dbo.BenhNhan) AND @Reset=0
BEGIN
    IF EXISTS(SELECT 1 FROM sys.extended_properties WHERE class=0 AND name=''N15_DEMO_033'')
    BEGIN PRINT ''Demo already initialized. Existing data retained; use explicit ResetDemo to restart.''; RETURN; END;
    THROW 51041,''Existing patient data: explicit reset and backup required.'',1;
END;
IF @Reset=1 AND DB_NAME() NOT LIKE ''%[_]TEST[_]%''
BEGIN
    IF DB_NAME()<>N''N15_PTUD_DB'' THROW 51042,''Reset only allowed on named clinic/demo database.'',1;
    IF COALESCE(TRY_CONVERT(bit,SESSION_CONTEXT(N''BackupDemoDaXacMinh'')),0)<>1
        THROW 51043,''Run backup and RESTORE VERIFYONLY through the preparation wrapper first.'',1;
    IF NOT EXISTS(SELECT 1 FROM msdb.dbo.backupset WHERE database_name=DB_NAME() AND type=''D''
        AND backup_finish_date>=DATEADD(hour,-2,GETDATE())) THROW 51044,''Recent full backup missing.'',1;
END;
BEGIN TRY
BEGIN TRANSACTION;
DECLARE @lock int;
EXEC @lock=sys.sp_getapplock @Resource=N''N15_PREPARE_DEMO'',@LockMode=''Exclusive'',@LockOwner=''Transaction'',@LockTimeout=0;
IF @lock<0 THROW 51045,''Another preparation is running.'',1;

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
    DELETE dbo.BoDem WHERE loaiMa IN(''BN'',''HS'',''PK'',''HD'',''GN'',''KH'',''HM'',''KQ'',''CT'') OR loaiMa LIKE ''STT-%'';
END;

-- Danh mục: chỉ chèn mã chưa có, không sửa tên/giá/mật khẩu có sẵn.
INSERT dbo.NhanVien(maNhanVien,hoTen,soDienThoai,ngaySinh,gioiTinh,cccd,chucVu,conLamViec)
SELECT s.maNhanVien,s.hoTen,s.soDienThoai,s.ngaySinh,s.gioiTinh,s.cccd,s.chucVu,s.conLamViec FROM (VALUES
(N''NV0001'', N''Hoàng Đình Huy'',   N''0901234561'', ''1999-03-12'', 0, ''079199000001'', N''LE_TAN'',  1),
(N''NV0002'', N''Huỳnh Quốc Thắng'', N''0901234562'', ''1995-07-08'', 1, ''079199500002'', N''BAC_SI'',  1),
(N''NV0003'', N''Lê Minh Châu'',      N''0901234563'', ''1994-11-25'', 1, ''079199400003'', N''BAC_SI'',  1),
(N''NV0004'', N''Phạm Thu Hà'',       N''0901234564'', ''1997-01-30'', 0, ''079199700004'', N''LE_TAN'',  1),
(N''NV0007'', N''Nguyễn Tuấn Duy'',   N''0901234567'', ''1990-12-15'', 1, ''079199000007'', N''QUAN_LY'', 1),
(N''NV0008'', N''Đặng Hải Yến'',      N''0901234568'', ''1996-06-21'', 0, NULL,           N''BAC_SI'',  0))s(maNhanVien,hoTen,soDienThoai,ngaySinh,gioiTinh,cccd,chucVu,conLamViec)
WHERE NOT EXISTS(SELECT 1 FROM dbo.NhanVien t WHERE t.maNhanVien=s.maNhanVien);

INSERT dbo.TaiKhoan(tenDangNhap,matKhau,trangThai,maNhanVien)
SELECT s.tenDangNhap,s.matKhau,s.trangThai,s.maNhanVien FROM (VALUES
(N''NV0001'',  ''8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92'', N''HOAT_DONG'', ''NV0001''),
(N''NV0002'', ''8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92'', N''HOAT_DONG'', ''NV0002''),
(N''NV0003'', ''8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92'', N''HOAT_DONG'', ''NV0003''),
(N''NV0007'', ''8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92'', N''HOAT_DONG'', ''NV0007''),
(N''NV0004'',''8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92'', N''BI_KHOA'',   ''NV0004''))s(tenDangNhap,matKhau,trangThai,maNhanVien)
WHERE NOT EXISTS(SELECT 1 FROM dbo.TaiKhoan t WHERE t.tenDangNhap=s.tenDangNhap);

INSERT dbo.Thuoc(maThuoc,tenThuoc,donViTinh)
SELECT s.maThuoc,s.tenThuoc,s.donViTinh FROM (VALUES
(''TH0001'', N''Amoxicillin 500mg'',           N''Viên''),
(''TH0002'', N''Ibuprofen 400mg'',             N''Viên''),
(''TH0003'', N''Paracetamol 500mg'',           N''Viên''),
(''TH0004'', N''Chlorhexidine súc miệng'',     N''Chai''),
(''TH0005'', N''Metronidazole 250mg'',         N''Viên''),
(''TH0006'', N''Gel chống viêm Novol'',        N''Tuýp''),
(''TH0007'', N''Vitamin C'',                   N''Viên''),
(''TH0008'', N''Nước muối sinh lý 0.9%'',      N''Chai''),
(''TH0009'', N''Xylocaine (thuốc tê)'',        N''Lọ''),
(''TH0010'', N''Bông gạc cầm máu'',            N''Hộp''))s(maThuoc,tenThuoc,donViTinh)
WHERE NOT EXISTS(SELECT 1 FROM dbo.Thuoc t WHERE t.maThuoc=s.maThuoc);

INSERT dbo.DichVu(maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,tuKhoa,phamViApDung)
SELECT s.maDichVu,s.tenDichVu,s.donGiaNiemYet,s.trangThai,s.nhomDichVu,s.donViTinh,s.tuKhoa,s.phamViApDung FROM (VALUES
(''DV0001'', N''Phí khám ban đầu'',   50000.00,           N''DANG_PHUC_VU'',N''Khám và tư vấn'',N''Lần'',NULL,''LINH_HOAT''),
(''DV0002'', N''Cạo vôi răng'',       200000.00,          N''DANG_PHUC_VU'',N''Nha chu và vệ sinh'',N''Lần'',NULL,''LINH_HOAT''),
(''DV0003'', N''Hàn răng composite'', 350000.00,          N''DANG_PHUC_VU'',N''Chữa tủy và trám'',N''Răng'',NULL,''THEO_RANG''),
(''DV0004'', N''Nhổ răng thường'',    400000.00,          N''DANG_PHUC_VU'',N''Nhổ răng'',N''Răng'',NULL,''THEO_RANG''),
(''DV0005'', N''Tẩy trắng răng'',     1500000.00,         N''DANG_PHUC_VU'',N''Thẩm mỹ'',N''Lần'',NULL,''LINH_HOAT''),
(''DV0006'', N''Chụp phim Panorama'', 100000.00,          N''DANG_PHUC_VU'',N''Chụp phim'',N''Phim'',NULL,''TOAN_CANH''),
(''DV0007'', N''Trát răng sâu'',      250000.00,          N''DANG_PHUC_VU'',N''Chữa tủy và trám'',N''Răng'',NULL,''THEO_RANG''),
(''DV0008'', N''Lấy tủy răng'',       800000.00,          N''DANG_PHUC_VU'',N''Chữa tủy và trám'',N''Răng'',NULL,''THEO_RANG''),
(''DV0009'', N''Đội mão răng sứ'',    2000000.00,         N''DANG_PHUC_VU'',N''Phục hình'',N''Răng'',NULL,''THEO_RANG''),
(''DV0010'', N''Tráng men răng'',     300000.00,          N''NGUNG_PHUC_VU'',N''Thẩm mỹ'',N''Lần'',NULL,''LINH_HOAT''),
(''DV0011'', N''Khám lưu động'',      100000.00,          N''NGUNG_PHUC_VU'',N''Khám và tư vấn'',N''Lần'',NULL,''LINH_HOAT''),
(''DV0012'', N''Tẩy trắng tại nhà (kèm máng)'', 500000.00, N''DANG_PHUC_VU'',N''Thẩm mỹ'',N''Lần'',NULL,''LINH_HOAT''),
(''DV0013'', N''Chỉnh nha - tái khám niềng'',    200000.00, N''DANG_PHUC_VU'',N''Chỉnh nha'',N''Lần'',NULL,''LINH_HOAT''),
(''DV0014'', N''Chụp phim răng vùng'',            80000.00, N''DANG_PHUC_VU'',N''Chụp phim'',N''Phim'',NULL,''LINH_HOAT''),
(''DV0015'',N''Chốt kim loại'',150000,N''DANG_PHUC_VU'',N''Cùi giả và chốt'',N''Răng'',NULL,''THEO_RANG''),
(''DV0016'',N''Chốt sợi'',500000,N''DANG_PHUC_VU'',N''Cùi giả và chốt'',N''Răng'',NULL,''THEO_RANG''))s(maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,tuKhoa,phamViApDung)
WHERE NOT EXISTS(SELECT 1 FROM dbo.DichVu t WHERE t.maDichVu=s.maDichVu);

INSERT dbo.HangHoa(maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu)
SELECT s.maHangHoa,s.tenHangHoa,s.donViTinh,s.soLuongTon,s.mucTonToiThieu FROM (VALUES
(''HH0001'',N''Găng tay y tế'',N''Hộp'',24,10),
(''HH0002'',N''Khẩu trang y tế'',N''Hộp'',15,8),
(''HH0003'',N''Bông gạc nha khoa'',N''Gói'',7,10),
(''HH0004'',N''Kim tiêm nha khoa'',N''Hộp'',12,5),
(''HH0005'',N''Vật liệu trám composite'',N''Tuýp'',4,6),
(''HH0006'',N''Thuốc tê Lidocaine'',N''Lọ'',18,8))s(maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu)
WHERE NOT EXISTS(SELECT 1 FROM dbo.HangHoa t WHERE t.maHangHoa=s.maHangHoa);

INSERT dbo.PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi,maPhuTa)
SELECT s.maPhong,s.tenPhong,s.dangNhanBenh,s.maBacSi,s.maPhuTa FROM (VALUES
(''P001'',N''Phòng khám 1'',1,''NV0002'',NULL),
(''P002'',N''Phòng khám 2'',1,''NV0003'',NULL),
(''P003'',N''Phòng khám 3'',0,''NV0002'',NULL),
(''P004'',N''Phòng khám 4'',0,''NV0003'',NULL))s(maPhong,tenPhong,dangNhanBenh,maBacSi,maPhuTa)
WHERE NOT EXISTS(SELECT 1 FROM dbo.PhongKham t WHERE t.maPhong=s.maPhong);


IF NOT EXISTS(SELECT 1 FROM dbo.PhongKham WHERE maPhong=''P001'' AND maBacSi=''NV0002'' AND dangNhanBenh=1)
 OR NOT EXISTS(SELECT 1 FROM dbo.PhongKham WHERE maPhong=''P002'' AND maBacSi=''NV0003'' AND dangNhanBenh=1)
    THROW 51046,''P001/P002 assignments differ from demo prerequisites. No changes committed.'',1;

DECLARE @BN TABLE(n int PRIMARY KEY,ma varchar(12),ten nvarchar(100),sdt varchar(10),ns date,cccd varchar(12),diUng nvarchar(500));
INSERT @BN(n,ten,sdt,ns,cccd,diUng) VALUES
(1,N''Nguyễn Minh An'',''0990000001'',''1994-02-11'',''079194000001'',N''Chưa ghi nhận dị ứng''),
(2,N''Trần Ngọc Bảo'',''0990000002'',''1988-04-22'',''079188000002'',N''Chưa ghi nhận dị ứng''),
(3,N''Lê Gia Hân'',''0990000003'',''1995-07-09'',''079195000003'',N''Chưa ghi nhận dị ứng''),
(4,N''Phạm Quốc Khánh'',''0990000004'',''2000-11-03'',''079200000004'',N''Chưa ghi nhận dị ứng''),
(5,N''Võ Thanh Mai'',''0990000005'',''1987-12-18'',''079187000005'',N''Tiền sử dị ứng cần bác sĩ kiểm tra khi kê đơn''),
(6,N''Nguyễn Thảo Vy'',''0990000006'',''1992-06-30'',''079192000006'',N''Chưa ghi nhận dị ứng''),
(7,N''Đỗ Khánh Long'',''0990000007'',''1988-01-11'',''079188000007'',N''Chưa ghi nhận dị ứng''),
(8,N''Bùi Thanh Hà'',''0990000008'',''1994-11-17'',''079194000008'',N''Chưa ghi nhận dị ứng''),
(9,N''Hoàng Gia Đức'',''0990000009'',''1990-03-15'',''079190000009'',N''Chưa ghi nhận dị ứng''),
(10,N''Phan Minh Châu'',''0990000010'',''1985-09-20'',''079185000010'',N''Chưa ghi nhận dị ứng''),
(11,N''Trần Bảo Nhi'',''0990000011'',''2018-05-06'',NULL,N''Số điện thoại liên hệ của người giám hộ''),
(12,N''Ngô Trí Hùng'',''0990000012'',''1996-06-19'',''079196000012'',N''Chưa ghi nhận dị ứng''),
(13,N''Đặng Phương Linh'',''0990000013'',''1997-08-07'',''079197000013'',N''Chưa ghi nhận dị ứng''),
(14,N''Nguyễn Hải Nam'',''0990000014'',''1989-01-25'',''079189000014'',N''Chưa ghi nhận dị ứng''),
(15,N''Lý Thu Hương'',''0990000015'',''1993-10-12'',''079193000015'',N''Chưa ghi nhận dị ứng''),
(16,N''Vũ Ngọc Ánh'',''0990000016'',''1999-02-21'',NULL,NULL),
(17,N''Nguyễn Hoàng Phúc'',''0990000017'',''1994-01-12'',NULL,NULL),
(18,N''Trần Mỹ Linh'',''0990000018'',''1996-03-24'',NULL,NULL),
(19,N''Lê Anh Tuấn'',''0990000019'',''1990-05-08'',NULL,NULL),
(20,N''Phạm Ngọc Lan'',''0990000020'',''1988-07-19'',NULL,NULL),
(21,N''Võ Minh Khang'',''0990000021'',''1997-09-03'',NULL,NULL),
(22,N''Đặng Thanh Trúc'',''0990000022'',''1995-11-15'',NULL,NULL),
(23,N''Bùi Quốc Bảo'',''0990000023'',''1987-02-21'',NULL,NULL),
(24,N''Đỗ Thảo Nguyên'',''0990000024'',''1998-04-10'',NULL,NULL),
(25,N''Huỳnh Gia Huy'',''0990000025'',''1992-06-05'',NULL,NULL),
(26,N''Phan Ngọc Hân'',''0990000026'',''1999-08-17'',NULL,NULL),
(27,N''Ngô Đức Anh'',''0990000027'',''1991-10-22'',NULL,NULL),
(28,N''Dương Khánh Vy'',''0990000028'',''1993-12-09'',NULL,NULL),
(29,N''Nguyễn Nhật Minh'',''0990000029'',''1990-01-14'',NULL,NULL),
(30,N''Trần Kim Ngân'',''0990000030'',''1994-03-16'',NULL,NULL),
(31,N''Lê Bảo Châu'',''0990000031'',''1997-05-20'',NULL,NULL),
(32,N''Phạm Minh Triết'',''0990000032'',''1989-07-23'',NULL,NULL),
(33,N''Võ Ngọc Diễm'',''0990000033'',''1996-09-11'',NULL,NULL),
(34,N''Đặng Hoàng Nam'',''0990000034'',''1991-11-04'',NULL,NULL),
(35,N''Bùi Thanh Tâm'',''0990000035'',''1998-02-13'',NULL,NULL),
(36,N''Đỗ Minh Quân'',''0990000036'',''1992-04-25'',NULL,NULL),
(37,N''Huỳnh Ngọc Mai'',''0990000037'',''1995-06-18'',NULL,NULL),
(38,N''Phan Gia Bảo'',''0990000038'',''1999-08-02'',NULL,NULL),
(39,N''Ngô Thanh Hà'',''0990000039'',''1988-10-07'',NULL,NULL),
(40,N''Dương Anh Khoa'',''0990000040'',''1993-12-28'',NULL,NULL);
UPDATE @BN SET ma=''BN''+CONVERT(char(6),CASE WHEN n IN(1,2,11,16) THEN @NgayDemo ELSE DATEADD(day,-30,@NgayDemo) END,12)+RIGHT(''0000''+CONVERT(varchar(4),n),4);
INSERT dbo.BenhNhan(maBenhNhan,hoTen,soDienThoai,cccd,ngaySinh,diaChi,tienSuDiUng)
SELECT ma,ten,sdt,cccd,ns,CASE WHEN n=16 THEN NULL ELSE N''Địa chỉ giả lập kiểm thử, Phường Đức Nhuận, Thành phố Hồ Chí Minh'' END,diUng FROM @BN;
INSERT dbo.HoSoBenhAn(maHoSo,tienSuBenhLy,ghiChuChuyenMon,maBenhNhan)
SELECT ''HS''+SUBSTRING(ma,3,10),N''Hồ sơ giả lập phục vụ kiểm thử chức năng.'',N''Không sử dụng dữ liệu này để điều trị thực tế.'',ma FROM @BN WHERE n NOT IN(1,2,11,16) AND n<29;

DECLARE @V TABLE(n int PRIMARY KEY,bn int,ngay date,phong varchar(4),bacsi varchar(12),stt int,tt nvarchar(10),lydo nvarchar(500),cd nvarchar(500),kq nvarchar(500),ma varchar(12),phi varchar(12));
INSERT @V(n,bn,ngay,phong,bacsi,stt,tt,lydo,cd,kq) VALUES
(1,5,@NgayDemo,''P001'',''NV0002'',1,N''DANG_KHAM'',N''Tiếp tục buổi điều trị theo phác đồ'',N''Theo dõi răng 36'',NULL),
(2,6,@NgayDemo,''P002'',''NV0003'',1,N''DANG_KHAM'',N''Khám và tư vấn phương án điều trị'',NULL,NULL),
(3,3,@NgayDemo,''P001'',''NV0002'',2,N''CHO_KHAM'',N''Khám răng định kỳ'',NULL,NULL),
(4,4,@NgayDemo,''P002'',''NV0003'',2,N''CHO_KHAM'',N''Đau răng khi nhai'',NULL,NULL),
(5,7,@NgayDemo,''P001'',''NV0002'',3,N''HOAN_TAT'',N''Vệ sinh răng và kiểm tra răng 16,26'',N''Cao răng và tổn thương răng 16,26'',N''Đã ghi nhận hoàn tất các dịch vụ minh họa''),
(6,8,@NgayDemo,''P002'',''NV0003'',3,N''HOAN_TAT'',N''Kiểm tra răng 46'',N''Theo dõi răng 46'',N''Đã hoàn tất điều trị minh họa''),
(7,9,@NgayDemo,''P001'',''NV0002'',4,N''HOAN_TAT'',N''Tư vấn vệ sinh răng miệng'',N''Chưa ghi nhận bất thường trong tình huống demo'',N''Đã tư vấn, không phát sinh dịch vụ cuối lượt''),
(8,12,@NgayDemo,''P002'',''NV0003'',4,N''HOAN_TAT'',N''Khảo sát hình ảnh toàn cảnh'',N''Đã khảo sát hình ảnh răng toàn cảnh'',N''Đã chụp phim và ghi nhận kết quả khảo sát minh họa''),
(9,5,DATEADD(day,-7,@NgayDemo),''P001'',''NV0002'',1,N''HOAN_TAT'',N''Khảo sát trước khi lập phác đồ răng 36'',N''Cần theo dõi răng 36'',N''Đã ghi kết quả khảo sát minh họa buổi 1''),
(10,13,DATEADD(day,-1,@NgayDemo),''P001'',''NV0002'',1,N''HOAN_TAT'',N''Khám răng định kỳ'',N''Cao răng'',N''Đã vệ sinh răng minh họa''),
(11,14,DATEADD(day,-1,@NgayDemo),''P002'',''NV0003'',1,N''HOAN_TAT'',N''Tái khám kiểm tra răng'',N''Đang theo dõi sau điều trị'',N''Đã hẹn kiểm tra lần tiếp theo''),
(12,15,DATEADD(day,-2,@NgayDemo),''P002'',''NV0003'',1,N''HOAN_TAT'',N''Tư vấn chăm sóc răng'',N''Đang theo dõi định kỳ'',N''Đã tư vấn và hẹn lần tiếp theo'');
DECLARE @i int=1;
WHILE @i<=12
BEGIN
    INSERT @V(n,bn,ngay,phong,bacsi,stt,tt,lydo,cd,kq)
    VALUES(100+@i,10,DATEADD(day,-1-@i,@NgayDemo),''P001'',''NV0002'',20,N''HOAN_TAT'',N''Hồ sơ lịch sử minh họa'',N''Theo dõi răng miệng định kỳ'',N''Nội dung lịch sử dùng kiểm tra tìm kiếm và phân trang'');
    SET @i+=1;
END;
INSERT @V(n,bn,ngay,phong,bacsi,stt,tt,lydo,cd,kq)
SELECT 201+n-17,n,@NgayDemo,CASE WHEN n%2=1 THEN ''P001'' ELSE ''P002'' END,
    CASE WHEN n%2=1 THEN ''NV0002'' ELSE ''NV0003'' END,5+(n-17)/2,N''CHO_KHAM'',
    N''Khám và tư vấn sức khỏe răng miệng'',NULL,NULL FROM @BN WHERE n BETWEEN 17 AND 28;
UPDATE @V SET ma=''PK''+CONVERT(char(6),ngay,12)+RIGHT(''0000''+CONVERT(varchar(4),n),4),
    phi=''HD''+CONVERT(char(6),ngay,12)+RIGHT(''0000''+CONVERT(varchar(4),n),4);
DECLARE @giaPhi decimal(18,2)=(SELECT donGiaNiemYet FROM dbo.DichVu WHERE maDichVu=''DV0001'');
IF @giaPhi IS NULL OR @giaPhi<=0 THROW 51047,''Missing valid consultation fee.'',1;
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien)
SELECT v.phi,DATEADD(hour,7,CAST(v.ngay AS datetime2(0))),N''TIEN_MAT'',1,@giaPhi,b.ma,''NV0001'' FROM @V v JOIN @BN b ON b.n=v.bn;
INSERT dbo.ChiTietHoaDon(maHoaDon,maDichVu,soLuong,donGia,thanhTien) SELECT phi,''DV0001'',1,@giaPhi,@giaPhi FROM @V;
DECLARE @phiChuaDung varchar(12)=''HD''+CONVERT(char(6),@NgayDemo,12)+''3000'';
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien)
SELECT @phiChuaDung,DATEADD(hour,8,CAST(@NgayDemo AS datetime2(0))),N''CHUYEN_KHOAN'',1,@giaPhi,ma,''NV0001'' FROM @BN WHERE n=2;
INSERT dbo.ChiTietHoaDon VALUES(@phiChuaDung,''DV0001'',1,@giaPhi,@giaPhi);
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien)
SELECT ''HD''+CONVERT(char(6),@NgayDemo,12)+CONVERT(varchar(4),3000+n),
    DATEADD(hour,8,CAST(@NgayDemo AS datetime2(0))),N''TIEN_MAT'',1,@giaPhi,ma,''NV0001''
FROM @BN WHERE n BETWEEN 29 AND 34;
INSERT dbo.ChiTietHoaDon(maHoaDon,maDichVu,soLuong,donGia,thanhTien)
SELECT ''HD''+CONVERT(char(6),@NgayDemo,12)+CONVERT(varchar(4),3000+n),''DV0001'',1,@giaPhi,@giaPhi
FROM @BN WHERE n BETWEEN 29 AND 34;
INSERT dbo.PhieuKham(maPhieuKham,ngayKham,soThuTu,lyDoKham,chanDoan,ketQuaDieuTri,trangThai,maBenhNhan,maNhanVien,maPhong,maHoSo,maHoaDonPhiKham,ngayHenTiep,danDo)
SELECT v.ma,v.ngay,v.stt,v.lydo,v.cd,v.kq,v.tt,b.ma,v.bacsi,v.phong,''HS''+SUBSTRING(b.ma,3,10),v.phi,
    CASE WHEN v.n=9 OR v.n=11 THEN @NgayDemo WHEN v.n=12 THEN DATEADD(day,7,@NgayDemo) ELSE NULL END,
    CASE WHEN v.tt=N''HOAN_TAT'' THEN N''Lời dặn giả lập phục vụ kiểm thử.'' END FROM @V v JOIN @BN b ON b.n=v.bn;

DECLARE @KH1 varchar(12)=''KH''+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+''0001'',
    @KH2 varchar(12)=''KH''+CONVERT(char(6),@NgayDemo,12)+''0002'',
    @KH3 varchar(12)=''KH''+CONVERT(char(6),@NgayDemo,12)+''0003'',
    @KH4 varchar(12)=''KH''+CONVERT(char(6),DATEADD(day,-2,@NgayDemo),12)+''0004'';
INSERT dbo.KeHoachDieuTri(maKeHoach,maBenhNhan,maBacSi,tenKeHoach,chanDoan,mucTieu,tuVan,dongY,trangThai,soBuoiDuKien,thoiDiem) VALUES
(@KH1,(SELECT ma FROM @BN WHERE n=5),''NV0002'',N''Theo dõi điều trị răng 36 qua ba buổi'',N''Theo dõi răng 36'',N''Ghi nhận tiến độ theo từng lượt khám'',N''Phác đồ giả lập để kiểm thử phần mềm'',''DONG_Y'',''DANG_THUC_HIEN'',3,DATEADD(hour,8,CAST(DATEADD(day,-7,@NgayDemo) AS datetime2(0)))),
(@KH2,(SELECT ma FROM @BN WHERE n=6),''NV0003'',N''Phương án chăm sóc răng đã thống nhất'',N''Theo dõi răng 16'',N''Điều trị theo phương án đã trao đổi'',N''Bệnh nhân đồng ý phương án dự kiến'',''DONG_Y'',''DU_KIEN'',2,DATEADD(hour,8,CAST(@NgayDemo AS datetime2(0)))),
(@KH3,(SELECT ma FROM @BN WHERE n=6),''NV0003'',N''Phương án cũ đã hủy'',N''Phương án không tiếp tục'',N''Giữ lịch sử phương án'',N''Hủy theo tình huống kiểm thử'',''TU_CHOI'',''HUY'',1,DATEADD(hour,7,CAST(@NgayDemo AS datetime2(0)))),
(@KH4,(SELECT ma FROM @BN WHERE n=10),''NV0002'',N''Chăm sóc răng định kỳ đã hoàn thành'',N''Theo dõi định kỳ'',N''Hoàn thành hạng mục minh họa'',N''Dùng kiểm tra lịch sử phác đồ'',''DONG_Y'',''HOAN_THANH'',1,DATEADD(hour,8,CAST(DATEADD(day,-2,@NgayDemo) AS datetime2(0))));
DECLARE @HM TABLE(n int PRIMARY KEY,ma varchar(12),kh varchar(12),thuTu int,noidung nvarchar(2000),tt varchar(20),rang varchar(160),pv varchar(15));
INSERT @HM VALUES
(1,''HM''+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+''0001'',@KH1,1,N''Khảo sát và ghi nhận tình trạng răng 36'',''HOAN_THANH'',''36'',''THEO_RANG''),
(2,''HM''+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+''0002'',@KH1,2,N''Thực hiện nội dung điều trị răng 36 theo buổi'',''DU_KIEN'',''36'',''THEO_RANG''),
(3,''HM''+CONVERT(char(6),DATEADD(day,-7,@NgayDemo),12)+''0003'',@KH1,3,N''Kiểm tra và phục hồi răng 36'',''DU_KIEN'',''36'',''THEO_RANG''),
(4,''HM''+CONVERT(char(6),@NgayDemo,12)+''0004'',@KH2,1,N''Khảo sát và xử lý răng 16 sau khi xác nhận'',''DU_KIEN'',''16'',''THEO_RANG''),
(5,''HM''+CONVERT(char(6),@NgayDemo,12)+''0005'',@KH3,1,N''Phương án chăm sóc không tiếp tục'',''HUY'',NULL,''KHAC''),
(6,''HM''+CONVERT(char(6),DATEADD(day,-2,@NgayDemo),12)+''0006'',@KH4,1,N''Vệ sinh răng định kỳ'',''HOAN_THANH'',NULL,''KHAC'');
INSERT dbo.HangMucDieuTri(maHangMuc,maKeHoach,thuTu,phamVi,soRang,viTriKhac,noiDung,trangThai)
SELECT ma,kh,thuTu,pv,rang,CASE WHEN pv=''KHAC'' THEN N''Khám chung'' END,noidung,tt FROM @HM;
INSERT dbo.DuToanDichVu(maHangMuc,maDichVu,soLuong,donGia,donViTinh)
SELECT h.ma,d.maDichVu,x.sl,d.donGiaNiemYet,d.donViTinh FROM (VALUES(1,''DV0014'',1),(2,''DV0008'',1),(2,''DV0014'',1),(3,''DV0009'',1),(4,''DV0003'',1),(4,''DV0014'',1),(5,''DV0002'',1),(6,''DV0002'',1))x(hm,dv,sl)
JOIN @HM h ON h.n=x.hm JOIN dbo.DichVu d ON d.maDichVu=x.dv;

DECLARE @GN TABLE(n int PRIMARY KEY,ma varchar(12),phieu varchar(12),ngay date);
INSERT @GN SELECT n,''GN''+CONVERT(char(6),ngay,12)+RIGHT(''0000''+CONVERT(varchar(4),n),4),ma,ngay FROM @V WHERE tt=N''HOAN_TAT'' OR n=1;
INSERT dbo.GhiNhanKham(maGhiNhan,maPhieuKham,phamVi,viTriKhac,chanDoan,noiDung,ketQua,trangThai,maNhanVien,thoiDiem,maHangMuc,ngayThucHien)
SELECT g.ma,v.ma,CASE WHEN v.n IN(1,5,6,9) THEN ''THEO_RANG'' ELSE ''KHAC'' END,
CASE WHEN v.n NOT IN(1,5,6,9) THEN N''Khám chung / khảo sát toàn cảnh'' END,v.cd,v.lydo,
CASE WHEN v.n=1 THEN NULL ELSE v.kq END,
CASE WHEN v.n=1 THEN ''GHI_NHAN'' ELSE ''DA_THUC_HIEN'' END,
v.bacsi,DATEADD(hour,9,CAST(v.ngay AS datetime2(0))),
CASE WHEN v.n=1 THEN (SELECT ma FROM @HM WHERE n=2) WHEN v.n=9 THEN (SELECT ma FROM @HM WHERE n=1) WHEN v.n=101 THEN (SELECT ma FROM @HM WHERE n=6) END,
CASE WHEN v.n<>1 THEN DATEADD(hour,9,CAST(v.ngay AS datetime2(0))) END FROM @GN g JOIN @V v ON g.n=v.n;
INSERT dbo.GhiNhanRang SELECT g.ma,x.rang FROM (VALUES(1,''36''),(5,''16''),(5,''26''),(6,''46''),(9,''36''))x(n,rang) JOIN @GN g ON g.n=x.n;
DECLARE @DV TABLE(n int,dv varchar(6),sl int,rang nvarchar(160));
INSERT @DV VALUES(5,''DV0002'',1,NULL),(5,''DV0003'',2,N''16,26''),(6,''DV0008'',1,N''46''),(8,''DV0006'',1,NULL),(9,''DV0014'',1,N''36''),(10,''DV0002'',1,NULL);
INSERT @DV SELECT n,''DV0002'',1,NULL FROM @V WHERE n BETWEEN 101 AND 112;
INSERT dbo.ChiDinhDichVu(maPhieuKham,maDichVu,soRang,soLuong,donGia,tenDichVu,donViTinh,maHangMuc,maGhiNhan)
SELECT v.ma,d.maDichVu,x.rang,x.sl,d.donGiaNiemYet,d.tenDichVu,d.donViTinh,
CASE WHEN x.n=9 THEN (SELECT ma FROM @HM WHERE n=1) WHEN x.n=101 THEN (SELECT ma FROM @HM WHERE n=6) END,g.ma
FROM @DV x JOIN @V v ON v.n=x.n JOIN dbo.DichVu d ON d.maDichVu=x.dv JOIN @GN g ON g.n=x.n;
INSERT dbo.ChiDinhGhiNhan SELECT maPhieuKham,maDichVu,maGhiNhan FROM dbo.ChiDinhDichVu WHERE maGhiNhan IS NOT NULL;
INSERT dbo.PhiHangMuc SELECT maHangMuc,maDichVu,maPhieuKham FROM dbo.ChiDinhDichVu WHERE maHangMuc IS NOT NULL;

-- 5 và 8 chờ thanh toán; các dòng còn lại có hóa đơn đủ chi tiết/snapshot.
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,daThanhToan,tienKhachDua,maBenhNhan,maNhanVien,maPhieuKham)
SELECT ''HD''+CONVERT(char(6),v.ngay,12)+RIGHT(''0000''+CONVERT(varchar(4),2000+v.n),4),DATEADD(hour,10,CAST(v.ngay AS datetime2(0))),
CASE WHEN v.n%2=0 THEN N''CHUYEN_KHOAN'' ELSE N''TIEN_MAT'' END,1,SUM(c.soLuong*c.donGia),b.ma,''NV0001'',v.ma
FROM @V v JOIN @BN b ON b.n=v.bn JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=v.ma
WHERE v.n NOT IN(5,8) GROUP BY v.n,v.ngay,v.ma,b.ma;
INSERT dbo.ChiTietHoaDon(maHoaDon,maDichVu,soLuong,donGia,thanhTien)
SELECT h.maHoaDon,c.maDichVu,c.soLuong,c.donGia,c.soLuong*c.donGia FROM dbo.HoaDon h JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=h.maPhieuKham;

-- Kết quả minh họa có tệp PNG hợp lệ, dùng test mở/tải tệp, không phải ảnh y khoa.
DECLARE @png varbinary(max)=0x89504E470D0A1A0A0000000D49484452000000010000000108060000001F15C4890000000D49444154789C63506878F01F0004C40280734D33980000000049454E44AE426082;
INSERT dbo.KetQuaKhaoSat(maKetQua,maGhiNhan,maPhieuKham,maNguoiGhi,ngayThucHien,thoiDiemGhi,nhanXet,tenTep,loaiTep,noiDungTep,dauVanTay)
SELECT ''KQ''+CONVERT(char(6),g.ngay,12)+''0001'',g.ma,g.phieu,''NV0002'',DATEADD(hour,9,CAST(g.ngay AS datetime2(0))),DATEADD(hour,9,CAST(g.ngay AS datetime2(0))),
N''Tệp kiểm thử định dạng; không phải kết quả chẩn đoán.'',N''anh_kiem_thu_dinh_dang.png'',''image/png'',@png,CONVERT(varchar(64),HASHBYTES(''SHA2_256'',@png),2) FROM @GN g WHERE n=101;

-- Toa mẫu chỉ kiểm hiển thị trường dữ liệu; liều thực tế do bác sĩ nhập khi thao tác.
INSERT dbo.ChiTietCapThuoc(maPhieuKham,maThuoc,soLuong,ghiChuCapThuoc,tenThuoc,donViTinh,chanDoanLienQuan,ngayKe)
SELECT v.ma,t.maThuoc,1,N''Dữ liệu giả lập kiểm thử; không dùng làm hướng dẫn điều trị.'',t.tenThuoc,t.donViTinh,N''Kiểm tra hiển thị toa cũ'',DATEADD(hour,9,CAST(v.ngay AS datetime2(0))) FROM @V v CROSS JOIN dbo.Thuoc t WHERE v.n=6 AND t.maThuoc=''TH0008'';

INSERT dbo.NhatKyBenhAn(maPhieuKham,maNhanVien,thoiDiem,thaoTac,noiDung)
SELECT v.ma,v.bacsi,DATEADD(minute,550+v.n%10,CAST(v.ngay AS datetime2(0))),N''HOAN_TAT'',
    CONVERT(nvarchar(max),(SELECT p.maPhieuKham,p.trangThai,p.chanDoan,p.ketQuaDieuTri
        FROM dbo.PhieuKham p WHERE p.maPhieuKham=v.ma FOR XML PATH(''phieu''),TYPE))
FROM @V v WHERE v.tt=N''HOAN_TAT'';

DECLARE @mo datetime2(0)=DATEADD(hour,6,CAST(DATEADD(day,-1,@NgayDemo) AS datetime2(0))),@chot datetime2(0)=DATEADD(hour,18,CAST(DATEADD(day,-1,@NgayDemo) AS datetime2(0)));
INSERT dbo.CaThuNgan(maCa,maNhanVien,thoiGianMo,thoiGianChot,doanhThuDichVu,phiThuHo,trangThai)
SELECT ''CT''+CONVERT(char(6),DATEADD(day,-1,@NgayDemo),12)+''0001'',''NV0001'',@mo,@chot,
COALESCE(SUM(CASE WHEN h.maPhieuKham IS NOT NULL THEN c.thanhTien ELSE 0 END),0),
COALESCE(SUM(CASE WHEN h.maPhieuKham IS NULL THEN c.thanhTien ELSE 0 END),0),N''DA_CHOT''
FROM dbo.HoaDon h JOIN dbo.ChiTietHoaDon c ON c.maHoaDon=h.maHoaDon WHERE h.ngayThu BETWEEN @mo AND @chot;

-- Đồng bộ theo mã CÓ SẴN sau nạp fixture, không dùng MAX+1 để cấp mã nghiệp vụ.
DECLARE @Ma TABLE(loai varchar(10),ma varchar(12));
INSERT @Ma SELECT ''BN'',maBenhNhan FROM dbo.BenhNhan UNION ALL SELECT ''HS'',maHoSo FROM dbo.HoSoBenhAn UNION ALL SELECT ''PK'',maPhieuKham FROM dbo.PhieuKham
UNION ALL SELECT ''HD'',maHoaDon FROM dbo.HoaDon UNION ALL SELECT ''GN'',maGhiNhan FROM dbo.GhiNhanKham UNION ALL SELECT ''KH'',maKeHoach FROM dbo.KeHoachDieuTri
UNION ALL SELECT ''HM'',maHangMuc FROM dbo.HangMucDieuTri UNION ALL SELECT ''KQ'',maKetQua FROM dbo.KetQuaKhaoSat UNION ALL SELECT ''CT'',maCa FROM dbo.CaThuNgan;
INSERT dbo.BoDem(loaiMa,ngay,giaTri) SELECT loai,CONVERT(date,SUBSTRING(ma,3,6),12),MAX(CONVERT(int,RIGHT(ma,4))) FROM @Ma GROUP BY loai,SUBSTRING(ma,3,6);
INSERT dbo.BoDem(loaiMa,ngay,giaTri) SELECT ''STT-''+maPhong,ngayKham,MAX(soThuTu) FROM dbo.PhieuKham GROUP BY maPhong,ngayKham;
DECLARE @Static TABLE(loai varchar(10),n int);
INSERT @Static SELECT ''NV'',MAX(TRY_CONVERT(int,SUBSTRING(maNhanVien,3,10))) FROM dbo.NhanVien UNION ALL
SELECT ''DV'',MAX(TRY_CONVERT(int,SUBSTRING(maDichVu,3,10))) FROM dbo.DichVu UNION ALL
SELECT ''TH'',MAX(TRY_CONVERT(int,SUBSTRING(maThuoc,3,10))) FROM dbo.Thuoc UNION ALL
SELECT ''HH'',MAX(TRY_CONVERT(int,SUBSTRING(maHangHoa,3,10))) FROM dbo.HangHoa;
UPDATE b SET giaTri=CASE WHEN b.giaTri<s.n THEN s.n ELSE b.giaTri END FROM dbo.BoDem b JOIN @Static s ON s.loai=b.loaiMa WHERE b.ngay=''19700101'';
INSERT dbo.BoDem SELECT s.loai,''19700101'',s.n FROM @Static s WHERE NOT EXISTS(SELECT 1 FROM dbo.BoDem b WHERE b.loaiMa=s.loai AND b.ngay=''19700101'');
DECLARE @stamp nvarchar(100)=CONVERT(nvarchar(10),@NgayDemo,23)+N'' | DEMO SACH 033'';
IF EXISTS(SELECT 1 FROM sys.extended_properties WHERE class=0 AND name=''N15_DEMO_033'')
 EXEC sys.sp_updateextendedproperty @name=N''N15_DEMO_033'',@value=@stamp;
ELSE EXEC sys.sp_addextendedproperty @name=N''N15_DEMO_033'',@value=@stamp;
IF (SELECT COUNT(*) FROM dbo.BenhNhan)<>40 OR (SELECT COUNT(*) FROM dbo.PhieuKham)<>36 THROW 51048,''Demo fixture count mismatch.'',1;
IF EXISTS(SELECT maPhong FROM dbo.PhieuKham WHERE trangThai=''DANG_KHAM'' GROUP BY maPhong HAVING COUNT(*)>1)
    THROW 51049,''More than one ongoing patient in a room.'',1;
IF EXISTS(SELECT maNhanVien FROM dbo.PhieuKham WHERE trangThai=''DANG_KHAM'' GROUP BY maNhanVien HAVING COUNT(*)>1)
    THROW 51050,''More than one ongoing patient per doctor.'',1;
COMMIT TRANSACTION;
PRINT ''PASS: clean demo dataset initialized; personal accounts and existing catalogs preserved.'';
SELECT @NgayDemo AS ngay_demo,40 AS benh_nhan,36 AS luot_kham,4 AS phac_do;
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
';

-- 3. Từ khóa tìm danh mục 032.
    EXEC @ThucThi N'-- Bổ sung từ đồng nghĩa khi cài danh mục MỚI bằng wrapper demo.
-- Không đổi danh mục đang dùng; không sửa migration 023/seed 031 đã chạy.
IF COALESCE(TRY_CONVERT(bit,SESSION_CONTEXT(N''DanhMucMoi'')),0)=1
BEGIN
    UPDATE d SET tuKhoa=s.tuKhoa,donViTinh=s.donViTinh FROM dbo.DichVu d JOIN (VALUES
    (''DV0001'',N''Phí khám ban đầu'',N''khám'',N''Lần''),
    (''DV0002'',N''Cạo vôi răng'',N''lấy cao răng'',N''Lần''),
    (''DV0003'',N''Hàn răng composite'',N''trám răng composite'',N''Răng''),
    (''DV0004'',N''Nhổ răng thường'',N''nhổ răng'',N''Răng''),
    (''DV0005'',N''Tẩy trắng răng'',N''tẩy trắng'',N''Lần''),
    (''DV0006'',N''Chụp phim Panorama'',N''panorex toàn cảnh'',N''Phim''),
    (''DV0007'',N''Trát răng sâu'',N''trám răng hàn răng'',N''Răng''),
    (''DV0008'',N''Lấy tủy răng'',N''chữa tủy điều trị nội nha'',N''Răng''),
    (''DV0009'',N''Đội mão răng sứ'',N''bọc răng mão răng'',N''Răng''),
    (''DV0012'',N''Tẩy trắng tại nhà (kèm máng)'',N''tẩy trắng'',N''Gói''),
    (''DV0013'',N''Chỉnh nha - tái khám niềng'',N''niềng răng'',N''Lần''),
    (''DV0014'',N''Chụp phim răng vùng'',N''x quang tại chỗ'',N''Phim''),
    (''DV0015'',N''Chốt kim loại'',N''cùi giả chốt kim loại'',N''Răng''),
    (''DV0016'',N''Chốt sợi'',N''cùi giả chốt sợi fiber'',N''Răng'')
    )s(ma,ten,tuKhoa,donViTinh) ON d.maDichVu=s.ma AND d.tenDichVu=s.ten
    WHERE d.tuKhoa IS NULL;
END;
';

-- 4. Kiểm tra 30 nhóm ràng buộc trước khi lưu.
    EXEC @ThucThi N'-- Read-only checks for the EXACT initial 033 fixture, before manual testing.
SET NOCOUNT ON;
DECLARE @d date=COALESCE(TRY_CONVERT(date,SESSION_CONTEXT(N''NgayDemo'')),CONVERT(date,GETDATE()));
IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0)<>26 THROW 51100,''Expected 26 tables.'',1;
IF (SELECT COUNT(*) FROM dbo.BenhNhan)<>40 OR (SELECT COUNT(*) FROM dbo.PhieuKham)<>36 THROW 51101,''Patient/visit counts differ.'',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d)<>20
 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d AND trangThai=''DANG_KHAM'')<>2
 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d AND trangThai=''CHO_KHAM'')<>14
 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayKham=@d AND trangThai=''HOAN_TAT'')<>4 THROW 51102,''Today states differ.'',1;
IF EXISTS(SELECT 1 FROM sys.foreign_keys WHERE is_disabled=1 OR is_not_trusted=1)
 OR EXISTS(SELECT 1 FROM sys.check_constraints WHERE is_disabled=1 OR is_not_trusted=1) THROW 51103,''Untrusted/disabled constraint.'',1;
IF EXISTS(SELECT 1 FROM dbo.ChiTietHoaDon WHERE thanhTien<>soLuong*donGia OR soLuong<=0 OR donGia<=0) THROW 51104,''Invalid invoice line amount.'',1;
IF EXISTS(SELECT 1 FROM dbo.HoaDon h LEFT JOIN dbo.ChiTietHoaDon c ON c.maHoaDon=h.maHoaDon
 GROUP BY h.maHoaDon,h.tienKhachDua HAVING COUNT(c.maDichVu)=0 OR h.tienKhachDua<SUM(c.thanhTien)) THROW 51105,''Missing lines/underpaid invoice.'',1;
IF EXISTS(SELECT 1 FROM dbo.PhieuKham p LEFT JOIN dbo.HoaDon h ON h.maHoaDon=p.maHoaDonPhiKham
 WHERE h.maHoaDon IS NULL OR h.maBenhNhan<>p.maBenhNhan OR h.daThanhToan<>1 OR h.maPhieuKham IS NOT NULL) THROW 51106,''Invalid consultation fee link.'',1;
IF EXISTS(SELECT maHoaDonPhiKham FROM dbo.PhieuKham GROUP BY maHoaDonPhiKham HAVING COUNT(*)>1) THROW 51107,''Reused consultation fee.'',1;
IF EXISTS(SELECT 1 FROM dbo.HoaDon h JOIN dbo.PhieuKham p ON p.maPhieuKham=h.maPhieuKham WHERE p.maBenhNhan<>h.maBenhNhan OR p.trangThai<>''HOAN_TAT'') THROW 51108,''Wrong final invoice visit.'',1;
IF EXISTS(SELECT h.maHoaDon,c.maDichVu FROM dbo.HoaDon h JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=h.maPhieuKham
 LEFT JOIN dbo.ChiTietHoaDon t ON t.maHoaDon=h.maHoaDon AND t.maDichVu=c.maDichVu
 WHERE t.maDichVu IS NULL OR t.soLuong<>c.soLuong OR t.donGia<>c.donGia) THROW 51109,''Final invoice differs from service snapshot.'',1;
IF EXISTS(SELECT 1 FROM dbo.ChiDinhDichVu c LEFT JOIN dbo.ChiDinhGhiNhan l ON l.maPhieuKham=c.maPhieuKham AND l.maDichVu=c.maDichVu AND l.maGhiNhan=c.maGhiNhan
 WHERE l.maGhiNhan IS NULL) THROW 51110,''Missing clinical/service link.'',1;
IF EXISTS(SELECT 1 FROM dbo.GhiNhanKham g JOIN dbo.HangMucDieuTri h ON h.maHangMuc=g.maHangMuc
 JOIN dbo.KeHoachDieuTri k ON k.maKeHoach=h.maKeHoach JOIN dbo.PhieuKham p ON p.maPhieuKham=g.maPhieuKham
 WHERE k.maBenhNhan<>p.maBenhNhan OR k.maBacSi<>p.maNhanVien) THROW 51111,''Plan linked to wrong patient/doctor.'',1;
IF (SELECT COUNT(*) FROM dbo.KeHoachDieuTri)<>4 OR (SELECT COUNT(*) FROM dbo.HangMucDieuTri)<>6
 OR (SELECT COUNT(*) FROM dbo.DuToanDichVu)<>8 THROW 51112,''Plan fixture counts differ.'',1;
IF EXISTS(SELECT 1 FROM dbo.GhiNhanKham g WHERE g.phamVi=''THEO_RANG'' AND NOT EXISTS(SELECT 1 FROM dbo.GhiNhanRang r WHERE r.maGhiNhan=g.maGhiNhan)) THROW 51113,''Missing selected tooth.'',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham p JOIN dbo.BenhNhan b ON b.maBenhNhan=p.maBenhNhan WHERE b.soDienThoai=''0990000010'' AND p.trangThai=''HOAN_TAT'')<>12 THROW 51114,''History pagination fixture missing.'',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayHenTiep=@d)<>2 OR (SELECT COUNT(*) FROM dbo.PhieuKham WHERE ngayHenTiep=DATEADD(day,7,@d))<>1 THROW 51115,''Appointment dates differ.'',1;
IF (SELECT COUNT(*) FROM dbo.KetQuaKhaoSat)<>1 OR EXISTS(SELECT 1 FROM dbo.KetQuaKhaoSat
 WHERE SUBSTRING(noiDungTep,1,8)<>0x89504E470D0A1A0A OR dauVanTay<>CONVERT(varchar(64),HASHBYTES(''SHA2_256'',noiDungTep),2)) THROW 51116,''Attachment signature/hash mismatch.'',1;
IF EXISTS(SELECT 1 FROM dbo.CaThuNgan WHERE trangThai<>''DA_CHOT'') OR (SELECT COUNT(*) FROM dbo.CaThuNgan)<>1 THROW 51117,''Unexpected open cashier shift.'',1;
IF EXISTS(SELECT 1 FROM dbo.CaThuNgan ca OUTER APPLY (SELECT SUM(CASE WHEN h.maPhieuKham IS NULL THEN c.thanhTien ELSE 0 END) phi,
 SUM(CASE WHEN h.maPhieuKham IS NOT NULL THEN c.thanhTien ELSE 0 END) dv FROM dbo.HoaDon h JOIN dbo.ChiTietHoaDon c ON c.maHoaDon=h.maHoaDon
 WHERE h.ngayThu BETWEEN ca.thoiGianMo AND ca.thoiGianChot AND h.maNhanVien=ca.maNhanVien) s
 WHERE ca.phiThuHo<>s.phi OR ca.doanhThuDichVu<>s.dv) THROW 51118,''Closed shift totals differ.'',1;
DECLARE @codes TABLE(loai varchar(10),ma varchar(12));
INSERT @codes SELECT ''BN'',maBenhNhan FROM dbo.BenhNhan UNION ALL SELECT ''HS'',maHoSo FROM dbo.HoSoBenhAn
 UNION ALL SELECT ''PK'',maPhieuKham FROM dbo.PhieuKham UNION ALL SELECT ''HD'',maHoaDon FROM dbo.HoaDon
 UNION ALL SELECT ''GN'',maGhiNhan FROM dbo.GhiNhanKham UNION ALL SELECT ''KH'',maKeHoach FROM dbo.KeHoachDieuTri
 UNION ALL SELECT ''HM'',maHangMuc FROM dbo.HangMucDieuTri UNION ALL SELECT ''KQ'',maKetQua FROM dbo.KetQuaKhaoSat UNION ALL SELECT ''CT'',maCa FROM dbo.CaThuNgan;
IF EXISTS(SELECT 1 FROM @codes c LEFT JOIN dbo.BoDem b ON b.loaiMa=c.loai AND b.ngay=CONVERT(date,SUBSTRING(c.ma,3,6),12)
 WHERE b.giaTri IS NULL OR b.giaTri<CONVERT(int,RIGHT(c.ma,4))) THROW 51119,''Identifier counter too low.'',1;
IF EXISTS(SELECT 1 FROM dbo.PhieuKham p LEFT JOIN dbo.BoDem b ON b.loaiMa=''STT-''+p.maPhong AND b.ngay=p.ngayKham WHERE b.giaTri IS NULL OR b.giaTri<p.soThuTu) THROW 51120,''Queue counter too low.'',1;
IF EXISTS(SELECT 1 FROM dbo.KeHoachDieuTri WHERE tenKeHoach LIKE ''%fsfs%'' OR tenKeHoach LIKE ''%gdfg%'' OR tenKeHoach LIKE ''%dbajd%'')
 OR EXISTS(SELECT 1 FROM dbo.HangMucDieuTri WHERE noiDung LIKE ''%fsfs%'' OR noiDung LIKE ''%dsgsg%'') THROW 51121,''Old junk data remains.'',1;
IF (SELECT COUNT(*) FROM dbo.PhieuKham p WHERE p.trangThai=''HOAN_TAT'' AND EXISTS(SELECT 1 FROM dbo.ChiDinhDichVu c WHERE c.maPhieuKham=p.maPhieuKham)
 AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maPhieuKham=p.maPhieuKham AND h.daThanhToan=1))<>2 THROW 51122,''Expected two unpaid service visits.'',1;
IF EXISTS(SELECT maPhong FROM dbo.PhieuKham WHERE trangThai=''DANG_KHAM'' GROUP BY maPhong HAVING COUNT(*)>1)
 OR EXISTS(SELECT maNhanVien FROM dbo.PhieuKham WHERE trangThai=''DANG_KHAM'' GROUP BY maNhanVien HAVING COUNT(*)>1) THROW 51123,''Duplicate ongoing room/doctor.'',1;
IF EXISTS(SELECT 1 FROM dbo.GhiNhanKham WHERE trangThai NOT IN (''GHI_NHAN'',''DA_THUC_HIEN''))
 OR EXISTS(SELECT 1 FROM dbo.KeHoachDieuTri WHERE dongY NOT IN (''DONG_Y'',''TU_CHOI'')) THROW 51124,''Obsolete demo choices.'',1;
IF EXISTS(SELECT 1 FROM dbo.ChiDinhDichVu c JOIN dbo.PhieuKham p ON p.maPhieuKham=c.maPhieuKham
 JOIN dbo.GhiNhanKham g ON g.maGhiNhan=c.maGhiNhan WHERE p.trangThai=''HOAN_TAT'' AND g.trangThai<>''DA_THUC_HIEN'') THROW 51125,''Completed visit has unfinished billed service.'',1;
IF EXISTS(SELECT 1 FROM dbo.PhieuKham p WHERE p.trangThai=''HOAN_TAT'' AND NOT EXISTS(
 SELECT 1 FROM dbo.NhatKyBenhAn n WHERE n.maPhieuKham=p.maPhieuKham AND n.thaoTac=''HOAN_TAT'')) THROW 51126,''Missing completion time.'',1;
IF EXISTS(SELECT 1 FROM dbo.NhatKyBenhAn n JOIN dbo.PhieuKham p ON p.maPhieuKham=n.maPhieuKham
 WHERE n.thaoTac=''HOAN_TAT'' AND (p.trangThai<>''HOAN_TAT'' OR CONVERT(date,n.thoiDiem)<>p.ngayKham)) THROW 51127,''Invalid completion log.'',1;
IF (SELECT COUNT(*) FROM dbo.BenhNhan b WHERE NOT EXISTS(SELECT 1 FROM dbo.PhieuKham p WHERE p.maBenhNhan=b.maBenhNhan)
 AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maBenhNhan=b.maBenhNhan))<>9 THROW 51128,''Expected nine unused patients without payment.'',1;
IF (SELECT COUNT(*) FROM dbo.HoaDon h WHERE h.maPhieuKham IS NULL AND h.daThanhToan=1
 AND NOT EXISTS(SELECT 1 FROM dbo.PhieuKham p WHERE p.maHoaDonPhiKham=h.maHoaDon))<>7 THROW 51129,''Expected seven unused consultation payments.'',1;
PRINT ''PASS: 30 clean-fixture integrity groups (tables, states, FKs, money, links, plans, appointments, attachment, shifts, counters).'';
SELECT b.hoTen,SUM(c.soLuong*c.donGia) AS dich_vu_chua_thanh_toan FROM dbo.PhieuKham p JOIN dbo.BenhNhan b ON b.maBenhNhan=p.maBenhNhan
 JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=p.maPhieuKham WHERE p.trangThai=''HOAN_TAT''
 AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maPhieuKham=p.maPhieuKham AND h.daThanhToan=1) GROUP BY b.hoTen;
';

    -- Nghiệp vụ theo PLAN.md (cùng nội dung với migration 035 dành cho CSDL cũ).
    EXEC @ThucThi N'-- Chọn CSDL phòng khám đã cài bằng 034. Nâng cấp tại chỗ một lần, giữ mã cũ.
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF OBJECT_ID(''dbo.DotThanhToan'') IS NOT NULL RETURN;
IF OBJECT_ID(''dbo.DuToanDichVu'') IS NULL THROW 52001, N''Chọn cơ sở dữ liệu đã cài bộ 034.'', 1;
BEGIN TRAN;

-- Dựng lại khóa liên quan theo metadata để giữ cả tên constraint do SQL Server tự sinh.
DECLARE @cols TABLE(obj int, col int, PRIMARY KEY(obj,col));
INSERT @cols SELECT c.object_id,c.column_id FROM sys.columns c JOIN sys.tables t ON t.object_id=c.object_id
WHERE t.schema_id=SCHEMA_ID(''dbo'') AND c.name IN (''maPhieuKham'',''maHoaDon'',''maHoaDonPhiKham'',''maCa'') AND c.max_length<15;
DECLARE @ddl TABLE(seq int IDENTITY,phase int,stmt nvarchar(max));
INSERT @ddl(phase,stmt)
SELECT phase,stmt FROM sys.foreign_keys f
CROSS APPLY (SELECT STRING_AGG(CONVERT(nvarchar(max),QUOTENAME(COL_NAME(k.parent_object_id,k.parent_column_id))),'','') WITHIN GROUP(ORDER BY k.constraint_column_id) a,
STRING_AGG(CONVERT(nvarchar(max),QUOTENAME(COL_NAME(k.referenced_object_id,k.referenced_column_id))),'','') WITHIN GROUP(ORDER BY k.constraint_column_id) b
FROM sys.foreign_key_columns k WHERE k.constraint_object_id=f.object_id) names
CROSS APPLY (VALUES (10,N''ALTER TABLE dbo.''+QUOTENAME(OBJECT_NAME(f.parent_object_id))+'' DROP CONSTRAINT ''+QUOTENAME(f.name)),
(50,N''ALTER TABLE dbo.''+QUOTENAME(OBJECT_NAME(f.parent_object_id))+'' ADD CONSTRAINT ''+QUOTENAME(f.name)+'' FOREIGN KEY (''+a+'') REFERENCES dbo.''+QUOTENAME(OBJECT_NAME(f.referenced_object_id))+'' (''+b+'')''
+'' ON DELETE ''+REPLACE(f.delete_referential_action_desc,''_'','' '')+'' ON UPDATE ''+REPLACE(f.update_referential_action_desc,''_'','' ''))) q(phase,stmt)
WHERE EXISTS(SELECT 1 FROM sys.foreign_key_columns k JOIN @cols c ON c.obj=k.parent_object_id AND c.col=k.parent_column_id WHERE k.constraint_object_id=f.object_id);
INSERT @ddl(phase,stmt)
SELECT phase,stmt FROM sys.indexes i
CROSS APPLY (SELECT STRING_AGG(CONVERT(nvarchar(max),QUOTENAME(COL_NAME(ic.object_id,ic.column_id))+CASE WHEN ic.is_descending_key=1 THEN '' DESC'' ELSE '' ASC'' END),'','')
WITHIN GROUP(ORDER BY ic.key_ordinal) keys FROM sys.index_columns ic WHERE ic.object_id=i.object_id AND ic.index_id=i.index_id AND ic.key_ordinal>0) k
CROSS APPLY (SELECT N''dbo.''+QUOTENAME(OBJECT_NAME(i.object_id)) tbl, QUOTENAME(i.name) idx) n
CROSS APPLY (VALUES (20, CASE WHEN i.is_primary_key=1 OR i.is_unique_constraint=1 THEN ''ALTER TABLE ''+tbl+'' DROP CONSTRAINT ''+idx ELSE ''DROP INDEX ''+idx+'' ON ''+tbl END),
(40,CASE WHEN i.is_primary_key=1 OR i.is_unique_constraint=1 THEN ''ALTER TABLE ''+tbl+'' ADD CONSTRAINT ''+idx+CASE WHEN i.is_primary_key=1 THEN '' PRIMARY KEY '' ELSE '' UNIQUE '' END+i.type_desc+'' (''+keys+'')''
ELSE ''CREATE ''+CASE WHEN i.is_unique=1 THEN ''UNIQUE '' ELSE '''' END+i.type_desc+'' INDEX ''+idx+'' ON ''+tbl+'' (''+keys+'')''+COALESCE('' WHERE ''+i.filter_definition,'''') END)) q(phase,stmt)
WHERE EXISTS(SELECT 1 FROM sys.index_columns j JOIN @cols c ON c.obj=j.object_id AND c.col=j.column_id WHERE j.object_id=i.object_id AND j.index_id=i.index_id);
INSERT @ddl(phase,stmt) SELECT 30,''ALTER TABLE dbo.''+QUOTENAME(OBJECT_NAME(c.obj))+'' ALTER COLUMN ''+QUOTENAME(s.name)+'' varchar(15) ''+CASE WHEN s.is_nullable=1 THEN ''NULL'' ELSE ''NOT NULL'' END
FROM @cols c JOIN sys.columns s ON s.object_id=c.obj AND s.column_id=c.col;
DECLARE @stmt nvarchar(max);
DECLARE dd CURSOR LOCAL FAST_FORWARD FOR SELECT stmt FROM @ddl ORDER BY phase,seq;
OPEN dd; FETCH NEXT FROM dd INTO @stmt;
WHILE @@FETCH_STATUS=0 BEGIN EXEC sys.sp_executesql @stmt; FETCH NEXT FROM dd INTO @stmt; END;
CLOSE dd; DEALLOCATE dd;

ALTER TABLE dbo.PhieuKham ADD maLeTan varchar(12) REFERENCES dbo.NhanVien(maNhanVien);
ALTER TABLE dbo.NhanVien ADD chuyenKhoa nvarchar(100);
ALTER TABLE dbo.BenhNhan ADD gioiTinh nvarchar(12), ngayTao date;
EXEC(N''UPDATE dbo.BenhNhan SET ngayTao=TRY_CONVERT(date,''''20''''+SUBSTRING(maBenhNhan,3,6),112)
 WHERE LEN(maBenhNhan)=12 AND maBenhNhan LIKE ''''BN[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]'''''');
ALTER TABLE dbo.BenhNhan ADD DEFAULT (CONVERT(date,GETDATE())) FOR ngayTao;
ALTER TABLE dbo.HoaDon ADD giamGia decimal(18,2) NOT NULL DEFAULT 0 CHECK(giamGia>=0);
CREATE UNIQUE INDEX UX_HoaDon_Phieu ON dbo.HoaDon(maPhieuKham) WHERE maPhieuKham IS NOT NULL;
ALTER TABLE dbo.CaThuNgan ADD nguoiNhan nvarchar(100), tienMat decimal(18,2), chuyenKhoan decimal(18,2), the decimal(18,2);
CREATE UNIQUE INDEX UX_CaThuNgan_Mo ON dbo.CaThuNgan(trangThai) WHERE trangThai=N''DANG_MO'';

CREATE TABLE dbo.DongDieuTri(
 id bigint IDENTITY PRIMARY KEY, maHoaDon varchar(15) NOT NULL REFERENCES dbo.HoaDon,
 maDichVu varchar(6) NOT NULL REFERENCES dbo.DichVu, tenDichVu nvarchar(100) NOT NULL,
 soRang nvarchar(100), soLuong int NOT NULL CHECK(soLuong>0), donGia decimal(18,2) NOT NULL CHECK(donGia>=0));
CREATE INDEX IX_DongDieuTri_HD ON dbo.DongDieuTri(maHoaDon);
CREATE TABLE dbo.DotThanhToan(
 id bigint IDENTITY PRIMARY KEY, maHoaDon varchar(15) NOT NULL REFERENCES dbo.HoaDon,
 thoiDiem datetime2 NOT NULL DEFAULT SYSDATETIME(), soTien decimal(18,2) NOT NULL CHECK(soTien>0),
 hinhThuc varchar(15) NOT NULL CHECK(hinhThuc IN (''TIEN_MAT'',''CHUYEN_KHOAN'',''THE'')),
 maNhanVien varchar(12) NOT NULL REFERENCES dbo.NhanVien, maCa varchar(15) NULL REFERENCES dbo.CaThuNgan);
CREATE INDEX IX_DotThanhToan_HD ON dbo.DotThanhToan(maHoaDon);
CREATE INDEX IX_DotThanhToan_Ca ON dbo.DotThanhToan(maCa,maNhanVien);
CREATE TABLE dbo.LichHen(maLich varchar(15) PRIMARY KEY, maBenhNhan varchar(12) NOT NULL REFERENCES dbo.BenhNhan,
 maBacSi varchar(12) NOT NULL REFERENCES dbo.NhanVien, batDau datetime2(0) NOT NULL, ketThuc datetime2(0) NOT NULL,
 ghiChu nvarchar(500), trangThai nvarchar(12) NOT NULL DEFAULT ''DA_HEN'' CHECK(trangThai IN (''DA_HEN'',''DA_DEN'',''DA_HUY'',''VANG_MAT'')),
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
SELECT @base=COALESCE(MAX(giaTri),0) FROM dbo.BoDem WITH(UPDLOCK,HOLDLOCK) WHERE loaiMa=''HD-V2'' AND ngay=@today;
INSERT @old(n,pk,bn,nv,ngay)
SELECT ROW_NUMBER() OVER(ORDER BY p.maPhieuKham),p.maPhieuKham,p.maBenhNhan,p.maNhanVien,p.ngayKham
FROM dbo.PhieuKham p WHERE p.trangThai=''HOAN_TAT'' AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.maPhieuKham=p.maPhieuKham);
IF @base+(SELECT COUNT(*) FROM @old)>99999 THROW 52002,N''Hết dải mã HD.'',1;
UPDATE @old SET hd=''HD''+CONVERT(char(8),@today,112)+RIGHT(''00000''+CONVERT(varchar(10),@base+n),5);
IF EXISTS(SELECT 1 FROM @old) BEGIN
 MERGE dbo.BoDem AS b USING(SELECT ''HD-V2'' loaiMa,@today ngay,@base+MAX(n) giaTri FROM @old)s ON b.loaiMa=s.loaiMa AND b.ngay=s.ngay
 WHEN MATCHED THEN UPDATE SET giaTri=s.giaTri WHEN NOT MATCHED THEN INSERT VALUES(s.loaiMa,s.ngay,s.giaTri);
END;
INSERT dbo.HoaDon(maHoaDon,ngayThu,hinhThucThanhToan,maBenhNhan,maNhanVien,maPhieuKham)
SELECT hd,ngay,''TIEN_MAT'',bn,nv,pk FROM @old;
INSERT dbo.DongDieuTri(maHoaDon,maDichVu,tenDichVu,soRang,soLuong,donGia)
SELECT o.hd,c.maDichVu,d.tenDichVu,c.soRang,c.soLuong,COALESCE(c.donGia,d.donGiaNiemYet)
FROM @old o JOIN dbo.ChiDinhDichVu c ON c.maPhieuKham=o.pk JOIN dbo.DichVu d ON d.maDichVu=c.maDichVu;
EXEC(N''CREATE VIEW dbo.SoHoaDon AS
SELECT h.maHoaDon,h.maBenhNhan,b.hoTen,h.maPhieuKham,h.ngayThu ngayLap,h.giamGia,
 t.giaTri-h.giamGia tong, a.daThu,t.giaTri-h.giamGia-a.daThu conNo,
 CASE WHEN t.giaTri-h.giamGia=a.daThu THEN N''''Đã thanh toán'''' WHEN a.daThu>0 THEN N''''Còn nợ'''' ELSE N''''Chưa thanh toán'''' END trangThai
FROM dbo.HoaDon h JOIN dbo.BenhNhan b ON b.maBenhNhan=h.maBenhNhan
CROSS APPLY(SELECT COALESCE(SUM(d.soLuong*d.donGia),0) giaTri FROM dbo.DongDieuTri d WHERE d.maHoaDon=h.maHoaDon)t
CROSS APPLY(SELECT COALESCE(SUM(d.soTien),0) daThu FROM dbo.DotThanhToan d WHERE d.maHoaDon=h.maHoaDon)a'');
EXEC(N''CREATE TRIGGER dbo.KiemTraCaThu ON dbo.DotThanhToan AFTER INSERT AS
BEGIN IF EXISTS(SELECT 1 FROM inserted i LEFT JOIN dbo.CaThuNgan c WITH(UPDLOCK,HOLDLOCK) ON c.maCa=i.maCa
 WHERE c.maCa IS NULL OR c.trangThai<>''''DANG_MO'''' OR c.maNhanVien<>i.maNhanVien)
 THROW 52004,N''''Ca đã chốt hoặc không thuộc người thu.'''',1; END'');
EXEC(N''CREATE TRIGGER dbo.KhoaDotThu ON dbo.DotThanhToan AFTER UPDATE,DELETE AS
BEGIN IF EXISTS(SELECT 1 FROM deleted) THROW 52003,N''''Khoản thu đã ghi sổ.'''',1; END'');
EXEC(N''UPDATE h SET daThanhToan=1 FROM dbo.HoaDon h JOIN dbo.SoHoaDon s ON s.maHoaDon=h.maHoaDon WHERE s.conNo=0'');
COMMIT;
';

    EXEC @ThucThi N'-- Nâng cấp CSDL đã có 035. Không thay đổi chứng từ hoặc tài khoản lịch sử.
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
SET NOCOUNT ON;
IF OBJECT_ID(''dbo.DotThanhToan'') IS NULL THROW 52010,N''Cần cài nghiệp vụ 035 trước.'',1;
IF COL_LENGTH(''dbo.LichHen'',''choGio'') IS NOT NULL RETURN;
BEGIN TRAN;
ALTER TABLE dbo.LichLam ADD maPhong varchar(4) NULL REFERENCES dbo.PhongKham;
ALTER TABLE dbo.LichHen ADD datTruoc bit NOT NULL DEFAULT 0, choGio bit NOT NULL DEFAULT 0,
    phieuChiDinh varchar(15) NULL REFERENCES dbo.PhieuKham;
EXEC(N''CREATE UNIQUE INDEX UX_LichHen_ChiDinh ON dbo.LichHen(phieuChiDinh) WHERE phieuChiDinh IS NOT NULL'');
-- Liên kết hẹn cũ cùng bệnh nhân, bác sĩ và ngày. Giữ cả lịch đã xử lý.
EXEC(N''WITH hen AS (
 SELECT maLich, ROW_NUMBER() OVER(PARTITION BY maBenhNhan,maBacSi,CAST(batDau AS date) ORDER BY batDau,maLich) rn,
 maBenhNhan,maBacSi,CAST(batDau AS date) ngay FROM dbo.LichHen
), pk AS (
 SELECT p.*,ROW_NUMBER() OVER(PARTITION BY maBenhNhan,maNhanVien,ngayHenTiep ORDER BY ngayKham DESC,maPhieuKham DESC) rn
 FROM dbo.PhieuKham p WHERE trangThai=''''HOAN_TAT'''' AND ngayHenTiep IS NOT NULL
)
UPDATE l SET phieuChiDinh=p.maPhieuKham FROM dbo.LichHen l JOIN hen h ON h.maLich=l.maLich
JOIN pk p ON p.maBenhNhan=h.maBenhNhan AND p.maNhanVien=h.maBacSi AND p.ngayHenTiep=h.ngay AND p.rn=h.rn;
INSERT dbo.LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,ghiChu,choGio,phieuChiDinh)
SELECT ''''TK''''+SUBSTRING(maPhieuKham,3,13),maBenhNhan,maNhanVien,CAST(ngayHenTiep AS datetime2),
 DATEADD(minute,1,CAST(ngayHenTiep AS datetime2)),N''''Tái khám'''',1,maPhieuKham
FROM dbo.PhieuKham p WHERE trangThai=''''HOAN_TAT'''' AND ngayHenTiep IS NOT NULL
AND NOT EXISTS(SELECT 1 FROM dbo.LichHen l WHERE l.phieuChiDinh=p.maPhieuKham)'');
COMMIT;
';
    EXEC @ThucThi N'INSERT dbo.LichLam(maNhanVien,ngay,ca,maPhong)
      SELECT n.maNhanVien,CONVERT(date,SESSION_CONTEXT(N''NgayDemo'')),ca.ten,MIN(p.maPhong)
      FROM dbo.NhanVien n JOIN dbo.PhongKham p ON p.maBacSi=n.maNhanVien AND p.dangNhanBenh=1
      CROSS JOIN (VALUES(N''Sáng''),(N''Chiều''),(N''Tối'')) ca(ten)
      WHERE n.chucVu=''BAC_SI'' AND n.conLamViec=1 GROUP BY n.maNhanVien,ca.ten;';
    END; -- Kết thúc phần khởi tạo nền @CoBang = 0; phần dưới đây (037 -> 042) idempotent chạy cho cả cài mới và nâng cấp.
    EXEC @ThucThi N'-- Chạy sau 036 trên CSDL cần nâng cấp. Các dòng cũ tiếp tục dùng giá đã lưu.
SET XACT_ABORT ON;
BEGIN TRAN;
IF COL_LENGTH(''dbo.PhieuKham'',''tenDonThuoc'') IS NULL
    ALTER TABLE dbo.PhieuKham ADD tenDonThuoc nvarchar(200) NULL;
IF COL_LENGTH(''dbo.PhieuKham'',''thoiDiemTiepNhan'') IS NULL
    ALTER TABLE dbo.PhieuKham ADD thoiDiemTiepNhan datetime2 NOT NULL DEFAULT SYSDATETIME();
IF OBJECT_ID(''dbo.ChiTietDieuTriRang'') IS NULL
BEGIN
    CREATE TABLE dbo.ChiTietDieuTriRang (
        maPhieuKham varchar(15) NOT NULL,
        maDichVu varchar(6) NOT NULL,
        soRang varchar(2) NOT NULL,
        donGia decimal(18,2) NOT NULL CHECK (donGia >= 0),
        tinhTrang nvarchar(1000) NOT NULL DEFAULT N'''',
        trangThai varchar(8) NOT NULL CHECK (trangThai IN (''CHO'',''DANG'',''XONG'',''HUY'')),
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
        ghiChu nvarchar(2000) NOT NULL DEFAULT N'''',
        trangThai varchar(8) NOT NULL CHECK (trangThai IN (''CHO'',''DANG'',''XONG'',''HUY'')),
        FOREIGN KEY (maPhieuKham, maDichVu, soRang)
            REFERENCES dbo.ChiTietDieuTriRang(maPhieuKham, maDichVu, soRang)
    );
END;
IF COL_LENGTH(''dbo.ChiTietDieuTriRang'',''maKeHoach'') IS NULL
    ALTER TABLE dbo.ChiTietDieuTriRang ADD maKeHoach varchar(36) NOT NULL DEFAULT CONVERT(varchar(36),NEWID());
IF COL_LENGTH(''dbo.TienTrinhDieuTri'',''thuTu'') IS NULL
BEGIN
    ALTER TABLE dbo.TienTrinhDieuTri ADD thuTu int NOT NULL DEFAULT 0;
    EXEC(N'';WITH ordered AS (
        SELECT thuTu,ROW_NUMBER() OVER(PARTITION BY maPhieuKham,maDichVu,soRang ORDER BY ngay,id) n
        FROM dbo.TienTrinhDieuTri
    ) UPDATE ordered SET thuTu=n'');
END;
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(''dbo.ChiTietDieuTriRang'') AND name=''IX_DieuTriRang_KeHoach'')
    EXEC(N''CREATE INDEX IX_DieuTriRang_KeHoach ON dbo.ChiTietDieuTriRang(maKeHoach,maPhieuKham) INCLUDE(trangThai)'');
IF COL_LENGTH(''dbo.DongDieuTri'', ''maKeHoach'') IS NULL
BEGIN
    ALTER TABLE dbo.DongDieuTri ADD maKeHoach varchar(36) NULL;
    EXEC(N''CREATE INDEX IX_DongDieuTri_KeHoach ON dbo.DongDieuTri(maKeHoach) WHERE maKeHoach IS NOT NULL'');
END;
IF OBJECT_ID(''dbo.NhatKyNghiepVu'', ''U'') IS NULL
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
IF OBJECT_ID(''dbo.GiaDichVuViTri'',''U'') IS NULL
    CREATE TABLE dbo.GiaDichVuViTri(
        maDichVu varchar(6) NOT NULL REFERENCES dbo.DichVu,
        viTri varchar(12) NOT NULL, gia decimal(18,2) NOT NULL CHECK(gia>=0),
        PRIMARY KEY(maDichVu,viTri)
    );
IF OBJECT_ID(''dbo.BuoiLieuTrinh'',''U'') IS NULL
    CREATE TABLE dbo.BuoiLieuTrinh(
        maDichVu varchar(6) NOT NULL REFERENCES dbo.DichVu, buoi int NOT NULL CHECK(buoi>0),
        noiDung nvarchar(180) NOT NULL, tyLe int NOT NULL CHECK(tyLe BETWEEN 0 AND 100),
        PRIMARY KEY(maDichVu,buoi)
    );
IF COL_LENGTH(''dbo.ChiTietDieuTriRang'',''buoiLieuTrinh'') IS NULL
    ALTER TABLE dbo.ChiTietDieuTriRang ADD buoiLieuTrinh int NULL CHECK(buoiLieuTrinh>0);
COMMIT;
';

    -- Gộp 040 + 041 + 042: Danh mục dịch vụ liệu trình, bảng giá theo vị trí răng & phân bổ buổi điều trị
    EXEC @ThucThi N'
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
SET NOCOUNT ON;

IF NOT EXISTS (SELECT 1 FROM dbo.DichVu WHERE maDichVu = ''DV0017'')
    INSERT INTO dbo.DichVu(maDichVu, tenDichVu, donGiaNiemYet, trangThai, nhomDichVu, donViTinh, tuKhoa, phamViApDung)
    VALUES (''DV0017'', N''Niềng răng mắc cài kim loại (Trọn gói)'', 30000000.00, N''DANG_PHUC_VU'', N''Chỉnh nha'', N''Gói'', N''nieng rang chinh nha mac cai tron goi'', ''TOAN_CANH'');

IF NOT EXISTS (SELECT 1 FROM dbo.DichVu WHERE maDichVu = ''DV0018'')
    INSERT INTO dbo.DichVu(maDichVu, tenDichVu, donGiaNiemYet, trangThai, nhomDichVu, donViTinh, tuKhoa, phamViApDung)
    VALUES (''DV0018'', N''Cấy ghép Implant (Liệu trình 2 giai đoạn)'', 18000000.00, N''DANG_PHUC_VU'', N''Phục hình'', N''Răng'', N''implant cay ghep tru rang'', ''THEO_RANG'');

INSERT dbo.DichVu(maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,phamViApDung)
SELECT v.*, ''DANG_PHUC_VU'', N''Nha khoa tổng quát'', N''Lần'', p.phamVi FROM
(VALUES (''DV0019'',N''Điều trị ê buốt'',500000),(''DV0020'',N''Khám hôi miệng'',200000),
        (''DV0021'',N''Theo dõi chỉnh nha – 3 buổi'',1500000)) v(ma,ten,gia)
CROSS APPLY (VALUES(CASE WHEN v.ma=''DV0019'' THEN ''LINH_HOAT'' ELSE ''TOAN_CANH'' END)) p(phamVi)
WHERE NOT EXISTS(SELECT 1 FROM dbo.DichVu d WHERE d.maDichVu=v.ma);

INSERT dbo.GiaDichVuViTri(maDichVu,viTri,gia)
SELECT ''DV0019'',v.vitri,v.gia FROM (VALUES (''CUA'',500000),(''46'',1000000),(''TOAN_HAM'',2000000)) v(vitri,gia)
WHERE NOT EXISTS(SELECT 1 FROM dbo.GiaDichVuViTri g WHERE g.maDichVu=''DV0019'' AND g.viTri=v.vitri);

INSERT dbo.BuoiLieuTrinh(maDichVu,buoi,noiDung,tyLe)
SELECT v.* FROM (VALUES
(''DV0021'',1,N''Khám và ghi nhận tình trạng chỉnh nha'',20),(''DV0021'',2,N''Kiểm tra và điều chỉnh khí cụ'',40),
(''DV0021'',3,N''Điều chỉnh khí cụ và đánh giá đợt theo dõi'',40),
(''DV0018'',1,N''Đặt trụ implant'',70),(''DV0018'',2,N''Phục hình trên implant'',30),
(''DV0008'',1,N''Khám và xử lý tủy ban đầu'',30),(''DV0008'',2,N''Làm sạch và tạo hình ống tủy'',40),
(''DV0008'',3,N''Trám bít ống tủy'',30)
) v(ma,buoi,noiDung,tyLe) WHERE NOT EXISTS(SELECT 1 FROM dbo.BuoiLieuTrinh b WHERE b.maDichVu=v.ma AND b.buoi=v.buoi);

DECLARE @goi TABLE (ma varchar(6) PRIMARY KEY, ten nvarchar(120), nhom nvarchar(60), gia decimal(18,2), phamVi varchar(15));
INSERT @goi VALUES
(''DV0901'',N''Chăm sóc nha chu – đợt điều trị ban đầu'',N''Nha chu và vệ sinh'',1200000,''TOAN_CANH''),
(''DV0902'',N''Phục hồi răng bằng mão sứ'',N''Phục hình'',3000000,''THEO_RANG''),
(''DV0903'',N''Hàm giả tháo lắp – lấy dấu, thử và giao hàm'',N''Phục hình'',3500000,''TOAN_CANH''),
(''DV0904'',N''Đánh giá và theo dõi hôi miệng'',N''Khám và tư vấn'',350000,''TOAN_CANH''),
(''DV0905'',N''Máng bảo vệ cho người nghiến răng'',N''Phục hình'',1300000,''TOAN_CANH''),
(''DV0906'',N''Tẩy trắng bằng máng cá nhân'',N''Thẩm mỹ'',1700000,''TOAN_CANH''),
(''DV0907'',N''Trám bít hố rãnh và kiểm tra lại'',N''Nha khoa trẻ em'',300000,''THEO_RANG''),
(''DV0908'',N''Theo dõi duy trì sau chỉnh nha'',N''Chỉnh nha'',650000,''TOAN_CANH''),
(''DV0909'',N''Nhổ răng khôn và tái khám'',N''Nhổ răng'',1800000,''THEO_RANG''),
(''DV0910'',N''Chỉnh hàm giả sau khi giao hàm'',N''Phục hình'',400000,''TOAN_CANH'');

INSERT dbo.DichVu(maDichVu,tenDichVu,nhomDichVu,donGiaNiemYet,phamViApDung,donViTinh,trangThai)
SELECT ma,ten,nhom,gia,phamVi,N''Gói'',''DANG_PHUC_VU'' FROM @goi g
WHERE NOT EXISTS (SELECT 1 FROM dbo.DichVu d WITH(UPDLOCK,HOLDLOCK) WHERE d.maDichVu=g.ma);

INSERT dbo.BuoiLieuTrinh(maDichVu,buoi,noiDung,tyLe)
SELECT v.* FROM (VALUES
(''DV0901'',1,N''Khám nha chu, ghi nhận vùng bệnh và hướng dẫn vệ sinh'',25),
(''DV0901'',2,N''Làm sạch vùng điều trị theo chỉ định'',50),
(''DV0901'',3,N''Đánh giá lại túi nha chu, chảy máu và lên kế hoạch duy trì'',25),
(''DV0902'',1,N''Sửa soạn răng, lấy dấu hoặc quét, gắn mão tạm'',45),
(''DV0902'',2,N''Thử mão chính thức, kiểm tra khớp cắn và gắn mão'',55),
(''DV0903'',1,N''Khám vùng mất răng và lấy dấu hàm'',30),
(''DV0903'',2,N''Thử hàm, kiểm tra độ khít và khớp cắn'',30),
(''DV0903'',3,N''Giao hàm, hướng dẫn tháo lắp và vệ sinh'',40),
(''DV0904'',1,N''Khám răng, nướu và lưỡi, tìm nguyên nhân và hướng dẫn vệ sinh'',70),
(''DV0904'',2,N''Đánh giá đáp ứng và thống nhất hướng xử trí tiếp theo'',30),
(''DV0905'',1,N''Đánh giá mòn răng, lấy dấu làm máng bảo vệ'',45),
(''DV0905'',2,N''Thử độ khít, điều chỉnh và hướng dẫn sử dụng máng'',55),
(''DV0906'',1,N''Kiểm tra răng nướu, ghi màu ban đầu và lấy dấu làm máng'',40),
(''DV0906'',2,N''Thử máng, giao vật liệu và hướng dẫn sử dụng tại nhà'',60),
(''DV0907'',1,N''Đánh giá răng được chọn và trám bít hố rãnh khi phù hợp'',80),
(''DV0907'',2,N''Kiểm tra độ lưu giữ và bề mặt miếng trám bít'',20),
(''DV0908'',1,N''Kiểm tra hàm duy trì, độ khít và hướng dẫn sử dụng'',50),
(''DV0908'',2,N''Đánh giá vị trí răng và điều chỉnh hàm duy trì khi cần'',50),
(''DV0909'',1,N''Đánh giá răng có chỉ định, nhổ răng và hướng dẫn chăm sóc'',90),
(''DV0909'',2,N''Kiểm tra lành thương và xử lý chỉ khâu nếu cần'',10),
(''DV0910'',1,N''Kiểm tra điểm cấn và điều chỉnh hàm theo triệu chứng'',60),
(''DV0910'',2,N''Đánh giá lại sự thoải mái, độ ổn định và chức năng nhai'',40)
) v(ma,buoi,noiDung,tyLe)
WHERE NOT EXISTS (SELECT 1 FROM dbo.BuoiLieuTrinh b WITH(UPDLOCK,HOLDLOCK) WHERE b.maDichVu=v.ma AND b.buoi=v.buoi);
';

    -- Gộp 039 (+ khóa tài khoản vai trò cũ từ 041): Bổ sung nhân sự demo, phân ca 4 ngày, hóa đơn công nợ & lịch hẹn sạch
    EXEC @ThucThi N'
SET ANSI_NULLS, ANSI_PADDING, ANSI_WARNINGS, ARITHABORT, CONCAT_NULL_YIELDS_NULL, QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
SET NOCOUNT ON;

DECLARE @Today date = COALESCE(CONVERT(date, SESSION_CONTEXT(N''NgayDemo'')), CONVERT(date, GETDATE()));
DECLARE @Yesterday date = DATEADD(day, -1, @Today);
DECLARE @Tomorrow date = DATEADD(day, 1, @Today);
DECLARE @Day2 date = DATEADD(day, 2, @Today);
DECLARE @Day3 date = DATEADD(day, 3, @Today);
DECLARE @Hash123456 varchar(64) = ''8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92'';
DECLARE @BnPre varchar(8) = COALESCE((SELECT TOP 1 LEFT(maBenhNhan, 8) FROM dbo.BenhNhan WHERE maBenhNhan LIKE ''BN[0-9][0-9][0-9][0-9][0-9][0-9]0004'' ORDER BY maBenhNhan DESC), ''BN261107'');
DECLARE @Bn04 varchar(12) = @BnPre + ''0004'', @Bn06 varchar(12) = @BnPre + ''0006'', @Bn08 varchar(12) = @BnPre + ''0008'',
        @Bn10 varchar(12) = @BnPre + ''0010'', @Bn13 varchar(12) = @BnPre + ''0013'', @Bn14 varchar(12) = @BnPre + ''0014'',
        @Bn18 varchar(12) = @BnPre + ''0018'', @Bn20 varchar(12) = @BnPre + ''0020'';

UPDATE dbo.TaiKhoan SET trangThai = N''HOAT_DONG'' WHERE maNhanVien = ''NV0004'';
UPDATE dbo.NhanVien SET chuyenKhoa = N''Nha khoa tổng quát & Nội nha'' WHERE maNhanVien = ''NV0002'' AND chuyenKhoa IS NULL;
UPDATE dbo.NhanVien SET chuyenKhoa = N''Chỉnh nha & Nha chu'' WHERE maNhanVien = ''NV0003'' AND chuyenKhoa IS NULL;

IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNhanVien = ''NV0009'')
BEGIN
    INSERT INTO dbo.NhanVien(maNhanVien, hoTen, soDienThoai, ngaySinh, gioiTinh, cccd, chucVu, conLamViec, chuyenKhoa)
    VALUES (''NV0009'', N''Nguyễn Thị Minh Anh'', ''0901234569'', ''1993-04-18'', 0, ''079199300009'', N''BAC_SI'', 1, N''Phục hình & Thẩm mỹ'');
    INSERT INTO dbo.TaiKhoan(tenDangNhap, matKhau, trangThai, maNhanVien)
    VALUES (N''NV0009'', @Hash123456, N''HOAT_DONG'', ''NV0009'');
END;

IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE maNhanVien = ''NV0010'')
BEGIN
    INSERT INTO dbo.NhanVien(maNhanVien, hoTen, soDienThoai, ngaySinh, gioiTinh, cccd, chucVu, conLamViec, chuyenKhoa)
    VALUES (''NV0010'', N''Trần Quang Khải'', ''0901234570'', ''1992-08-22'', 1, ''079199200010'', N''BAC_SI'', 1, N''Nhổ răng & Tiểu phẫu'');
    INSERT INTO dbo.TaiKhoan(tenDangNhap, matKhau, trangThai, maNhanVien)
    VALUES (N''NV0010'', @Hash123456, N''HOAT_DONG'', ''NV0010'');
END;

UPDATE dbo.PhongKham SET dangNhanBenh = 1, maBacSi = ''NV0009'' WHERE maPhong = ''P003'';

MERGE dbo.LichLam AS t
USING (VALUES
    (''NV0001'', @Today,    N''Sáng'',  NULL,   N''Quầy tiếp nhận & thu ngân''),
    (''NV0001'', @Today,    N''Chiều'', NULL,   N''Quầy tiếp nhận & thu ngân''),
    (''NV0001'', @Today,    N''Tối'',   NULL,   N''Quầy tiếp nhận & thu ngân''),
    (''NV0004'', @Today,    N''Chiều'', NULL,   N''Hỗ trợ quầy lễ tân''),
    (''NV0004'', @Today,    N''Tối'',   NULL,   N''Hỗ trợ quầy lễ tân''),
    (''NV0009'', @Today,    N''Sáng'',  ''P003'', N''Khám thẩm mỹ & vãng lai''),
    (''NV0009'', @Today,    N''Chiều'', ''P003'', N''Khám thẩm mỹ & vãng lai''),
    (''NV0009'', @Today,    N''Tối'',   ''P003'', N''Khám thẩm mỹ & vãng lai''),
    (''NV0001'', @Tomorrow, N''Sáng'',  NULL,   N''Ca sáng lễ tân''),
    (''NV0004'', @Tomorrow, N''Chiều'', NULL,   N''Ca chiều lễ tân''),
    (''NV0002'', @Tomorrow, N''Sáng'',  ''P001'', N''Khám tổng quát''),
    (''NV0003'', @Tomorrow, N''Sáng'',  ''P002'', N''Chỉnh nha & tái khám''),
    (''NV0009'', @Tomorrow, N''Chiều'', ''P003'', N''Phục hình sứ''),
    (''NV0010'', @Tomorrow, N''Chiều'', ''P001'', N''Tiểu phẫu & nhổ răng''),
    (''NV0001'', @Day2,     N''Sáng'',  NULL,   N''Ca sáng lễ tân''),
    (''NV0002'', @Day2,     N''Sáng'',  ''P001'', N''Khám tổng quát''),
    (''NV0003'', @Day2,     N''Chiều'', ''P002'', N''Chỉnh nha''),
    (''NV0010'', @Day2,     N''Sáng'',  ''P003'', N''Nhổ răng khôn''),
    (''NV0004'', @Day3,     N''Sáng'',  NULL,   N''Ca sáng lễ tân''),
    (''NV0009'', @Day3,     N''Sáng'',  ''P003'', N''Phục hình sứ'')
) AS s(maNhanVien, ngay, ca, maPhong, ghiChu)
ON t.maNhanVien = s.maNhanVien AND t.ngay = s.ngay AND t.ca = s.ca
WHEN NOT MATCHED THEN
    INSERT(maNhanVien, ngay, ca, maPhong, ghiChu) VALUES(s.maNhanVien, s.ngay, s.ca, s.maPhong, s.ghiChu);

IF EXISTS (SELECT 1 FROM dbo.BenhNhan WHERE maBenhNhan = @Bn04)
   AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon WHERE maHoaDon = ''HD2026120600901'')
   AND NOT EXISTS (SELECT 1 FROM dbo.CaThuNgan WHERE trangThai = ''DANG_MO'')
BEGIN
    DECLARE @CaNo varchar(15) = ''KC'' + CONVERT(char(8), @Yesterday, 112) + ''00099'';
    INSERT INTO dbo.CaThuNgan(maCa, maNhanVien, thoiGianMo, trangThai)
    VALUES (@CaNo, ''NV0001'', DATEADD(hour, 8, CAST(@Yesterday AS datetime2)), ''DANG_MO'');

    DECLARE @PkNo1 varchar(15) = ''PK2026120600901'';
    IF NOT EXISTS (SELECT 1 FROM dbo.PhieuKham WHERE maPhieuKham = @PkNo1)
    BEGIN
        INSERT INTO dbo.PhieuKham(maPhieuKham, ngayKham, soThuTu, lyDoKham, chanDoan, trangThai, maBenhNhan, maNhanVien, maPhong, maLeTan)
        VALUES (@PkNo1, @Yesterday, 91, N''Mẻ răng hàm, bọc mão sứ'', N''Mẻ thân răng 46 — bọc mão răng sứ'', ''HOAN_TAT'', @Bn04, ''NV0002'', ''P001'', ''NV0001'');
        INSERT INTO dbo.ChiDinhDichVu(maPhieuKham, maDichVu, soLuong, donGia, soRang)
        VALUES (@PkNo1, ''DV0009'', 1, 2000000.00, ''46'');
        INSERT INTO dbo.HoaDon(maHoaDon, maPhieuKham, maBenhNhan, maNhanVien, ngayThu, hinhThucThanhToan, daThanhToan, giamGia)
        VALUES (''HD2026120600901'', @PkNo1, @Bn04, ''NV0002'', DATEADD(hour, 10, CAST(@Yesterday AS datetime2)), ''TIEN_MAT'', 0, 0);
        INSERT INTO dbo.DongDieuTri(maHoaDon, maDichVu, tenDichVu, soRang, soLuong, donGia)
        VALUES (''HD2026120600901'', ''DV0009'', N''Đội mão răng sứ'', ''46'', 1, 2000000.00);
        INSERT INTO dbo.DotThanhToan(maHoaDon, thoiDiem, soTien, hinhThuc, maNhanVien, maCa)
        VALUES (''HD2026120600901'', DATEADD(hour, 10, CAST(@Yesterday AS datetime2)), 800000.00, ''TIEN_MAT'', ''NV0001'', @CaNo);
    END;

    DECLARE @PkNo2 varchar(15) = ''PK2026120600902'';
    IF EXISTS (SELECT 1 FROM dbo.BenhNhan WHERE maBenhNhan = @Bn06)
       AND NOT EXISTS (SELECT 1 FROM dbo.PhieuKham WHERE maPhieuKham = @PkNo2)
    BEGIN
        INSERT INTO dbo.PhieuKham(maPhieuKham, ngayKham, soThuTu, lyDoKham, chanDoan, trangThai, maBenhNhan, maNhanVien, maPhong, maLeTan)
        VALUES (@PkNo2, @Yesterday, 92, N''Đau nhức răng hàm trên'', N''Viêm tủy răng 16 — lấy tủy & trám composite'', ''HOAN_TAT'', @Bn06, ''NV0003'', ''P002'', ''NV0001'');
        INSERT INTO dbo.ChiDinhDichVu(maPhieuKham, maDichVu, soLuong, donGia, soRang)
        VALUES (@PkNo2, ''DV0008'', 1, 800000.00, ''16''),
               (@PkNo2, ''DV0003'', 1, 350000.00, ''16'');
        INSERT INTO dbo.HoaDon(maHoaDon, maPhieuKham, maBenhNhan, maNhanVien, ngayThu, hinhThucThanhToan, daThanhToan, giamGia)
        VALUES (''HD2026120600902'', @PkNo2, @Bn06, ''NV0003'', DATEADD(hour, 11, CAST(@Yesterday AS datetime2)), ''CHUYEN_KHOAN'', 0, 0);
        INSERT INTO dbo.DongDieuTri(maHoaDon, maDichVu, tenDichVu, soRang, soLuong, donGia)
        VALUES (''HD2026120600902'', ''DV0008'', N''Lấy tủy răng'', ''16'', 1, 800000.00),
               (''HD2026120600902'', ''DV0003'', N''Hàn răng composite'', ''16'', 1, 350000.00);
        INSERT INTO dbo.DotThanhToan(maHoaDon, thoiDiem, soTien, hinhThuc, maNhanVien, maCa)
        VALUES (''HD2026120600902'', DATEADD(hour, 11, CAST(@Yesterday AS datetime2)), 500000.00, ''CHUYEN_KHOAN'', ''NV0001'', @CaNo);
    END;

    UPDATE dbo.CaThuNgan
    SET trangThai = ''DA_CHOT'',
        thoiGianChot = DATEADD(hour, 17, CAST(@Yesterday AS datetime2)),
        nguoiNhan = N''NV0007 · Nguyễn Tuấn Duy'',
        tienMat = 800000.00,
        chuyenKhoan = 500000.00,
        the = 0,
        doanhThuDichVu = 1300000.00,
        phiThuHo = 0
    WHERE maCa = @CaNo;
END;

IF EXISTS (SELECT 1 FROM dbo.BenhNhan WHERE maBenhNhan = @Bn08)
   AND NOT EXISTS (SELECT 1 FROM dbo.PhieuKham WHERE maPhieuKham = ''PK2026120600999'')
BEGIN
    INSERT INTO dbo.PhieuKham(maPhieuKham, ngayKham, soThuTu, lyDoKham, trangThai, maBenhNhan, maNhanVien, maPhong, maLeTan)
    VALUES (''PK2026120600999'', @Yesterday, 99, N''Khách không tới lượt hôm qua (dùng test khóa ngày quá khứ)'', ''CHO_KHAM'', @Bn08, ''NV0002'', ''P001'', ''NV0001'');
END;

DECLARE @CurHour int = DATEPART(hour, GETDATE());
DECLARE @ShiftStart datetime2(0) = CASE
    WHEN @CurHour < 11 THEN DATEADD(hour, 10, CAST(@Today AS datetime2(0)))
    WHEN @CurHour < 17 THEN DATEADD(hour, 16, CAST(@Today AS datetime2(0)))
    ELSE DATEADD(hour, 20, CAST(@Today AS datetime2(0)))
END;

IF EXISTS (SELECT 1 FROM dbo.BenhNhan WHERE maBenhNhan = @Bn20)
   AND NOT EXISTS (SELECT 1 FROM dbo.LichHen WHERE maLich = ''LH2026120700901'')
BEGIN
    INSERT INTO dbo.LichHen(maLich, maBenhNhan, maBacSi, batDau, ketThuc, ghiChu, datTruoc, choGio, trangThai)
    VALUES
        (''LH2026120700901'', @Bn10, ''NV0002'', @ShiftStart, DATEADD(minute, 30, @ShiftStart), N''Tái khám sau trám răng'', 1, 0, ''DA_HEN''),
        (''LH2026120700902'', @Bn13, ''NV0002'', DATEADD(minute, 45, @ShiftStart), DATEADD(minute, 75, @ShiftStart), N''Tư vấn bọc răng sứ'', 1, 0, ''DA_HEN''),
        (''LH2026120700903'', @Bn14, ''NV0003'', @ShiftStart, DATEADD(minute, 30, @ShiftStart), N''Siết mắc cài chỉnh nha định kỳ'', 1, 0, ''DA_HEN''),
        (''LH2026120800904'', @Bn18, ''NV0002'', DATEADD(hour, 9, CAST(@Tomorrow AS datetime2(0))), DATEADD(minute, 30, DATEADD(hour, 9, CAST(@Tomorrow AS datetime2(0)))), N''Lấy cao răng định kỳ'', 1, 0, ''DA_HEN''),
        (''LH2026120800905'', @Bn20, ''NV0009'', DATEADD(hour, 14, CAST(@Tomorrow AS datetime2(0))), DATEADD(minute, 45, DATEADD(hour, 14, CAST(@Tomorrow AS datetime2(0)))), N''Thử sườn răng sứ'', 1, 0, ''DA_HEN'');
END;

UPDATE t SET trangThai=''BI_KHOA'' FROM dbo.TaiKhoan t JOIN dbo.NhanVien n ON n.maNhanVien=t.maNhanVien
WHERE n.chucVu NOT IN (''LE_TAN'',''BAC_SI'',''QUAN_LY'') AND t.trangThai<>''BI_KHOA'';
';
    IF @@TRANCOUNT<>1
        THROW 51202, N'Transaction cài đặt không cân bằng; hủy toàn bộ thay đổi.', 1;
    COMMIT TRANSACTION;
    EXEC sys.sp_set_session_context @key=N'NgayDemo', @value=NULL;
    EXEC sys.sp_set_session_context @key=N'ChoPhepResetDemo', @value=NULL;
    EXEC sys.sp_set_session_context @key=N'BackupDemoDaXacMinh', @value=NULL;
    EXEC sys.sp_set_session_context @key=N'DanhMucMoi', @value=NULL;
    PRINT N'CÀI ĐẶT / NÂNG CẤP THÀNH CÔNG: '+QUOTENAME(@TenCSDL)+N' — đầy đủ lược đồ & dữ liệu bản 042 (bảng giá răng, 13 gói liệu trình, công nợ, phân ca). Ngày dữ liệu: '+@NgayChuoi+N'.';
    SELECT @TenCSDL AS database_da_cai, @NgayDuLieu AS ngay_du_lieu,
        40 AS benh_nhan, 36 AS luot_kham, 14 AS dang_cho_hom_nay, 2 AS dang_kham_hom_nay;
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    EXEC sys.sp_set_session_context @key=N'NgayDemo', @value=NULL;
    EXEC sys.sp_set_session_context @key=N'ChoPhepResetDemo', @value=NULL;
    EXEC sys.sp_set_session_context @key=N'BackupDemoDaXacMinh', @value=NULL;
    EXEC sys.sp_set_session_context @key=N'DanhMucMoi', @value=NULL;
    PRINT N'CÀI ĐẶT THẤT BẠI: các bảng/dữ liệu của lần cài này đã rollback. Database mới có thể còn trống; xem lỗi bên dưới.';
    THROW;
END CATCH;
