package dao;

import util.MaThongBao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import connectDB.ConnectDB;
import entity.BenhNhan;
import entity.ChiTietHoaDon;
import entity.DichVu;
import entity.HoaDon;
import entity.NhanVien;

/** Nạp hóa đơn cùng chi tiết bằng một truy vấn, không truy vấn lại từng hóa đơn. */
public class HoaDon_DAO {
    /** Phần truy vấn dùng chung cho các bộ lọc. */
    private static final String SELECT = "SELECT hd.maHoaDon, hd.ngayThu, hd.hinhThucThanhToan,"
            + " hd.daThanhToan, hd.tienKhachDua, hd.maBenhNhan, hd.maNhanVien, hd.maPhieuKham,"
            + " bn.hoTen AS tenBenhNhan, bn.soDienThoai AS bnSdt, nv.hoTen AS tenNhanVien,"
            + " ct.maDichVu, ct.soLuong, ct.donGia, dv.tenDichVu"
            + " FROM HoaDon hd JOIN BenhNhan bn ON bn.maBenhNhan = hd.maBenhNhan"
            + " LEFT JOIN NhanVien nv ON nv.maNhanVien = hd.maNhanVien"
            + " LEFT JOIN ChiTietHoaDon ct ON ct.maHoaDon = hd.maHoaDon"
            + " LEFT JOIN DichVu dv ON dv.maDichVu = ct.maDichVu";

    /**
     * Chuyển dòng kết quả hiện tại thành hóa đơn.
     * @param rs dòng hiện tại của kết quả truy vấn
     * @return hóa đơn
     */
    private static HoaDon map(ResultSet rs) throws SQLException {
        HoaDon hd = new HoaDon(rs.getString("maHoaDon"));
        Timestamp ngayThu = rs.getTimestamp("ngayThu");
        hd.setNgayThu(ngayThu == null ? null : ngayThu.toLocalDateTime());
        hd.setHinhThucThanhToan(rs.getString("hinhThucThanhToan"));
        hd.setTienKhachDua(rs.getBigDecimal("tienKhachDua"));
        hd.setBenhNhan(new BenhNhan(rs.getString("maBenhNhan"), rs.getString("tenBenhNhan"),
                rs.getString("bnSdt"), null, null, null, null));
        NhanVien nv = new NhanVien(rs.getString("maNhanVien"));
        nv.setHoTen(rs.getString("tenNhanVien"));
        hd.setNhanVien(nv);
        hd.setMaPhieuKham(rs.getString("maPhieuKham"));
        if (hd.getPhieuKham() != null) {
            hd.getPhieuKham().setBenhNhan(hd.getBenhNhan());
        }
        return hd;
    }

    /**
     * Gắn tham số và đọc các dòng kết quả của câu truy vấn.
     * @param dieuKien điều kiện
     * @param sapXep sắp xếp
     * @param thamSo tham số
     * @return danh sách hóa đơn
     */
    private static ArrayList<HoaDon> truyVan(String dieuKien, String sapXep, Object... thamSo) {
        Map<String, HoaDon> hoaDons = new LinkedHashMap<>();
        Map<String, Boolean> daThanhToan = new LinkedHashMap<>();
        Connection con = ConnectDB.getInstance().getConnection();
        String sql = SELECT + " WHERE " + dieuKien + " ORDER BY " + sapXep + ", ct.maDichVu";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            for (int i = 0; i < thamSo.length; i++) {
                pstm.setObject(i + 1, thamSo[i]);
            }
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    String ma = rs.getString("maHoaDon");
                    HoaDon hd = hoaDons.get(ma);
                    if (hd == null) {
                        hd = map(rs);
                        hoaDons.put(ma, hd);
                        daThanhToan.put(ma, rs.getBoolean("daThanhToan"));
                    }
                    if (rs.getString("maDichVu") != null) {
                        ChiTietHoaDon ct = new ChiTietHoaDon(ma, rs.getString("maDichVu"),
                                rs.getInt("soLuong"), rs.getBigDecimal("donGia"));
                        DichVu dv = new DichVu(rs.getString("maDichVu"));
                        dv.setTenDichVu(rs.getString("tenDichVu"));
                        ct.setDichVu(dv);
                        hd.themChiTiet(ct);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException(MaThongBao.TB09, ex);
        }
        // Khôi phục trạng thái sau khi nạp xong chi tiết, tránh tổng tiền bằng 0.
        hoaDons.forEach((ma, hd) -> hd.setDaThanhToan(daThanhToan.get(ma)));
        return new ArrayList<>(hoaDons.values());
    }

