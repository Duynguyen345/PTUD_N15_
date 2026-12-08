package dao;

import util.MaThongBao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import entity.ChiTietHoaDon;

/** Đọc và ghi dữ liệu chi tiết hóa đơn trong SQL Server. */
public class ChiTietHoaDon_DAO {

    /**
     * Thêm chi tiết.
     * @param con kết nối JDBC đang dùng
     * @param ct chi tiết hóa đơn
     */
    public static void themChiTiet(Connection con, ChiTietHoaDon ct) throws SQLException {
        String sql = "INSERT INTO ChiTietHoaDon (maHoaDon, maDichVu, soLuong, donGia, thanhTien)"
                + " VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, ct.getMaHoaDon());
            pstm.setString(2, ct.getMaDichVu());
            pstm.setInt(3, ct.getSoLuong());
            pstm.setBigDecimal(4, ct.getDonGia());
            pstm.setBigDecimal(5, ct.getThanhTien());
            pstm.executeUpdate();
        }
    }

    //Ghép thông tin bệnh nhân/dịch vụ với hóa đơn để đưa vào mẫu xem và in.
    /**
     * Lấy chi tiết theo hóa đơn.
     * @param maHoaDon mã hóa đơn
     * @return danh sách chi tiết hóa đơn
     */
    public static ArrayList<ChiTietHoaDon> layChiTietTheoHoaDon(String maHoaDon) {
        String sql = "SELECT ct.maHoaDon, ct.maDichVu, ct.soLuong, ct.donGia, ct.thanhTien, dv.tenDichVu"
                + " FROM ChiTietHoaDon ct JOIN DichVu dv ON dv.maDichVu = ct.maDichVu WHERE ct.maHoaDon = ?";
        ArrayList<ChiTietHoaDon> ds = new ArrayList<>();
        Connection con = connectDB.ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maHoaDon);
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ChiTietHoaDon ct = new ChiTietHoaDon(rs.getString(1), rs.getString(2), rs.getInt(3),
                            rs.getBigDecimal(4));
                    // Liên kết của phiếu với các thực thể liên quan. (Gop y GV P2-2): chi tiet hoa don gan DichVu
                    entity.DichVu dv = new entity.DichVu(rs.getString(2));
                    dv.setTenDichVu(rs.getString(6));
                    ct.setDichVu(dv);
                    ds.add(ct);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException(MaThongBao.TB09, ex);
        }
        return ds;
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private ChiTietHoaDon_DAO() {
    }
}
