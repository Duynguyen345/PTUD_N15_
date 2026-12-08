package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** Cấp mã và số thứ tự bằng bộ đếm trong giao dịch. */
public class BoDem_DAO {

    /**
     * Tăng bộ đếm và lấy giá trị vừa cấp trong cùng giao dịch.
     * @param con kết nối JDBC đang dùng
     * @param loaiMa nhóm mã dùng chung bộ đếm
     * @param ngay ngày cần xử lý
     * @return giá trị bộ đếm sau khi tăng
     */
    private static int tangGiaTri(Connection con, String loaiMa, LocalDate ngay) throws SQLException {
        if (con.getAutoCommit()) {
            throw new SQLException("Cấp mã phải chạy trong transaction.");
        }
        // Khóa cả vị trí chưa có bộ đếm để hai giao dịch không cùng cấp số đầu tiên.
        String lock = "SELECT giaTri FROM BoDem WITH (UPDLOCK, HOLDLOCK) WHERE loaiMa = ? AND ngay = ?";
        boolean daCo;
        try (PreparedStatement p = con.prepareStatement(lock)) {
            p.setString(1, loaiMa);
            p.setDate(2, Date.valueOf(ngay));
            try (ResultSet rs = p.executeQuery()) {
                daCo = rs.next();
            }
        }
        if (!daCo) {
            String ins = "INSERT INTO BoDem (loaiMa, ngay, giaTri) VALUES (?, ?, 1)";
            try (PreparedStatement p = con.prepareStatement(ins)) {
                p.setString(1, loaiMa);
                p.setDate(2, Date.valueOf(ngay));
                p.executeUpdate();
            }
            return 1;
        }
        String upd = "UPDATE BoDem SET giaTri = giaTri + 1 OUTPUT inserted.giaTri WHERE loaiMa = ? AND ngay = ?";
        try (PreparedStatement p = con.prepareStatement(upd)) {
            p.setString(1, loaiMa);
            p.setDate(2, Date.valueOf(ngay));
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Bộ đếm vừa thay đổi khi cấp mã " + loaiMa);
    }

    /**
     * Cấp mã mới theo quy tắc đánh số của từng loại đối tượng.
     * @param con kết nối JDBC đang dùng
     * @param loaiMa nhóm mã dùng chung bộ đếm
     * @param ngay ngày cần xử lý
     * @return mã vừa được cấp
     */
    public static String layMaMoi(Connection con, String loaiMa, LocalDate ngay) throws SQLException {
        if ("BN".equals(loaiMa)) {
            int so = tangGiaTri(con, "BN", LocalDate.of(1970, 1, 1));
            if (so > 999999) throw new SQLException("Hết dải mã bệnh nhân.");
            return String.format(java.util.Locale.ROOT, "BN%06d", so);
        }
        if (java.util.Set.of("PK", "HD", "LH", "PN", "PC", "KC").contains(loaiMa)) {
            int so = tangGiaTri(con, loaiMa + "-V2", ngay);
            if (so > 99999) throw new SQLException("Hết dải mã " + loaiMa + " trong ngày.");
            return loaiMa + ngay.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                    + String.format(java.util.Locale.ROOT, "%05d", so);
        }
        boolean coNgay = !"DV".equals(loaiMa) && !"TH".equals(loaiMa) && !"NV".equals(loaiMa) && !"HH".equals(loaiMa);
        // Danh mục không mang ngày trong mã, nên dùng một bộ đếm chung qua mọi ngày.
        int n = tangGiaTri(con, loaiMa, coNgay ? ngay : LocalDate.of(1970, 1, 1));
        if (n > 9999) {
            throw new SQLException("Hết dải mã cho loại " + loaiMa + " ngày " + ngay);
        }
        if (coNgay) {
            return String.format("%s%02d%02d%02d%04d", loaiMa, ngay.getYear() % 100,
                    ngay.getMonthValue(), ngay.getDayOfMonth(), n);
        }
        return String.format("%s%04d", loaiMa, n);
    }

    /**
     * Cấp số thứ tự theo ngày bằng bộ đếm riêng của từng phòng khám.
     * @param con kết nối JDBC đang dùng
     * @param ngay ngày cần xử lý
     * @param maPhong mã phòng
     * @return số thứ tự vừa được cấp cho phòng
     */
    public static int laySoThuTuTiepTheo(Connection con, LocalDate ngay, String maPhong) throws SQLException {
        int n = tangGiaTri(con, "STT-" + maPhong, ngay);
        if (n > 9999) {
            throw new SQLException("Hết dải số thứ tự cho phòng " + maPhong + " ngày " + ngay);
        }
        return n;
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private BoDem_DAO() { }
}