    /**
     * Thêm hóa đơn.
     * @param con kết nối JDBC đang dùng
     * @param hd hóa đơn
     */
    public static void themHoaDon(Connection con, HoaDon hd) throws SQLException {
        String sql = "INSERT INTO HoaDon (maHoaDon, ngayThu, hinhThucThanhToan, daThanhToan, tienKhachDua,"
                + " maBenhNhan, maNhanVien, maPhieuKham) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, hd.getMaHoaDon());
            pstm.setTimestamp(2, Timestamp.valueOf(hd.getNgayThu()));
            pstm.setString(3, hd.getHinhThucThanhToan());
            pstm.setBoolean(4, hd.isDaThanhToan());
            pstm.setBigDecimal(5, hd.getTienKhachDua());
            pstm.setString(6, hd.getMaBenhNhan());
            pstm.setString(7, hd.getMaNhanVien());
            pstm.setString(8, hd.getMaPhieuKham());
            pstm.executeUpdate();
        }
    }

    /**
     * Bỏ qua mã đã có khi bộ đếm chưa đồng bộ với dữ liệu hóa đơn cũ.
     * @param con kết nối JDBC đang dùng
     * @param maHoaDon mã hóa đơn
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean tonTaiMa(Connection con, String maHoaDon) throws SQLException {
        String sql = "SELECT 1 FROM HoaDon WHERE maHoaDon = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maHoaDon);
            try (ResultSet rs = pstm.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Lấy hóa đơn theo mã.
     * @param maHoaDon mã hóa đơn
     * @return hóa đơn
     */
    public static HoaDon layHoaDonTheoMa(String maHoaDon) {
        var ds = truyVan("hd.maHoaDon = ?", "hd.maHoaDon", maHoaDon);
        return ds.isEmpty() ? null : ds.getFirst();
    }

    /**
     * Hóa đơn phí khám đã thu, chưa được dùng để lập phiếu.
     * @param maBenhNhan mã bệnh nhân
     * @return hóa đơn
     */
    public static HoaDon layHoaDonPhiChuaDungTheoBN(String maBenhNhan) {
        String dieuKien = "hd.maHoaDon = (SELECT TOP 1 h.maHoaDon FROM HoaDon h"
                + " WHERE h.maBenhNhan = ? AND h.daThanhToan = 1 AND h.maPhieuKham IS NULL"
                + " AND EXISTS (SELECT 1 FROM ChiTietHoaDon c"
                + " WHERE c.maHoaDon = h.maHoaDon AND c.maDichVu = 'DV0001')"
                + " AND NOT EXISTS (SELECT 1 FROM PhieuKham p WHERE p.maHoaDonPhiKham = h.maHoaDon)"
                + " ORDER BY h.ngayThu DESC, h.maHoaDon DESC)";
        var ds = truyVan(dieuKien, "hd.maHoaDon", maBenhNhan);
        return ds.isEmpty() ? null : ds.getFirst();
    }

    /**
     * Lấy hóa đơn theo phiếu.
     * @param maPhieuKham mã phiếu khám
     * @return hóa đơn
     */
    public static HoaDon layHoaDonTheoPhieu(String maPhieuKham) {
        var ds = truyVan("hd.maPhieuKham = ?", "hd.maHoaDon", maPhieuKham);
        return ds.isEmpty() ? null : ds.getFirst();
    }

    /**
     * Lấy hóa đơn đã thu hôm nay.
     * @param homNay hôm nay
     * @return danh sách hóa đơn
     */
    public static ArrayList<HoaDon> layHoaDonDaThuHomNay(LocalDate homNay) {
        return truyVan("hd.daThanhToan = 1 AND hd.ngayThu >= ? AND hd.ngayThu < ?",
                "hd.ngayThu, hd.maHoaDon", Timestamp.valueOf(homNay.atStartOfDay()),
                Timestamp.valueOf(homNay.plusDays(1).atStartOfDay()));
    }

    /**
     * Khoảng thời gian của ca, kể cả ca qua nửa đêm.
     * @param tu thời điểm bắt đầu
     * @param den thời điểm kết thúc
     * @return danh sách hóa đơn
     */
    public static ArrayList<HoaDon> layHoaDonTrongKhoang(LocalDateTime tu, LocalDateTime den) {
        return truyVan("hd.daThanhToan = 1 AND hd.ngayThu >= ? AND hd.ngayThu <= ?",
                "hd.ngayThu, hd.maHoaDon", Timestamp.valueOf(tu), Timestamp.valueOf(den));
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private HoaDon_DAO() {
    }
}
