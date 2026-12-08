package dao;

import java.sql.*;
import connect.NguonKetNoi;
import entity.*;

/** Tra tài khoản và nhân viên để xác thực lượt đăng nhập. */
public class DangNhapDAO extends JdbcDAO {
    /**
     * Gắn nguồn kết nối dùng cho các truy vấn đăng nhập.
     * @param nguonKetNoi nguồn cấp kết nối JDBC
     */
    public DangNhapDAO(NguonKetNoi nguonKetNoi) {
        super(nguonKetNoi);
    }

    /** Kiểm tra kết nối. */
    public void kiemTraKetNoi() {
        docDuLieu(c -> {
            if (!c.isValid(5))
                throw new SQLException("Kết nối không hợp lệ.");
            return null;
        });
    }

    /**
     * @param maNhanVien mã nhân viên
     * @return nhân viên
     */
    public NhanVien timNhanVien(String maNhanVien) {
        return docDuLieu(c -> truyVan(c,
                "SELECT maNhanVien,hoTen,soDienThoai,ngaySinh,gioiTinh,cccd,chucVu,conLamViec FROM NhanVien WHERE maNhanVien=?",
                r -> {
                    Date ngaySinh = r.getDate("ngaySinh");
                    Boolean gioiTinh = r.getObject("gioiTinh") == null ? null : r.getBoolean("gioiTinh");
                    return new NhanVien(r.getString("maNhanVien"), r.getString("hoTen"),
                            r.getString("soDienThoai"), ngaySinh == null ? null : ngaySinh.toLocalDate(),
                            gioiTinh, r.getString("cccd"), ChucVu.valueOf(r.getString("chucVu")),
                            r.getBoolean("conLamViec"));
                }, maNhanVien).stream().findFirst().orElse(null));
    }

    /**
     * @param maTaiKhoan mã tài khoản
     * @return tài khoản
     */
    public TaiKhoan timTaiKhoan(String maTaiKhoan) {
        return docDuLieu(c -> truyVan(c,
                "SELECT maTaiKhoan,matKhau,trangThai,maNhanVien FROM TaiKhoan WHERE maTaiKhoan=?",
                this::docTaiKhoan, maTaiKhoan).stream().findFirst().orElse(null));
    }

    /**
     * Đọc thông tin tài khoản tương ứng với dữ liệu tra cứu.
     * @param r dòng hiện tại của kết quả truy vấn
     * @return tài khoản
     */
    private TaiKhoan docTaiKhoan(ResultSet r) throws SQLException {
        return new TaiKhoan(r.getString("maTaiKhoan"), r.getString("matKhau"),
                TrangThaiTaiKhoan.valueOf(r.getString("trangThai")), r.getString("maNhanVien"));
    }
}
