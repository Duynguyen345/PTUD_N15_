package dao;

import connectDB.ConnectDB;
import entity.HangHoa;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/** Đọc và ghi dữ liệu hàng hóa trong SQL Server. */
public final class HangHoa_DAO {
    /** Dùng lớp qua các thành viên tĩnh. */
    private HangHoa_DAO() { }

    /** @return danh sách hàng hóa */
    public static ArrayList<HangHoa> getAllHangHoa() {
        ArrayList<HangHoa> ds = new ArrayList<>();
        String sql = "SELECT maHangHoa, tenHangHoa, donViTinh, soLuongTon, mucTonToiThieu FROM HangHoa ORDER BY maHangHoa";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                ds.add(new HangHoa(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getInt(5)));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn hàng hóa", ex);
        }
        return ds;
    }

    /**
     * Kiểm tra tên hàng hóa có trùng với bản ghi khác.
     * @param maBoQua mã bản ghi hiện tại được bỏ qua khi kiểm tra trùng
     * @param ten tên hiển thị
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean tenDaCo(String maBoQua, String ten) {
        String sql = "SELECT 1 FROM HangHoa WHERE tenHangHoa = ? AND maHangHoa <> ?";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, ten);
            p.setString(2, maBoQua == null ? "" : maBoQua);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi kiểm tra tên hàng hóa", ex);
        }
    }

    /**
     * Tra danh mục theo từ khóa và các tiêu chí lọc.
     * @param tu từ khóa cần tìm
     * @return danh sách hàng hóa
     */
    public static ArrayList<HangHoa> timDanhMuc(String tu) {
        ArrayList<HangHoa> ds = new ArrayList<>();
        if (tu == null || tu.isBlank()) return ds;
        String sql = "SELECT maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu FROM HangHoa"
                + " WHERE maHangHoa COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!'"
                + " OR REPLACE(REPLACE(tenHangHoa,N'Đ',N'D'),N'đ',N'd') COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!'"
                + " ORDER BY tenHangHoa,maHangHoa";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, DieuKienTimKiem.chua(tu.trim()));
            p.setString(2, DieuKienTimKiem.chua(tu.trim()));
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) ds.add(new HangHoa(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getInt(5)));
            }
        } catch (SQLException ex) { throw new RuntimeException("Lỗi tìm hàng hóa", ex); }
        return ds;
    }

    /**
     * Lấy danh sách đơn vị.
     * @return các đơn vị tính của hàng hóa
     */
    public static java.util.List<String> danhSachDonVi() {
        java.util.List<String> ds = new ArrayList<>();
        String sql = "SELECT DISTINCT donViTinh FROM HangHoa WHERE donViTinh IS NOT NULL AND LTRIM(RTRIM(donViTinh)) <> '' ORDER BY donViTinh";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) ds.add(rs.getString(1));
        } catch (SQLException ex) { throw new RuntimeException("Lỗi lấy đơn vị tính", ex); }
        return ds;
    }

    /**
     * So khớp từ khóa với các trường tra cứu của danh mục.
     * @param tu từ khóa cần tìm
     * @param tinhTrangTon tình trạng tồn kho
     * @param donVi đơn vị
     * @return danh sách hàng hóa
     */
    public static ArrayList<HangHoa> timKiemThongMinh(String tu, String tinhTrangTon, String donVi) {
        ArrayList<HangHoa> ds = new ArrayList<>();
        String k = tu == null ? "" : tu.trim();
        String like = k.isEmpty() ? "%" : DieuKienTimKiem.chua(k);
        String tt = tinhTrangTon == null ? "" : tinhTrangTon.trim();
        String dvt = donVi == null ? "" : donVi.trim();
        String sql = "SELECT maHangHoa,tenHangHoa,donViTinh,soLuongTon,mucTonToiThieu FROM HangHoa "
                + "WHERE (?='' OR maHangHoa COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!' "
                + "OR REPLACE(REPLACE(tenHangHoa,N'Đ',N'D'),N'đ',N'd') COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!') "
                + "AND (?='' OR (?='HET_HANG' AND soLuongTon=0) "
                + "OR (?='CAN_BO_SUNG' AND soLuongTon<=mucTonToiThieu) "
                + "OR (?='DU_TON' AND soLuongTon>mucTonToiThieu)) "
                + "AND (?='' OR donViTinh=?) "
                + "ORDER BY CASE WHEN soLuongTon=0 THEN 0 WHEN soLuongTon<=mucTonToiThieu THEN 1 ELSE 2 END, tenHangHoa, maHangHoa";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, k); p.setString(2, like); p.setString(3, like);
            p.setString(4, tt); p.setString(5, tt); p.setString(6, tt); p.setString(7, tt);
            p.setString(8, dvt); p.setString(9, dvt);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) ds.add(new HangHoa(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getInt(5)));
            }
        } catch (SQLException ex) { throw new RuntimeException("Lỗi tìm hàng hóa", ex); }
        return ds;
    }

    /**
     * Thêm hàng hóa.
     * @param con kết nối JDBC đang dùng
     * @param h hàng hóa
     */
    public static void them(Connection con, HangHoa h) throws SQLException {
        String sql = "INSERT INTO HangHoa (maHangHoa, tenHangHoa, donViTinh, soLuongTon, mucTonToiThieu) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, h.getMaHangHoa()); p.setString(2, h.getTenHangHoa());
            p.setString(3, h.getDonViTinh()); p.setInt(4, h.getSoLuongTon());
            p.setInt(5, h.getMucTonToiThieu()); p.executeUpdate();
        }
    }

    /**
     * Kiểm tra mã định danh đã có trong bảng.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean tonTaiMa(Connection con, String ma) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT 1 FROM HangHoa WHERE maHangHoa = ?")) {
            p.setString(1, ma);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        }
    }

    /**
     * Cập nhật hàng hóa.
     * @param con kết nối JDBC đang dùng
     * @param h hàng hóa
     * @return true nếu cập nhật được bản ghi
     */
    public static boolean capNhat(Connection con, HangHoa h) throws SQLException {
        String sql = "UPDATE HangHoa SET tenHangHoa = ?, donViTinh = ?, soLuongTon = ?, mucTonToiThieu = ? WHERE maHangHoa = ?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, h.getTenHangHoa()); p.setString(2, h.getDonViTinh());
            p.setInt(3, h.getSoLuongTon()); p.setInt(4, h.getMucTonToiThieu());
            p.setString(5, h.getMaHangHoa()); return p.executeUpdate() == 1;
        }
    }
}
