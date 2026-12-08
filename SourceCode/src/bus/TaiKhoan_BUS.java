package bus;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import dao.NhanVien_DAO;
import dao.TaiKhoan_DAO;
import entity.NhanVien;
import entity.SessionContext;
import entity.TaiKhoan;
import entity.TrangThaiTaiKhoan;
import util.MaThongBao;
import util.ValidateUtil;

/** Xác thực tài khoản và tạo phiên làm việc cho nhân viên. */
public class TaiKhoan_BUS {

    /**
     * Xác thực tài khoản và lấy chức vụ từ cơ sở dữ liệu để tạo phiên làm việc.
     * @param tenDangNhap tên đăng nhập
     * @param matKhau mật khẩu
     * @return phiên đăng nhập của nhân viên
     */
    public static SessionContext dangNhap(String tenDangNhap, String matKhau) {
        String ten = ValidateUtil.khongRong(tenDangNhap, MaThongBao.VL13);
        String mk = ValidateUtil.khongRong(matKhau, MaThongBao.VL13);

        TaiKhoan tk = TaiKhoan_DAO.getTaiKhoanTheoTenDangNhap(ten);
        if (tk == null || !sha256(mk).equalsIgnoreCase(tk.getMatKhau())) {
            throw new IllegalArgumentException(MaThongBao.TB01);
        }
        if (tk.getTrangThai() == TrangThaiTaiKhoan.BI_KHOA) {
            throw new IllegalArgumentException(MaThongBao.TB02);
        }
        NhanVien nv = NhanVien_DAO.layNhanVienTheoMa(tk.getMaNhanVien());
        if (nv == null || !nv.isConLamViec()) {
            throw new IllegalArgumentException(MaThongBao.TB01);
        }
        return new SessionContext(nv.getMaNhanVien(), nv.getHoTen(), nv.getChucVu());
    }

    /**
     * Tạo chuỗi băm SHA-256 từ văn bản đầu vào.
     * @param chuoi chuỗi
     * @return chuỗi băm SHA-256
     */
    public static String sha256(String chuoi) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(chuoi.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new RuntimeException(ex);
        }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private TaiKhoan_BUS() { }
}
