package dao;

import entity.ChiDinhDichVu;
import entity.DieuTriRang;
import java.sql.Connection;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DieuTriRang_DAO {
    private DieuTriRang_DAO() {}
    public static void xoa(Connection c, String phieu) throws SQLException {
        Sql.update(c, "DELETE TienTrinhDieuTri WHERE maPhieuKham=?", phieu);
        Sql.update(c, "DELETE ChiTietDieuTriRang WHERE maPhieuKham=?", phieu);
    }
    public static void luu(Connection c, ChiDinhDichVu d) throws SQLException {
        for (var r : d.getChiTietRang().values()) {
            Sql.update(c, "INSERT ChiTietDieuTriRang(maPhieuKham,maDichVu,soRang,donGia,tinhTrang,trangThai,maKeHoach) VALUES(?,?,?,?,?,?,?)", d.getMaPhieuKham(),
                    d.getMaDichVu(), r.getRang(), r.getGia(), r.getTinhTrang(), r.getTrangThai().name(),r.getMaKeHoach());
            int thuTu = 0;
            for (var t : r.getTienTrinh())
                Sql.update(c, "INSERT TienTrinhDieuTri(id,maPhieuKham,maDichVu,soRang,ngay,maBacSi,nguoiGhi,ghiChu,trangThai,thuTu) VALUES(?,?,?,?,?,?,?,?,?,?)", t.id(), d.getMaPhieuKham(),
                        d.getMaDichVu(), r.getRang(), t.ngay(), t.bacSi(), t.nguoiGhi(), t.ghiChu(), t.trangThai().name(), ++thuTu);
        }
    }
    public static void nap(Connection c, String phieu, List<ChiDinhDichVu> ds) throws SQLException {
        for (var row : Sql.query(c, "SELECT maDichVu,soRang,donGia,tinhTrang,trangThai,maKeHoach FROM ChiTietDieuTriRang WHERE maPhieuKham=? ORDER BY maDichVu,soRang", phieu).rows()) {
            var d = ds.stream().filter(v -> v.getMaDichVu().equals(row.get(0))).findFirst().orElseThrow();
            d.setChiTietDaLuu(true);
            var r = new DieuTriRang(row.get(1), new BigDecimal(row.get(2)));
            r.setTinhTrang(row.get(3));
            r.setTrangThai(DieuTriRang.TrangThai.valueOf(row.get(4)));
            r.setMaKeHoach(row.get(5));
            d.getChiTietRang().put(r.getRang(), r);
        }
        for (var row : Sql.query(c, "SELECT id,maDichVu,soRang,ngay,maBacSi,nguoiGhi,ghiChu,trangThai FROM TienTrinhDieuTri WHERE maPhieuKham=? ORDER BY maDichVu,soRang,thuTu", phieu).rows()) {
            var d = ds.stream().filter(v -> v.getMaDichVu().equals(row.get(1))).findFirst().orElseThrow();
            d.getChiTietRang().get(row.get(2)).getTienTrinh().add(new DieuTriRang.TienTrinh(row.get(0),
                    LocalDate.parse(row.get(3)), row.get(4), row.get(5), row.get(6), DieuTriRang.TrangThai.valueOf(row.get(7))));
        }
        // Giá chi tiết đã phát hành trước bản 037 có ưu tiên hơn giá gộp của chỉ định.
        for (var row : Sql.query(c, "SELECT d.maDichVu,COALESCE(d.soRang,''),d.donGia*d.soLuong FROM DongDieuTri d JOIN HoaDon h ON h.maHoaDon=d.maHoaDon WHERE h.maPhieuKham=? ORDER BY d.id",phieu).rows()) {
            var d=ds.stream().filter(v->v.getMaDichVu().equals(row.get(0))).findFirst().orElse(null);
            if(d==null || d.getChiTietRang().containsKey(row.get(1))) continue;
            var r=new DieuTriRang(row.get(1),new BigDecimal(row.get(2)));
            r.setMaKeHoach(java.util.UUID.nameUUIDFromBytes((phieu+"/"+row.get(0)+"/"+row.get(1)).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());
            r.setTrangThai(DieuTriRang.TrangThai.XONG);
            d.getChiTietRang().put(r.getRang(),r);
        }
    }
}
