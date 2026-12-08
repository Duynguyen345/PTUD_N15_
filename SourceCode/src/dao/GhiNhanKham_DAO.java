package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import connectDB.ConnectDB;
import entity.GhiNhanKham;
import entity.KeHoachDieuTri;
import entity.NhanVien;
import entity.PhieuKham;

/** Đọc và ghi dữ liệu ghi nhận khám trong SQL Server. */
public class GhiNhanKham_DAO {
    /**
     * Tra các ghi nhận lâm sàng thuộc cùng phiếu khám.
     * @param ma mã định danh cần tra cứu
     * @return danh sách ghi nhận khám
     */
    public static List<GhiNhanKham> layTheoPhieu(String ma) {
        return layTheoDieuKien("g.maPhieuKham=?", ma);
    }

    /**
     * Lấy theo kế hoạch.
     * @param ma mã định danh cần tra cứu
     * @return danh sách ghi nhận khám
     */
    public static List<GhiNhanKham> layTheoKeHoach(String ma) {
        return layTheoDieuKien("g.maHangMuc IN (SELECT maHangMuc FROM HangMucDieuTri WHERE maKeHoach=?)", ma);
    }

    /**
     * Tra các lần ghi nhận điều trị trên răng được chọn.
     * @param benhNhan bệnh nhân
     * @param rang mã răng hoặc vị trí điều trị
     * @return danh sách ghi nhận khám
     */
    public static List<GhiNhanKham> lichSuRang(String benhNhan, String rang) {
        return layTheoDieuKien("g.maPhieuKham IN (SELECT maPhieuKham FROM PhieuKham WHERE maBenhNhan=?)"
                + " AND g.maGhiNhan IN (SELECT maGhiNhan FROM GhiNhanRang WHERE soRang=?)", benhNhan, rang);
    }

    /**
     * Lấy theo điều kiện.
     * @param dieuKien điều kiện
     * @param thamSo tham số
     * @return danh sách ghi nhận khám
     */
    private static List<GhiNhanKham> layTheoDieuKien(String dieuKien, String... thamSo) {
        String sql = "SELECT g.maGhiNhan,g.maPhieuKham,g.phamVi,g.viTriKhac,g.chanDoan,g.noiDung,g.ketQua,g.trangThai,"
                + "g.maNhanVien,n.hoTen,g.thoiDiem,r.soRang,g.maHangMuc,g.ngayThucHien FROM GhiNhanKham g JOIN NhanVien n ON n.maNhanVien=g.maNhanVien"
                + " LEFT JOIN GhiNhanRang r ON r.maGhiNhan=g.maGhiNhan WHERE " + dieuKien
                + " ORDER BY g.thoiDiem,g.maGhiNhan,r.soRang";
        Map<String, GhiNhanKham> ds = new LinkedHashMap<>();
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            for (int i = 0; i < thamSo.length; i++)
                p.setString(i + 1, thamSo[i]);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("maGhiNhan");
                    GhiNhanKham g = ds.get(id);
                    if (g == null) {
                        g = new GhiNhanKham(id);
                        g.setPhieuKham(new PhieuKham(rs.getString("maPhieuKham")));
                        g.setPhamVi(GhiNhanKham.PhamVi.valueOf(rs.getString("phamVi")));
                        g.setViTriKhac(rs.getString("viTriKhac"));
                        g.setChanDoan(rs.getString("chanDoan"));
                        g.setNoiDung(rs.getString("noiDung"));
                        g.setKetQua(rs.getString("ketQua"));
                        g.setTrangThai(GhiNhanKham.TrangThai.valueOf(rs.getString("trangThai")));
                        NhanVien nv = new NhanVien(rs.getString("maNhanVien"));
                        nv.setHoTen(rs.getString("hoTen"));
                        g.setNguoiGhi(nv);
                        g.setThoiDiem(rs.getTimestamp("thoiDiem").toLocalDateTime());
                        if (rs.getString("maHangMuc") != null)
                            g.setHangMuc(new KeHoachDieuTri.HangMuc(rs.getString("maHangMuc")));
                        if (rs.getTimestamp("ngayThucHien") != null)
                            g.setNgayThucHien(rs.getTimestamp("ngayThucHien").toLocalDateTime());
                        ds.put(id, g);
                    }
                    String rang = rs.getString("soRang");
                    if (rang != null) {
                        Set<String> rangMoi = new LinkedHashSet<>(g.getDsRang());
                        rangMoi.add(rang);
                        g.setDsRang(rangMoi);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc ghi nhận khám", ex);
        }
        return new ArrayList<>(ds.values());
    }

