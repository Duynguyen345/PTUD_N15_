package dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import connectDB.ConnectDB;
import entity.BenhNhan;

/** Đọc và ghi dữ liệu bệnh nhân trong SQL Server. */
public class BenhNhan_DAO {

    /** Các cột dùng chung khi đọc dữ liệu. */
    private static final String COLS = "maBenhNhan, hoTen, soDienThoai, cccd, ngaySinh, diaChi, tienSuDiUng, gioiTinh";

    /**
     * Chuyển dòng kết quả hiện tại thành bệnh nhân.
     * @param rs dòng hiện tại của kết quả truy vấn
     * @return bệnh nhân
     */
    private static BenhNhan map(ResultSet rs) throws SQLException {
        BenhNhan bn = new BenhNhan(rs.getString("maBenhNhan"), rs.getString("hoTen"), rs.getString("soDienThoai"),
                rs.getString("cccd"), rs.getDate("ngaySinh").toLocalDate(), rs.getString("diaChi"),
                rs.getString("tienSuDiUng"));
        bn.setGioiTinh(rs.getString("gioiTinh"));
        return bn;
    }
    /**
     * Tìm theo tên, giới hạn số dòng ngay tại SQL.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param gioiHan số kết quả tối đa
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> timBenhNhanTheoTen(String tuKhoa, int gioiHan) {
        String sql = "SELECT " + COLS + " FROM BenhNhan"
                + " WHERE hoTen COLLATE Latin1_General_CI_AI LIKE ?"
                + " ORDER BY maBenhNhan DESC OFFSET 0 ROWS FETCH NEXT ? ROWS ONLY";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, "%" + tuKhoa.trim() + "%");
            pstm.setInt(2, Math.max(1, gioiHan));
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Loi tim benh nhan theo ten", ex);
        }
        return ds;
    }

    /**
     * Thêm bệnh nhân.
     * @param con kết nối JDBC đang dùng
     * @param bn bệnh nhân
     */
    public static void themBenhNhan(Connection con, BenhNhan bn) throws SQLException {
        String sql = "INSERT INTO BenhNhan (maBenhNhan, hoTen, soDienThoai, cccd, ngaySinh, diaChi, tienSuDiUng, gioiTinh)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, bn.getMaBenhNhan());
            pstm.setString(2, bn.getHoTen());
            pstm.setString(3, bn.getSoDienThoai());
            pstm.setString(4, bn.getCccd());
            pstm.setDate(5, Date.valueOf(bn.getNgaySinh()));
            pstm.setString(6, bn.getDiaChi());
            pstm.setString(7, bn.getTienSuDiUng());
            pstm.setString(8,bn.getGioiTinh());
            pstm.executeUpdate();
        }
    }

    /**
     * Kiểm tra mã trong cùng transaction cấp mã để bỏ qua các mã đã có từ dữ liệu seed/cũ.
     * @param con kết nối JDBC đang dùng
     * @param maBenhNhan mã bệnh nhân
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean tonTaiMa(Connection con, String maBenhNhan) throws SQLException {
        String sql = "SELECT 1 FROM BenhNhan WHERE maBenhNhan = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maBenhNhan);
            try (ResultSet rs = pstm.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Sửa bệnh nhân.
     * @param con kết nối JDBC đang dùng
     * @param bn bệnh nhân
     */
    public static void suaBenhNhan(Connection con, BenhNhan bn) throws SQLException {
        String sql = "UPDATE BenhNhan SET hoTen = ?, soDienThoai = ?, cccd = ?, ngaySinh = ?, diaChi = ?,"
                + " tienSuDiUng = ?, gioiTinh=? WHERE maBenhNhan = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, bn.getHoTen());
            pstm.setString(2, bn.getSoDienThoai());
            pstm.setString(3, bn.getCccd());
            pstm.setDate(4, Date.valueOf(bn.getNgaySinh()));
            pstm.setString(5, bn.getDiaChi());
            pstm.setString(6, bn.getTienSuDiUng());
            pstm.setString(7,bn.getGioiTinh());
            pstm.setString(8, bn.getMaBenhNhan());
            pstm.executeUpdate();
        }
    }

    /** @return danh sách hồ sơ bệnh nhân trong kho dữ liệu */
    public static ArrayList<BenhNhan> getAllBenhNhan() {
        String sql = "SELECT " + COLS + " FROM BenhNhan ORDER BY maBenhNhan DESC";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn BenhNhan", ex);
        }
        return ds;
    }

    /**
     * Lấy bệnh nhân theo mã.
     * @param maBenhNhan mã bệnh nhân
     * @return bệnh nhân
     */
    public static BenhNhan layBenhNhanTheoMa(String maBenhNhan) {
        String sql = "SELECT " + COLS + " FROM BenhNhan WHERE maBenhNhan = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maBenhNhan.trim());
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn BenhNhan", ex);
        }
        return null;
    }

    /**
     * Lấy bệnh nhân theo số điện thoại.
     * @param soDienThoai số điện thoại liên hệ
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> layBenhNhanTheoSDT(String soDienThoai) {
        String sql = "SELECT " + COLS + " FROM BenhNhan WHERE soDienThoai = ?";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, soDienThoai.trim());
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(map(rs));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn BenhNhan", ex);
        }
        return ds;
    }

    /**
     * Tra tên bệnh nhân tại SQL Server, bỏ qua khác biệt về dấu và chữ hoa.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> timBenhNhanTheoTen(String tuKhoa) {
        String sql = "SELECT " + COLS + " FROM BenhNhan"
                + " WHERE hoTen COLLATE Latin1_General_CI_AI LIKE ? ORDER BY maBenhNhan DESC";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, "%" + tuKhoa.trim() + "%");
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Loi tim benh nhan theo ten", ex);
        }
        return ds;
    }

    /**
     * Gợi ý hồ sơ theo mã, số điện thoại hoặc tên và giới hạn số dòng ngay tại SQL Server.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param gioiHan số kết quả tối đa
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> goiYBenhNhan(String tuKhoa, int gioiHan) {
        String sql = "SELECT " + COLS + " FROM BenhNhan"
                + " WHERE maBenhNhan = ? OR soDienThoai LIKE ?"
                + " OR hoTen COLLATE Latin1_General_CI_AI LIKE ?"
                + " OR cccd = ?"
                + " ORDER BY maBenhNhan DESC OFFSET 0 ROWS FETCH NEXT ? ROWS ONLY";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        String tu = tuKhoa.trim();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, tu);
            pstm.setString(2, tu + "%");
            pstm.setString(3, "%" + tu + "%");
            pstm.setString(4, tu);
            pstm.setInt(5, Math.max(1, gioiHan));
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Loi goi y benh nhan", ex);
        }
        return ds;
    }

    /**
     * Tra hồ sơ theo số căn cước để nhận diện bệnh nhân đã đăng ký.
     * @param cccd số căn cước công dân
     * @return bệnh nhân
     */
    public static BenhNhan layBenhNhanTheoCCCD(String cccd) {
        String sql = "SELECT " + COLS + " FROM BenhNhan WHERE cccd = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, cccd.trim());
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn BenhNhan", ex);
        }
        return null;
    }

    /**
     * Đếm tổng số hồ sơ bệnh nhân trong bảng.
     * @return số bản ghi phù hợp
     */
    public static int demTong() {
        String sql = "SELECT COUNT(*) FROM BenhNhan";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đếm bệnh nhân", ex);
        }
    }



    /**
     * Danh sach rut gon cho GOI Y type-ahead (Gop y GV P2-5: goi y "thuong xuyen/gan day").
     * Chi TOP N theo ma giam dan — moi tao cap nhat thi hay doi, phuc vu le tan tiep benh moi.
     * @param gioiHan số kết quả tối đa
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> layBenhNhanMoiNhat(int gioiHan) {
        String sql = "SELECT " + COLS + " FROM BenhNhan ORDER BY maBenhNhan DESC"
                + " OFFSET 0 ROWS FETCH NEXT ? ROWS ONLY";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setInt(1, Math.max(1, gioiHan));
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(map(rs));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn bệnh nhân", ex);
        }
        return ds;
    }

    /**
     * (Dashboard lễ tân) Bệnh nhân tạo HÔM NAY mà chưa thanh toán phí khám nào còn hiệu lực
     * — danh sách việc cần làm "chờ thu phí" của lễ tân.
     * @param mauMaHomNay mẫu mã cần cấp trong ngày
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> layChoThuPhiHomNay(String mauMaHomNay) {
        String sql = "SELECT bn.maBenhNhan, bn.hoTen, bn.soDienThoai, bn.cccd, bn.ngaySinh, bn.diaChi, bn.tienSuDiUng, bn.gioiTinh"
                + " FROM BenhNhan bn"
                + " WHERE bn.maBenhNhan LIKE ?"
                + " AND NOT EXISTS (SELECT 1 FROM HoaDon hd"
                + "   JOIN ChiTietHoaDon ct ON ct.maHoaDon = hd.maHoaDon AND ct.maDichVu = 'DV0001'"
                + "   WHERE hd.maBenhNhan = bn.maBenhNhan AND hd.daThanhToan = 1 AND hd.maPhieuKham IS NULL)"
                + " ORDER BY bn.maBenhNhan DESC";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, mauMaHomNay);
            try (ResultSet rs = pstm.executeQuery()) {
                while (rs.next()) {
                    ds.add(map(rs));
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn chờ thu phí", ex);
        }
        return ds;
    }

    /**
     * Tra cứu hồ sơ theo tiêu chí người dùng chọn.
     * @param tu từ khóa cần tìm
     * @param trang trang cần hiển thị
     * @param bs mã bác sĩ
     * @return danh sách bệnh nhân
     */
    public static ArrayList<BenhNhan> timTheoTieuChi(String tu, int trang, String bs) {
        String sql = "SELECT " + COLS + " FROM BenhNhan WHERE (maBenhNhan=? OR soDienThoai=?"
                + " OR REPLACE(hoTen,N'đ',N'd') COLLATE Latin1_General_CI_AI LIKE ? ESCAPE '~') AND EXISTS(SELECT 1 FROM PhieuKham p WHERE p.maBenhNhan=BenhNhan.maBenhNhan AND p.maNhanVien=?)"
                + " ORDER BY hoTen,maBenhNhan OFFSET ? ROWS FETCH NEXT 30 ROWS ONLY";
        ArrayList<BenhNhan> ds = new ArrayList<>();
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, tu);
            p.setString(2, tu);
            p.setString(3, "%" + util.GoiTuKhoa.chuanHoa(tu).replace("~", "~~").replace("%", "~%").replace("_", "~_")
                    .replace("[", "~[") + "%");
            p.setString(4,bs);p.setInt(5, trang * 30);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next())
                    ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi tìm bệnh nhân", ex);
        }
        return ds;
    }
    /** Dùng lớp qua các thành viên tĩnh. */
    private BenhNhan_DAO() { }
}
