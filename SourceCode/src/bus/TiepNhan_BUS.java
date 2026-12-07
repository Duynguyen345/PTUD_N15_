package bus;

import dao.Sql;
import entity.ChucVu;
import entity.SessionContext;
import util.QuyenUtil;
import java.time.LocalDate;
import java.time.LocalTime;

public final class TiepNhan_BUS {
    private TiepNhan_BUS() {}

    public static String caLuc(LocalTime gio) {
        if (gio.getHour() < 12) return "Sáng";
        if (gio.getHour() < 18) return "Chiều";
        return "Tối";
    }

    private static final String HEN_HOM_NAY = """
        SELECT TOP 1 maLich,maBacSi,CASE WHEN choGio=1 THEN N'Chờ xác nhận giờ'
            ELSE CONCAT(CONVERT(char(5),batDau,108),N' – ',CONVERT(char(5),ketThuc,108)) END khungGio
        FROM LichHen WHERE maBenhNhan=b.maBenhNhan AND maPhieuKham IS NULL
          AND trangThai IN ('DA_HEN','DA_DEN') AND batDau>=? AND batDau<DATEADD(day,1,CAST(? AS date))
        ORDER BY CASE WHEN trangThai='DA_DEN' THEN 0 ELSE 1 END,choGio,batDau,maLich
        """;

