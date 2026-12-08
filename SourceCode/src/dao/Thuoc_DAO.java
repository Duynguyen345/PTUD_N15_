package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import connectDB.ConnectDB;
import entity.Thuoc;

/** Tra thông tin thuốc theo mã để lập đơn hoặc đọc chi tiết cấp thuốc. */
public class Thuoc_DAO {

    /** @return danh sách thuốc */
    public static ArrayList<Thuoc> getAllThuoc() {
        String sql = "SELECT maThuoc, tenThuoc, donViTinh FROM Thuoc ORDER BY tenThuoc";
        ArrayList<Thuoc> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(new Thuoc(rs.getString(1), rs.getString(2), rs.getString(3)));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn Thuoc", ex);
        }
        return ds;
    }

    /**
     * Lấy thuốc theo mã.
     * @param maThuoc mã thuốc
     * @return thuốc
     */
    public static Thuoc layThuocTheoMa(String maThuoc) {
        String sql = "SELECT maThuoc, tenThuoc, donViTinh FROM Thuoc WHERE maThuoc = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maThuoc);
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return new Thuoc(rs.getString(1), rs.getString(2), rs.getString(3));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn Thuoc", ex);
        }
        return null;
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private Thuoc_DAO() { }
}
