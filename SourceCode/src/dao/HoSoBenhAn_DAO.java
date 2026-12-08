package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import connectDB.ConnectDB;
import entity.HoSoBenhAn;

/** Đọc và ghi dữ liệu hồ sơ bệnh án trong SQL Server. */
public class HoSoBenhAn_DAO {

    /**
     * Lấy theo bệnh nhân.
     * @param maBenhNhan mã bệnh nhân
     * @return hồ sơ bệnh án
     */
    public static HoSoBenhAn layTheoBenhNhan(String maBenhNhan) {
        return layTheoBenhNhan(ConnectDB.getInstance().getConnection(), maBenhNhan);
    }

    /**
     * Lấy theo bệnh nhân.
     * @param con kết nối JDBC đang dùng
     * @param maBenhNhan mã bệnh nhân
     * @return hồ sơ bệnh án
     */
    public static HoSoBenhAn layTheoBenhNhan(Connection con, String maBenhNhan) {
        String sql = "SELECT maHoSo, tienSuBenhLy, ghiChuChuyenMon, maBenhNhan FROM HoSoBenhAn WITH (UPDLOCK,HOLDLOCK) WHERE maBenhNhan = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maBenhNhan);
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return new HoSoBenhAn(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn HoSoBenhAn", ex);
        }
        return null;
    }

    /**
     * Thêm hồ sơ.
     * @param con kết nối JDBC đang dùng
     * @param hs hồ sơ bệnh án
     */
    public static void themHoSo(Connection con, HoSoBenhAn hs) throws SQLException {
        String sql = "INSERT INTO HoSoBenhAn (maHoSo, tienSuBenhLy, ghiChuChuyenMon, maBenhNhan) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, hs.getMaHoSo());
            pstm.setString(2, hs.getTienSuBenhLy());
            pstm.setString(3, hs.getGhiChuChuyenMon());
            pstm.setString(4, hs.getMaBenhNhan());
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
        try (PreparedStatement p = con.prepareStatement("SELECT 1 FROM HoSoBenhAn WHERE maHoSo = ?")) {
            p.setString(1, ma);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private HoSoBenhAn_DAO() {
    }
}
