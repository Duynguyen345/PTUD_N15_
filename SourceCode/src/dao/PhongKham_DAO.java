package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import connectDB.ConnectDB;
import entity.PhongKham;

/** Đọc và ghi dữ liệu phòng khám trong SQL Server. */
public class PhongKham_DAO {

    /**
     * Khóa bản ghi phòng trong giao dịch để đồng bộ các thao tác điều phối.
     * @param con kết nối JDBC đang dùng
     * @param maPhong mã phòng
     */
    public static void khoaPhong(Connection con, String maPhong) throws SQLException {
        try (PreparedStatement p = con.prepareStatement(
                "SELECT maPhong FROM PhongKham WITH (UPDLOCK,HOLDLOCK) WHERE maPhong=?")) {
            p.setString(1, maPhong);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next())
                    throw new SQLException("Không tìm thấy phòng khám.");
            }
        }
    }

    /** @return danh sách phòng khám */
    public static ArrayList<PhongKham> getAllPhongKham() {
        String sql = "SELECT maPhong, tenPhong, dangNhanBenh, maBacSi FROM PhongKham ORDER BY maPhong";
        ArrayList<PhongKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn PhongKham", ex);
        }
        return ds;
    }

    /**
     * Lấy phòng trạng thái nhận bệnh.
     * @return danh sách phòng khám
     */
    public static ArrayList<PhongKham> layPhongDangNhanBenh() {
        String sql = "SELECT maPhong, tenPhong, dangNhanBenh, maBacSi FROM PhongKham WHERE dangNhanBenh = 1 ORDER BY maPhong";
        ArrayList<PhongKham> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn PhongKham", ex);
        }
        return ds;
    }

    /**
     * Lấy phòng theo mã.
     * @param maPhong mã phòng
     * @return phòng khám
     */
    public static PhongKham layPhongTheoMa(String maPhong) {
        String sql = "SELECT maPhong, tenPhong, dangNhanBenh, maBacSi FROM PhongKham WHERE maPhong = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maPhong);
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn PhongKham", ex);
        }
        return null;
    }

    /**
     * Cập nhật trạng thái nhận bệnh của phòng khám.
     * @param maPhong mã phòng
     * @param dangNhanBenh trạng thái nhận bệnh
     * @return số bản ghi bị tác động
     */
    public static int capNhatNhanBenh(String maPhong, boolean dangNhanBenh) {
        String sql = "UPDATE PhongKham SET dangNhanBenh = ? WHERE maPhong = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setBoolean(1, dangNhanBenh);
            pstm.setString(2, maPhong);
            return pstm.executeUpdate();
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi cập nhật phòng khám", ex);
        }
    }

    /**
     * Chuyển dòng kết quả hiện tại thành phòng khám.
     * @param rs dòng hiện tại của kết quả truy vấn
     * @return phòng khám
     */
    private static PhongKham map(ResultSet rs) throws SQLException {
        return new PhongKham(rs.getString("maPhong"), rs.getString("tenPhong"), rs.getBoolean("dangNhanBenh"),
                rs.getString("maBacSi"));
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private PhongKham_DAO() { }
}
