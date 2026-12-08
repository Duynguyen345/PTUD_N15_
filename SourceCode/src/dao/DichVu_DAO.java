package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import connectDB.ConnectDB;
import entity.DichVu;
import entity.TrangThaiDichVu;

/** Đọc và ghi dữ liệu dịch vụ trong SQL Server. */
public class DichVu_DAO {

    /**
     * Chuyển dòng kết quả hiện tại thành dịch vụ.
     * @param rs dòng hiện tại của kết quả truy vấn
     * @return dịch vụ
     */
    private static DichVu map(ResultSet rs) throws SQLException {
        DichVu dv = new DichVu(rs.getString("maDichVu"), rs.getString("tenDichVu"), rs.getBigDecimal("donGiaNiemYet"),
                TrangThaiDichVu.valueOf(rs.getString("trangThai")));
        dv.setPhamViApDung(DichVu.PhamViApDung.valueOf(rs.getString("phamViApDung")));
        dv.setNhomDichVu(rs.getString("nhomDichVu"));
        dv.setDonViTinh(rs.getString("donViTinh"));
        return dv;
    }

    /** @return danh sách dịch vụ */
    public static ArrayList<DichVu> getAllDichVu() {
        String sql = "SELECT maDichVu, tenDichVu, donGiaNiemYet, trangThai,nhomDichVu,donViTinh,phamViApDung FROM DichVu ORDER BY maDichVu";
        ArrayList<DichVu> ds = new ArrayList<>();
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql); ResultSet rs = pstm.executeQuery()) {
            while (rs.next()) {
                ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn DichVu", ex);
        }
        return ds;
    }

    /**
     * Lấy dịch vụ theo mã.
     * @param maDichVu mã dịch vụ
     * @return dịch vụ
     */
    public static DichVu layDichVuTheoMa(String maDichVu) {
        String sql = "SELECT maDichVu, tenDichVu, donGiaNiemYet, trangThai,nhomDichVu,donViTinh,phamViApDung FROM DichVu WHERE maDichVu = ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, maDichVu);
            try (ResultSet rs = pstm.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi truy vấn DichVu", ex);
        }
        return null;
    }

    /**
     * Tra cứu quản lý gồm cả dịch vụ đã ngừng; không đổi bộ chọn của bác sĩ.
     * @param tu từ khóa cần tìm
     * @return danh sách dịch vụ
     */
    public static ArrayList<DichVu> timDanhMuc(String tu) {
        ArrayList<DichVu> ds = new ArrayList<>();
        if (tu == null || tu.isBlank()) return ds;
        String sql = "SELECT maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,phamViApDung"
                + " FROM DichVu WHERE maDichVu COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!'"
                + " OR REPLACE(REPLACE(tenDichVu,N'Đ',N'D'),N'đ',N'd') COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!'"
                + " ORDER BY tenDichVu,maDichVu";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, DieuKienTimKiem.chua(tu.trim()));
            p.setString(2, DieuKienTimKiem.chua(tu.trim()));
            try (ResultSet rs = p.executeQuery()) { while (rs.next()) ds.add(map(rs)); }
        } catch (SQLException ex) { throw new RuntimeException("Lỗi tìm danh mục dịch vụ", ex); }
        return ds;
    }

    /**
     * Lấy danh sách nhóm.
     * @return các tên nhóm dịch vụ
     */
    public static java.util.List<String> danhSachNhom() {
        java.util.List<String> ds = new ArrayList<>();
        String sql = "SELECT DISTINCT nhomDichVu FROM DichVu WHERE nhomDichVu IS NOT NULL AND LTRIM(RTRIM(nhomDichVu)) <> '' ORDER BY nhomDichVu";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) ds.add(rs.getString(1));
        } catch (SQLException ex) { throw new RuntimeException("Lỗi lấy nhóm dịch vụ", ex); }
        return ds;
    }

    /**
     * So khớp từ khóa với các trường tra cứu của danh mục.
     * @param tu từ khóa cần tìm
     * @param nhom nhóm
     * @param phamVi phạm vi áp dụng
     * @param trangThai trạng thái nghiệp vụ
     * @param giaTu giá tối thiểu
     * @param giaDen giá tối đa
     * @return danh sách dịch vụ
     */
    public static ArrayList<DichVu> timKiemThongMinh(String tu, String nhom, DichVu.PhamViApDung phamVi,
                                                     TrangThaiDichVu trangThai, java.math.BigDecimal giaTu,
                                                     java.math.BigDecimal giaDen) {
        ArrayList<DichVu> ds = new ArrayList<>();
        String k = tu == null ? "" : tu.trim();
        String like = k.isEmpty() ? "%" : DieuKienTimKiem.chua(k);
        String n = nhom == null ? "" : nhom.trim();
        String pv = phamVi == null ? "" : phamVi.name();
        String tt = trangThai == null ? "" : trangThai.name();
        String sql = "SELECT maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,phamViApDung FROM DichVu "
                + "WHERE (?='' OR maDichVu COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!' "
                + "OR REPLACE(REPLACE(tenDichVu,N'Đ',N'D'),N'đ',N'd') COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!' "
                + "OR REPLACE(REPLACE(COALESCE(nhomDichVu,N''),N'Đ',N'D'),N'đ',N'd') COLLATE Vietnamese_CI_AI LIKE ? ESCAPE '!') "
                + "AND (?='' OR nhomDichVu=?) "
                + "AND (?='' OR phamViApDung=?) "
                + "AND (?='' OR trangThai=?) "
                + "AND (? IS NULL OR donGiaNiemYet>=?) "
                + "AND (? IS NULL OR donGiaNiemYet<=?) "
                + "ORDER BY CASE WHEN trangThai='DANG_PHUC_VU' THEN 0 ELSE 1 END, nhomDichVu, tenDichVu, maDichVu";
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, k); p.setString(2, like); p.setString(3, like); p.setString(4, like);
            p.setString(5, n); p.setString(6, n);
            p.setString(7, pv); p.setString(8, pv);
            p.setString(9, tt); p.setString(10, tt);
            p.setBigDecimal(11, giaTu); p.setBigDecimal(12, giaTu);
            p.setBigDecimal(13, giaDen); p.setBigDecimal(14, giaDen);
            try (ResultSet rs = p.executeQuery()) { while (rs.next()) ds.add(map(rs)); }
        } catch (SQLException ex) { throw new RuntimeException("Lỗi tìm danh mục dịch vụ", ex); }
        return ds;
    }

    /**
     * Kiểm tra tên tồn tại.
     * @param maDichVuBoQua mã dịch vụ bộ qua
     * @param tenDichVu tên dịch vụ
     * @return true nếu tìm thấy bản ghi phù hợp
     */
    public static boolean kiemTraTenTonTai(String maDichVuBoQua, String tenDichVu) {
        String sql = "SELECT COUNT(*) FROM DichVu WHERE tenDichVu = ? AND maDichVu <> ?";
        Connection con = ConnectDB.getInstance().getConnection();
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, tenDichVu);
            pstm.setString(2, maDichVuBoQua == null ? "" : maDichVuBoQua);
            try (ResultSet rs = pstm.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi kiểm tra tên dịch vụ", ex);
        }
    }

    /**
     * Thêm dịch vụ.
     * @param con kết nối JDBC đang dùng
     * @param dv dịch vụ
     */
    public static void themDichVu(Connection con, DichVu dv) throws SQLException {
        String sql = "INSERT INTO DichVu (maDichVu, tenDichVu, donGiaNiemYet, trangThai,nhomDichVu,phamViApDung) VALUES (?, ?, ?, ?,?,?)";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, dv.getMaDichVu());
            pstm.setString(2, dv.getTenDichVu());
            pstm.setBigDecimal(3, dv.getDonGiaNiemYet());
            pstm.setString(4, dv.getTrangThai().name());
            pstm.setString(5,dv.getNhomDichVu());pstm.setString(6,dv.getPhamViApDung().name());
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
        try (PreparedStatement p = con.prepareStatement("SELECT 1 FROM DichVu WHERE maDichVu = ?")) {
            p.setString(1, ma);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        }
    }

    /**
     * Sửa dịch vụ.
     * @param con kết nối JDBC đang dùng
     * @param dv dịch vụ
     */
    public static void suaDichVu(Connection con, DichVu dv) throws SQLException {
        String sql = "UPDATE DichVu SET tenDichVu = ?, donGiaNiemYet = ?, trangThai = ? WHERE maDichVu = ?";
        try (PreparedStatement pstm = con.prepareStatement(sql)) {
            pstm.setString(1, dv.getTenDichVu());
            pstm.setBigDecimal(2, dv.getDonGiaNiemYet());
            pstm.setString(3, dv.getTrangThai().name());
            pstm.setString(4, dv.getMaDichVu());
            pstm.executeUpdate();
        }
    }

    /**
     * Chỉ sửa tên/giá; trạng thái và thuộc tính phục vụ màn bác sĩ giữ nguyên.
     * @param con kết nối JDBC đang dùng
     * @param cu dịch vụ
     * @param ten tên hiển thị
     * @param gia giá
     * @param nhom nhóm
     * @param phamVi phạm vi áp dụng
     * @return true nếu cập nhật được bản ghi
     */
    public static boolean suaThongTin(Connection con, DichVu cu, String ten, java.math.BigDecimal gia, String nhom, DichVu.PhamViApDung phamVi) throws SQLException {
        String sql = "UPDATE DichVu SET tenDichVu=?,donGiaNiemYet=?,nhomDichVu=?,phamViApDung=?"
                + " WHERE maDichVu=? AND tenDichVu=? AND donGiaNiemYet=? AND nhomDichVu=? AND phamViApDung=?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, ten); p.setBigDecimal(2, gia); p.setString(3,nhom);p.setString(4,phamVi.name());
            p.setString(5,cu.getMaDichVu());p.setString(6,cu.getTenDichVu());p.setBigDecimal(7,cu.getDonGiaNiemYet());
            p.setString(8,cu.getNhomDichVu());p.setString(9,cu.getPhamViApDung().name());
            return p.executeUpdate() == 1;
        }
    }

    /**
     * Cập nhật trạng thái của bản ghi được chọn.
     * @param con kết nối JDBC đang dùng
     * @param cu dịch vụ
     * @param moi trạng thái dịch vụ mới
     * @return true nếu cập nhật được bản ghi
     */
    public static boolean doiTrangThai(Connection con, DichVu cu, TrangThaiDichVu moi) throws SQLException {
        try (PreparedStatement p = con.prepareStatement(
                "UPDATE DichVu SET trangThai=? WHERE maDichVu=? AND trangThai=?")) {
            p.setString(1, moi.name()); p.setString(2, cu.getMaDichVu()); p.setString(3, cu.getTrangThai().name());
            return p.executeUpdate() == 1;
        }
    }

    /**
     * Tìm dịch vụ.
     * @param tu từ khóa cần tìm
     * @param nhom nhóm
     * @param trang trang cần hiển thị
     * @return danh sách dịch vụ
     */
    public static ArrayList<DichVu> timDichVu(String tu, String nhom, int trang) {
        String sql = "SELECT maDichVu,tenDichVu,donGiaNiemYet,trangThai,nhomDichVu,donViTinh,phamViApDung FROM DichVu"
                + " WHERE trangThai='DANG_PHUC_VU' AND (?='' OR nhomDichVu=?)"
                + " AND (maDichVu LIKE ? OR tenDichVu COLLATE Vietnamese_CI_AI LIKE ? OR tuKhoa COLLATE Vietnamese_CI_AI LIKE ?)"
                + " ORDER BY nhomDichVu,maDichVu OFFSET ? ROWS FETCH NEXT 30 ROWS ONLY";
        ArrayList<DichVu> ds = new ArrayList<>();
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(sql)) {
            p.setString(1, nhom);
            p.setString(2, nhom);
            p.setString(3, "%" + tu + "%");
            p.setString(4, "%" + tu + "%");
            p.setString(5, "%" + tu + "%");
            p.setInt(6, trang * 30);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next())
                    ds.add(map(rs));
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi tìm dịch vụ", ex);
        }
        return ds;
    }
    /**
     * Lấy nhóm.
     * @return các tên nhóm dịch vụ
     */
    public static ArrayList<String> layNhom() {
        ArrayList<String> ds = new ArrayList<>();
        try (PreparedStatement p = ConnectDB.getInstance().getConnection().prepareStatement(
                "SELECT DISTINCT nhomDichVu FROM DichVu WHERE trangThai='DANG_PHUC_VU' ORDER BY nhomDichVu");
                ResultSet rs = p.executeQuery()) {
            while (rs.next())
                ds.add(rs.getString(1));
        } catch (SQLException ex) {
            throw new RuntimeException("Lỗi đọc nhóm dịch vụ", ex);
        }
        return ds;
    }
    /** Dùng lớp qua các thành viên tĩnh. */
    private DichVu_DAO() { }
}
