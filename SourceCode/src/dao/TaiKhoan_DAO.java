package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import connectDB.ConnectDB;
import entity.TaiKhoan;
import entity.TrangThaiTaiKhoan;

/** Đọc và ghi dữ liệu tài khoản trong SQL Server. */
public class TaiKhoan_DAO {

    /**
     * @param tenDangNhap tên đăng nhập
     * @return tài khoản theo tên đăng nhập
     */
    public static TaiKhoan getTaiKhoanTheoTenDangNhap(String tenDangNhap) {
        String sql = "SELECT tenDangNhap, matKhau, trangThai, maNhanVien FROM TaiKhoan WHERE tenDangNhap = ? AND maNhanVien IN (SELECT maNhanVien FROM NhanVien WHERE chucVu IN ('QUAN_LY','LE_TAN','BAC_SI'))";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, tenDangNhap.trim());
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return new TaiKhoan(rs.getString(1), rs.getString(2),
                            TrangThaiTaiKhoan.valueOf(rs.getString(3)), rs.getString(4));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn TaiKhoan", ex);
        }
        return null;
    }

    /**
     * Kiểm tra tên đăng nhập tồn tại.
     * @param tenDangNhap tên đăng nhập
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean kiemTraTenDangNhapTonTai(String tenDangNhap) {
        return getTaiKhoanTheoTenDangNhap(tenDangNhap) != null;
    }

    /**
     * Thêm tài khoản.
     * @param con kết nối JDBC đang dùng
     * @param tk tài khoản
     */
    public static void themTaiKhoan(Connection con, TaiKhoan tk) throws SQLException {
        String sql = "INSERT INTO TaiKhoan (tenDangNhap, matKhau, trangThai, maNhanVien) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, tk.getTenDangNhap().trim());
            pstm.setString(2, tk.getMatKhau());
            pstm.setString(3, tk.getTrangThai() == null ? "HOAT_DONG" : tk.getTrangThai().name());
            pstm.setString(4, tk.getMaNhanVien());
            pstm.executeUpdate();
        }
    }

    /**
     * Cập nhật tài khoản.
     * @param con kết nối JDBC đang dùng
     * @param tk tài khoản
     */
    public static void capNhatTaiKhoan(Connection con, TaiKhoan tk) throws SQLException {
        String sql = "UPDATE TaiKhoan SET matKhau = ?, trangThai = ? WHERE tenDangNhap = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, tk.getMatKhau());
            pstm.setString(2, tk.getTrangThai().name());
            pstm.setString(3, tk.getTenDangNhap());
            pstm.executeUpdate();
        }
    }

    /**
     * Lấy tài khoản theo mã nhân viên.
     * @param maNhanVien mã nhân viên
     * @return tài khoản
     */
    public static TaiKhoan layTaiKhoanTheoMaNhanVien(String maNhanVien) {
        String sql = "SELECT tenDangNhap, matKhau, trangThai, maNhanVien FROM TaiKhoan WHERE maNhanVien = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maNhanVien);
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return new TaiKhoan(rs.getString(1), rs.getString(2),
                            TrangThaiTaiKhoan.valueOf(rs.getString(3)), rs.getString(4));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn TaiKhoan", ex);
        }
        return null;
    }

    /**
     * Khóa/mở không ghi lại mật khẩu từ một bản đọc cũ.
     * @param con kết nối JDBC đang dùng
     * @param cu tài khoản
     * @param moi trạng thái tài khoản mới
     * @return true nếu cập nhật được bản ghi
     */
    public static boolean doiTrangThai(Connection con, TaiKhoan cu, TrangThaiTaiKhoan moi) throws SQLException {
        try (PreparedStatement p = con.prepareStatement(
                "UPDATE TaiKhoan SET trangThai=? WHERE tenDangNhap=? AND maNhanVien=? AND trangThai=?")) {
            p.setString(1, moi.name()); p.setString(2, cu.getTenDangNhap());
            p.setString(3, cu.getMaNhanVien()); p.setString(4, cu.getTrangThai().name());
            return p.executeUpdate() == 1;
        }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private TaiKhoan_DAO() { }
}
