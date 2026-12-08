package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import connectDB.ConnectDB;
import entity.ChucVu;
import entity.NhanVien;

/** Đọc và ghi dữ liệu nhân viên trong SQL Server. */
public class NhanVien_DAO {

    /** Các cột dùng chung khi đọc dữ liệu. */
    private static final String COLS = "maNhanVien, hoTen, soDienThoai, ngaySinh, gioiTinh, cccd, chucVu, conLamViec";

    /**
     * Chuyển dòng kết quả hiện tại thành nhân viên.
     * @param rs dòng hiện tại của kết quả truy vấn
     * @return nhân viên
     */
    private static NhanVien map(ResultSet rs) throws SQLException {
        NhanVien nv = new NhanVien(rs.getString("maNhanVien"), rs.getString("hoTen"),
                rs.getString("soDienThoai"), rs.getDate("ngaySinh") == null ? null : rs.getDate("ngaySinh").toLocalDate(),
                rs.getObject("gioiTinh") == null ? null : rs.getBoolean("gioiTinh"),
                rs.getString("cccd"), ChucVu.valueOf(rs.getString("chucVu")), rs.getBoolean("conLamViec"));
        return nv;
    }

    /** @return danh sách nhân viên */
    public static ArrayList<NhanVien> getAllNhanVien() {
        String sql = "SELECT " + COLS + " FROM NhanVien WHERE chucVu IN ('QUAN_LY','LE_TAN','BAC_SI') ORDER BY maNhanVien";
        ArrayList<NhanVien> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn NhanVien", ex);
        }
        return ds;
    }

    /**
     * Lấy nhân viên theo mã.
     * @param maNhanVien mã nhân viên
     * @return nhân viên
     */
    public static NhanVien layNhanVienTheoMa(String maNhanVien) {
        String sql = "SELECT " + COLS + " FROM NhanVien WHERE chucVu IN ('QUAN_LY','LE_TAN','BAC_SI') AND maNhanVien = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maNhanVien);
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn NhanVien", ex);
        }
        return null;
    }

    /**
     * Tra danh mục theo từ khóa và các tiêu chí lọc.
     * @param tu từ khóa cần tìm
     * @return danh sách nhân viên
     */
    public static ArrayList<NhanVien> timDanhMuc(String tu) {
        ArrayList<NhanVien> ds = new ArrayList<>();
        if (tu == null || tu.isBlank()) return ds;
        String sql = "SELECT " + COLS + " FROM NhanVien WHERE chucVu IN ('QUAN_LY','LE_TAN','BAC_SI') AND (maNhanVien COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!'"
                + " OR REPLACE(REPLACE(hoTen,N'Đ',N'D'),N'đ',N'd') COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!'"
                + " OR soDienThoai LIKE ? ESCAPE '!')"
                + " ORDER BY hoTen,maNhanVien";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) p.setString(i, DieuKienTimKiem.chua(tu.trim()));
            try (ResultSet rs = p.executeQuery()) { while (rs.next()) ds.add(map(rs)); }
        } catch (SQLException ex) { throw new RuntimeException("Lỗi tìm nhân viên", ex); }
        return ds;
    }

    /**
     * Tra bác sĩ còn làm việc và có tài khoản hoạt động để chọn khi lập phiếu.
     * @return danh sách nhân viên
     */
    public static ArrayList<NhanVien> layDanhSachBacSiHoatDong() {
        String sql = "SELECT nv.maNhanVien, nv.hoTen, nv.soDienThoai, nv.ngaySinh, nv.gioiTinh,"
                + " nv.cccd, nv.chucVu, nv.conLamViec"
                + " FROM NhanVien nv JOIN TaiKhoan tk ON tk.maNhanVien = nv.maNhanVien"
                + " WHERE nv.chucVu = 'BAC_SI' AND nv.conLamViec = 1 AND tk.trangThai = 'HOAT_DONG'"
                + " ORDER BY nv.maNhanVien";
        ArrayList<NhanVien> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn danh sách bác sĩ", ex);
        }
        return ds;
    }

    /**
     * Thêm nhân viên.
     * @param con kết nối JDBC đang dùng
     * @param nv nhân viên
     */
    public static void themNhanVien(Connection con, NhanVien nv) throws SQLException {
        String sql = "INSERT INTO NhanVien (maNhanVien, hoTen, soDienThoai, ngaySinh, gioiTinh, cccd, chucVu, conLamViec)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, nv.getMaNhanVien());
            pstm.setString(2, nv.getHoTen());
            pstm.setString(3, nv.getSoDienThoai());
            pstm.setDate(4, nv.getNgaySinh() == null ? null : Date.valueOf(nv.getNgaySinh()));
            pstm.setObject(5, nv.getGioiTinh());
            pstm.setString(6, nv.getCccd());
            pstm.setString(7, nv.getChucVu().name());
            pstm.setBoolean(8, nv.isConLamViec());
            pstm.executeUpdate();
        }
    }

    /**
     * Kiểm tra mã định danh đã có trong bảng.
     * @param con kết nối JDBC đang dùng
     * @param ma mã định danh cần tra cứu
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean tonTaiMa(Connection con, String ma) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT 1 FROM NhanVien WHERE maNhanVien = ?")) {
            p.setString(1, ma);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        }
    }

    /**
     * Sửa nhân viên.
     * @param con kết nối JDBC đang dùng
     * @param nv nhân viên
     */
    public static void suaNhanVien(Connection con, NhanVien nv) throws SQLException {
        String sql = "UPDATE NhanVien SET hoTen = ?, soDienThoai = ?, ngaySinh = ?, gioiTinh = ?, cccd = ?,"
                + " chucVu = ?, conLamViec = ? WHERE maNhanVien = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, nv.getHoTen());
            pstm.setString(2, nv.getSoDienThoai());
            pstm.setDate(3, nv.getNgaySinh() == null ? null : Date.valueOf(nv.getNgaySinh()));
            pstm.setObject(4, nv.getGioiTinh());
            pstm.setString(5, nv.getCccd());
            pstm.setString(6, nv.getChucVu().name());
            pstm.setBoolean(7, nv.isConLamViec());
            pstm.setString(8, nv.getMaNhanVien());
            if (pstm.executeUpdate() != 1) throw new SQLException("Nhân viên không còn tồn tại.");
        }
    }

    /**
     * Xóa nhân viên.
     * @param con kết nối JDBC đang dùng
     * @param maNhanVien mã nhân viên
     */
    public static void xoaNhanVien(Connection con, String maNhanVien) throws SQLException {
        try (PreparedStatement pstm = con.prepareStatement("DELETE FROM NhanVien WHERE maNhanVien = ?")) {
            pstm.setString(1, maNhanVien);
            if (pstm.executeUpdate() != 1) throw new SQLException("Nhân viên không còn tồn tại.");
        }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private NhanVien_DAO() { }
}