    public enum TieuChiHoSo {
        TAT_CA("Tất cả"), HO_TEN("Họ tên"), SDT("Số điện thoại"), MA_BENH_NHAN("Mã bệnh nhân");
        private final String label;
        TieuChiHoSo(String label){this.label=label;}
        public String toString(){return label;}
    }
    public static Sql.Grid hoSo(SessionContext s,String tuKhoa) {
        return hoSo(s,TieuChiHoSo.TAT_CA,tuKhoa);
    }
    public static Sql.Grid hoSo(SessionContext s,TieuChiHoSo tieuChi,String tuKhoa) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        if(tieuChi==null)throw new IllegalArgumentException("Chọn tiêu chí tìm kiếm.");
        String raw=java.util.Objects.toString(tuKhoa,"").trim();
        if(raw.length()>100)throw new IllegalArgumentException("Từ khóa tìm kiếm tối đa 100 ký tự.");
        if(!raw.isEmpty()&&tieuChi==TieuChiHoSo.SDT&&!raw.matches("[0-9]{1,10}"))
            throw new IllegalArgumentException("Tìm theo SĐT: nhập từ 1 đến 10 chữ số.");
        if(!raw.isEmpty()&&tieuChi==TieuChiHoSo.MA_BENH_NHAN&&!raw.matches("[A-Za-z0-9]{1,12}"))
            throw new IllegalArgumentException("Mã bệnh nhân chỉ gồm chữ không dấu và số, tối đa 12 ký tự.");
        String tu=raw.replace("!","!!").replace("%","!%").replace("_","!_").replace("[","![");
        String name=tu.replace('Đ','D').replace('đ','d');
        LocalDate ngay=LocalDate.now();
        return Sql.read("""
            SELECT TOP 50 b.maBenhNhan [Mã BN],b.hoTen [Họ tên],b.soDienThoai [SĐT],
              b.ngaySinh [Ngày sinh], b.gioiTinh [Giới tính], CASE p.trangThai WHEN 'CHO_KHAM' THEN N'Chờ khám'
              WHEN 'DANG_KHAM' THEN N'Đang khám' END [Trạng thái],h.khungGio [Lịch hẹn tới]
            FROM BenhNhan b OUTER APPLY (
              SELECT TOP 1 trangThai FROM PhieuKham WHERE maBenhNhan=b.maBenhNhan AND
                ((trangThai='DANG_KHAM' AND ngayKham=?) OR (trangThai='CHO_KHAM' AND ngayKham=?))
              ORDER BY CASE WHEN trangThai='DANG_KHAM' THEN 0 ELSE 1 END,ngayKham DESC,maPhieuKham DESC)p OUTER APPLY (
            """+HEN_HOM_NAY+"""
            )h WHERE ?<>'' AND ((?=1 AND b.maBenhNhan LIKE ? ESCAPE '!') OR (?=1 AND b.soDienThoai LIKE ? ESCAPE '!')
              OR (?=1 AND REPLACE(REPLACE(b.hoTen,N'Đ',N'D'),N'đ',N'd') COLLATE Latin1_General_CI_AI LIKE ? ESCAPE '!'))
            ORDER BY CASE WHEN b.maBenhNhan=? THEN 0 ELSE 1 END,b.maBenhNhan DESC
            """,ngay,ngay,ngay,ngay,tu,
            tieuChi==TieuChiHoSo.TAT_CA||tieuChi==TieuChiHoSo.MA_BENH_NHAN,tu+"%",
            tieuChi==TieuChiHoSo.TAT_CA||tieuChi==TieuChiHoSo.SDT,"%"+tu+"%",
            tieuChi==TieuChiHoSo.TAT_CA||tieuChi==TieuChiHoSo.HO_TEN,"%"+name+"%",raw);
    }

    public static Sql.Grid hoSoHomNay(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.LE_TAN);
        LocalDate ngay = LocalDate.now();
        return Sql.read("""
            SELECT TOP 50 b.maBenhNhan [Mã BN],b.hoTen [Họ tên],b.soDienThoai [SĐT],
              b.ngaySinh [Ngày sinh], b.gioiTinh [Giới tính], CASE p.trangThai WHEN 'CHO_KHAM' THEN N'Chờ khám'
              WHEN 'DANG_KHAM' THEN N'Đang khám' END [Trạng thái],h.khungGio [Lịch hẹn tới]
            FROM BenhNhan b OUTER APPLY (
              SELECT TOP 1 trangThai, soThuTu FROM PhieuKham WHERE maBenhNhan=b.maBenhNhan AND
                ((trangThai='DANG_KHAM' AND ngayKham=?) OR (trangThai='CHO_KHAM' AND ngayKham=?))
              ORDER BY CASE WHEN trangThai='DANG_KHAM' THEN 0 ELSE 1 END,ngayKham DESC,maPhieuKham DESC)p OUTER APPLY (
            """+HEN_HOM_NAY+"""
            )h WHERE p.trangThai IS NOT NULL OR h.maLich IS NOT NULL
            ORDER BY CASE WHEN p.trangThai='DANG_KHAM' THEN 0 WHEN p.trangThai='CHO_KHAM' THEN 1 ELSE 2 END,
                     COALESCE(p.soThuTu, 9999), b.hoTen
            """, ngay, ngay, ngay, ngay);
    }

    public static java.util.List<String> congNoBenhNhan(SessionContext s, String maBenhNhan) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        var rows = Sql.read("""
            SELECT COUNT(*), COALESCE(SUM(h.conNo), 0)
            FROM SoHoaDon h JOIN PhieuKham p ON p.maPhieuKham=h.maPhieuKham
            WHERE h.maBenhNhan=? AND p.trangThai='HOAN_TAT' AND h.conNo>0
            """, maBenhNhan).rows();
        return rows.isEmpty() ? java.util.List.of("0", "0") : rows.getFirst();
    }

    public static Sql.Grid lichCuaKhach(SessionContext s,String bn) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        LocalDate ngay=LocalDate.now();
        return Sql.read("SELECT h.* FROM BenhNhan b CROSS APPLY ("+HEN_HOM_NAY+")h WHERE b.maBenhNhan=?",ngay,ngay,bn);
    }

    public static Sql.Grid bacSiTrongCa(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        LocalDate ngay=LocalDate.now();
        String ca=caLuc(LocalTime.now());
        return Sql.read("""
            SELECT n.maNhanVien,n.hoTen,
              COALESCE(l.maPhong,(SELECT MIN(maPhong) FROM PhongKham WHERE maBacSi=n.maNhanVien AND dangNhanBenh=1)) phong,
              (SELECT COUNT(*) FROM PhieuKham WHERE maNhanVien=n.maNhanVien AND trangThai='DANG_KHAM' AND ngayKham=?) dangKham,
              (SELECT COUNT(*) FROM PhieuKham WHERE maNhanVien=n.maNhanVien AND trangThai='CHO_KHAM' AND ngayKham=?) dangCho,
              COALESCE(pk.tenPhong,N'') tenPhong,
              l.ca
            FROM LichLam l JOIN NhanVien n ON n.maNhanVien=l.maNhanVien JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien
            LEFT JOIN PhongKham pk ON pk.maPhong=COALESCE(l.maPhong,(SELECT MIN(maPhong) FROM PhongKham WHERE maBacSi=n.maNhanVien AND dangNhanBenh=1))
            WHERE l.ngay=? AND l.ca=? AND n.chucVu='BAC_SI' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'
            ORDER BY dangKham ASC, dangCho ASC, n.hoTen, n.maNhanVien
            """,ngay,ngay,ngay,ca);
    }

    public static Sql.Grid phong(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read("""
            SELECT maPhong, CONCAT(tenPhong,N' - ',CASE WHEN EXISTS(SELECT 1 FROM PhieuKham k
              WHERE k.maPhong=p.maPhong AND k.ngayKham=CONVERT(date,GETDATE()) AND k.trangThai='DANG_KHAM') THEN N'Đang có khách' ELSE N'Trống' END) ten
            FROM PhongKham p WHERE dangNhanBenh=1 ORDER BY maPhong
            """);
    }

    public static java.util.List<String> soDuKien(SessionContext s,String phong) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        LocalDate ngay=LocalDate.now();
        return Sql.read("""
            SELECT CONCAT('PK',CONVERT(char(8),CAST(? AS date),112),RIGHT('00000'+CONVERT(varchar(8),
                1+COALESCE((SELECT giaTri FROM BoDem WHERE loaiMa='PK-V2' AND ngay=?),0)),5)),
                1+(SELECT MAX(n) FROM (VALUES (COALESCE((SELECT MAX(soThuTu) FROM PhieuKham WHERE ngayKham=? AND maPhong=?),0)),
                (COALESCE((SELECT giaTri FROM BoDem WHERE loaiMa=? AND ngay=?),0))) v(n))
            """,ngay,ngay,ngay,phong,"STT-"+phong,ngay).rows().getFirst();
    }
}
