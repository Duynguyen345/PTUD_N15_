-- 041: Chay sau cac script 034-040, tren database phong kham dang su dung.
-- Bo sung gia theo vi tri rang va mau lieu trinh; khong xoa du lieu.
SET XACT_ABORT ON;
BEGIN TRAN;
IF OBJECT_ID('dbo.GiaDichVuViTri','U') IS NULL
    CREATE TABLE dbo.GiaDichVuViTri(
        maDichVu varchar(6) NOT NULL REFERENCES dbo.DichVu,
        viTri varchar(12) NOT NULL, gia decimal(18,2) NOT NULL CHECK(gia>=0),
        PRIMARY KEY(maDichVu,viTri)
    );
IF OBJECT_ID('dbo.BuoiLieuTrinh','U') IS NULL
    CREATE TABLE dbo.BuoiLieuTrinh(
        maDichVu varchar(6) NOT NULL REFERENCES dbo.DichVu, buoi int NOT NULL CHECK(buoi>0),
        noiDung nvarchar(180) NOT NULL, tyLe int NOT NULL CHECK(tyLe BETWEEN 0 AND 100),
        PRIMARY KEY(maDichVu,buoi)
    );
IF COL_LENGTH('dbo.ChiTietDieuTriRang','buoiLieuTrinh') IS NULL
    ALTER TABLE dbo.ChiTietDieuTriRang ADD buoiLieuTrinh int NULL CHECK(buoiLieuTrinh>0);
COMMIT;
