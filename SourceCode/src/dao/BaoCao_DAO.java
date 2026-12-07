package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import connectDB.ConnectDB;

/** Bao cao thong ke bang SQL GROUP BY (cam nap toan bo ve loc bang Java). Chu file: Duy. */
public class BaoCao_DAO {

    /** Tong so phieu kham theo tung ngay trong khoang. Tra ve Object[]{ngay(LocalDate), tongLuot, hoanTat, chuaHoanTat}. */
    public static ArrayList<Object[]> thongKeLuotKham(java.time.LocalDate tuNgay, java.time.LocalDate denNgay) {
        return thongKeLuotKham(tuNgay, denNgay, null, null, null);
    }

    public static ArrayList<Object[]> thongKeLuotKham(java.time.LocalDate tuNgay, java.time.LocalDate denNgay,
                                                      String maBacSi, String maPhong, String trangThai) {
        String bs = maBacSi == null ? "" : maBacSi.trim();
        String ph = maPhong == null ? "" : maPhong.trim();
        String tt = trangThai == null ? "" : trangThai.trim();
        String sql = "SELECT ngayKham, COUNT(*),"
                + " SUM(CASE WHEN trangThai = 'HOAN_TAT' THEN 1 ELSE 0 END),"
                + " SUM(CASE WHEN trangThai <> 'HOAN_TAT' THEN 1 ELSE 0 END)"
                + " FROM PhieuKham"
                + " WHERE ngayKham >= ? AND ngayKham <= ?"
                + " AND (? = '' OR maNhanVien = ?)"
                + " AND (? = '' OR maPhong = ?)"
                + " AND (? = '' OR trangThai = ?)"
                + " GROUP BY ngayKham ORDER BY ngayKham";
        ArrayList<Object[]> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setDate(1, Date.valueOf(tuNgay));
            pstm.setDate(2, Date.valueOf(denNgay));
            pstm.setString(3, bs); pstm.setString(4, bs);
            pstm.setString(5, ph); pstm.setString(6, ph);
            pstm.setString(7, tt); pstm.setString(8, tt);
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(new Object[]{rs.getDate(1).toLocalDate(), rs.getInt(2), rs.getInt(3), rs.getInt(4)});
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi thống kê lượt khám", ex);
        }
        return ds;
    }

    /** Tan suat dich vu duoc chi dinh trong khoang. Tra ve Object[]{tenDichVu, tongSoLuong, soPhieu}. */
    public static ArrayList<Object[]> thongKeTanSuatDichVu(java.time.LocalDate tuNgay, java.time.LocalDate denNgay) {
        return thongKeTanSuatDichVu(tuNgay, denNgay, null, null, null);
    }

    public static ArrayList<Object[]> thongKeTanSuatDichVu(java.time.LocalDate tuNgay, java.time.LocalDate denNgay,
                                                           String maBacSi, String maPhong, String trangThai) {
        String bs = maBacSi == null ? "" : maBacSi.trim();
        String ph = maPhong == null ? "" : maPhong.trim();
        String tt = trangThai == null ? "" : trangThai.trim();
        String sql = "SELECT dv.tenDichVu, SUM(cd.soLuong), COUNT(DISTINCT cd.maPhieuKham)"
                + " FROM ChiDinhDichVu cd"
                + " JOIN DichVu dv ON dv.maDichVu = cd.maDichVu"
                + " JOIN PhieuKham pk ON pk.maPhieuKham = cd.maPhieuKham"
                + " WHERE pk.ngayKham >= ? AND pk.ngayKham <= ?"
                + " AND (? = '' OR pk.maNhanVien = ?)"
                + " AND (? = '' OR pk.maPhong = ?)"
                + " AND (? = '' OR pk.trangThai = ?)"
                + " GROUP BY dv.tenDichVu"
                + " ORDER BY SUM(cd.soLuong) DESC, COUNT(DISTINCT cd.maPhieuKham) DESC, dv.tenDichVu";
        ArrayList<Object[]> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setDate(1, Date.valueOf(tuNgay));
            pstm.setDate(2, Date.valueOf(denNgay));
            pstm.setString(3, bs); pstm.setString(4, bs);
            pstm.setString(5, ph); pstm.setString(6, ph);
            pstm.setString(7, tt); pstm.setString(8, tt);
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(new Object[]{rs.getString(1), rs.getInt(2), rs.getInt(3)});
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi thống kê tần suất dịch vụ", ex);
        }
        return ds;
    }

    public static java.util.List<String[]> danhSachBacSi() {
        java.util.List<String[]> ds = new ArrayList<>();
        String sql = "SELECT maNhanVien, hoTen FROM NhanVien WHERE chucVu = 'BAC_SI' ORDER BY hoTen, maNhanVien";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) ds.add(new String[]{rs.getString(1), rs.getString(2)});
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi tải danh sách bác sĩ", ex);
        }
        return ds;
    }

    public static java.util.List<String[]> danhSachPhong() {
        java.util.List<String[]> ds = new ArrayList<>();
        String sql = "SELECT maPhong, tenPhong FROM PhongKham ORDER BY maPhong";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) ds.add(new String[]{rs.getString(1), rs.getString(2)});
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi tải danh sách phòng khám", ex);
        }
        return ds;
    }

    private BaoCao_DAO() { }
}