    /**
     * Lưu ghi nhận khám.
     * @param con kết nối JDBC đang dùng
     * @param id mã định danh cần tra cứu
     * @param maPhieu mã phiếu khám
     * @param maBacSi mã bác sĩ
     * @param g ghi nhận khám
     * @param moi dữ liệu sau khi sửa
     */
    public static void luu(Connection con, String id, String maPhieu, String maBacSi, GhiNhanKham g, boolean moi)
            throws SQLException {
        String sql = moi
                ? "INSERT INTO GhiNhanKham(phamVi,viTriKhac,chanDoan,noiDung,ketQua,trangThai,maNhanVien,thoiDiem,maGhiNhan,maPhieuKham,maHangMuc,ngayThucHien) VALUES(?,?,?,?,?,?,?,SYSDATETIME(),?,?,?,?)"
                : "UPDATE GhiNhanKham SET phamVi=?,viTriKhac=?,chanDoan=?,noiDung=?,ketQua=?,trangThai=?,maNhanVien=?,thoiDiem=SYSDATETIME() WHERE maGhiNhan=? AND maPhieuKham=?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, g.getPhamVi().name());
            p.setString(2, g.getViTriKhac());
            p.setString(3, g.getChanDoan());
            p.setString(4, g.getNoiDung());
            p.setString(5, g.getKetQua());
            p.setString(6, g.getTrangThai().name());
            p.setString(7, maBacSi);
            p.setString(8, id);
            p.setString(9, maPhieu);
            if (moi) {
                p.setString(10, g.getHangMuc() == null ? null : g.getHangMuc().getMaHangMuc());
                p.setObject(11, g.getNgayThucHien());
            }
            if (p.executeUpdate() != 1)
                throw new SQLException(util.MaThongBao.BS05);
        }
        if (!moi)
            try (PreparedStatement p = con.prepareStatement(
                    "UPDATE GhiNhanKham SET maHangMuc=?,ngayThucHien=? WHERE maGhiNhan=? AND maPhieuKham=?")) {
                p.setString(1, g.getHangMuc() == null ? null : g.getHangMuc().getMaHangMuc());
                p.setObject(2, g.getNgayThucHien());
                p.setString(3, id);
                p.setString(4, maPhieu);
                p.executeUpdate();
            }
        try (PreparedStatement p = con.prepareStatement("DELETE FROM GhiNhanRang WHERE maGhiNhan=?")) {
            p.setString(1, id);
            p.executeUpdate();
        }
        try (PreparedStatement p = con.prepareStatement("INSERT INTO GhiNhanRang(maGhiNhan,soRang) VALUES(?,?)")) {
            for (String rang : g.getDsRang()) {
                p.setString(1, id);
                p.setString(2, rang);
                p.addBatch();
            }
            p.executeBatch();
        }
    }

    /**
     * Xóa ghi nhận khám.
     * @param con kết nối JDBC đang dùng
     * @param id mã định danh cần tra cứu
     * @param maPhieu mã phiếu khám
     */
    public static void xoa(Connection con, String id, String maPhieu) throws SQLException {
        try (PreparedStatement p = con.prepareStatement(
                "DELETE r FROM GhiNhanRang r JOIN GhiNhanKham g ON g.maGhiNhan=r.maGhiNhan WHERE g.maGhiNhan=? AND g.maPhieuKham=?")) {
            p.setString(1, id);
            p.setString(2, maPhieu);
            p.executeUpdate();
        }
        try (PreparedStatement p = con
                .prepareStatement("DELETE FROM GhiNhanKham WHERE maGhiNhan=? AND maPhieuKham=?")) {
            p.setString(1, id);
            p.setString(2, maPhieu);
            p.executeUpdate();
        }
    }

    /**
     * Bản chụp trước sửa gồm dữ liệu chuyên môn và chi tiết; không chụp mật khẩu/hồ sơ ngoài phiếu.
     * @param con kết nối JDBC đang dùng
     * @param maPhieu mã phiếu khám
     * @param maBacSi mã bác sĩ
     * @param thaoTac thao tác
     * @param lyDo lý do
     * @param boSung bổ sung
     */
    public static void ghiNhatKy(Connection con, String maPhieu, String maBacSi, String thaoTac, String lyDo,
            String boSung) throws SQLException {
        String sql = "INSERT INTO NhatKyBenhAn(maPhieuKham,maNhanVien,thaoTac,lyDo,noiDung) SELECT ?,?,?,?,"
                + "CONVERT(nvarchar(max),(SELECT pk.maPhieuKham,pk.chanDoan,pk.ketQuaDieuTri,pk.phacDieuTri,pk.ngayHenTiep,pk.trangThai,pk.phienBan,"
                + "pk.trieuChung,pk.khamLamSang,pk.tienSuTaiLanKham,pk.diUngTaiLanKham,pk.thuocDangDung,pk.danDo,pk.chanDoanSoBo,pk.ghiChuThuocTuMua,"
                + "(SELECT g.maGhiNhan,g.maHangMuc,g.ngayThucHien,g.phamVi,g.viTriKhac,g.chanDoan,g.noiDung,g.ketQua,g.trangThai,g.maNhanVien,g.thoiDiem,"
                + "(SELECT r.soRang FROM GhiNhanRang r WHERE r.maGhiNhan=g.maGhiNhan FOR XML PATH('rang'),TYPE)"
                + " FROM GhiNhanKham g WHERE g.maPhieuKham=pk.maPhieuKham FOR XML PATH('ghiNhan'),TYPE),"
                + "(SELECT cd.maDichVu,cd.tenDichVu,cd.soLuong,cd.donGia,cd.soRang,cd.maHangMuc,cd.maGhiNhan,(SELECT l.maGhiNhan FROM ChiDinhGhiNhan l WHERE l.maPhieuKham=cd.maPhieuKham AND l.maDichVu=cd.maDichVu FOR XML PATH('lienKet'),TYPE) FROM ChiDinhDichVu cd WHERE cd.maPhieuKham=pk.maPhieuKham FOR XML PATH('dichVu'),TYPE),"
                + "(SELECT ct.maThuoc,ct.tenThuoc,ct.donViTinh,ct.soLuong,ct.ghiChuCapThuoc,ct.hamLuongDangDung,ct.lieuMoiLan,ct.duongDung,ct.soLanNgay,ct.soNgay,ct.buoiDung,ct.chanDoanLienQuan,ct.ngayKe FROM ChiTietCapThuoc ct WHERE ct.maPhieuKham=pk.maPhieuKham FOR XML PATH('thuoc'),TYPE),"
                + "? AS boSung FROM PhieuKham pk WHERE pk.maPhieuKham=? FOR XML PATH('phieu'),TYPE))";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, maPhieu);
            p.setString(2, maBacSi);
            p.setString(3, thaoTac);
            p.setString(4, lyDo);
            p.setString(5, boSung);
            p.setString(6, maPhieu);
            p.executeUpdate();
        }
    }

    /**
     * Lấy nhật ký.
     * @param maPhieu mã phiếu khám
     * @return các mục nhật ký của phiếu khám
     */
    public static List<String> layNhatKy(String maPhieu) {
        List<String> ds = new ArrayList<>();
        String sql = "SELECT nk.thoiDiem,n.hoTen,nk.thaoTac,nk.lyDo,nk.noiDung FROM NhatKyBenhAn nk JOIN NhanVien n ON n.maNhanVien=nk.maNhanVien WHERE nk.maPhieuKham=? ORDER BY nk.maNhatKy";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, maPhieu);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next())
                    ds.add(rs.getTimestamp(1) + " · " + rs.getString(2) + " · " + rs.getString(3) + "\nLý do: "
                            + Objects.toString(rs.getString(4), "") + "\n" + rs.getString(5));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc nhật ký bệnh án", ex);
        }
        return ds;
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private GhiNhanKham_DAO() {
    }
}
