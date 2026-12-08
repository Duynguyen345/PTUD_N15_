package bus;

import java.util.Arrays;
import dao.DangNhapDAO;
import entity.*;
import util.BoBamMatKhau;

/** Xác thực mật khẩu, tình trạng tài khoản và nhân viên trước khi mở phiên. */
public final class DangNhapBUS {
    /** Kho dữ liệu đăng nhập. */
    private final DangNhapDAO dangNhapDAO;
    /** Bộ băm mật khẩu. */
    private final BoBamMatKhau boBamMatKhau;
    /** Đối tượng quản lý phiên và kiểm tra quyền truy cập. */
    private final QuanLyPhienDangNhap quanLyPhien;

    /**
     * Gắn các thành phần cần cho nghiệp vụ đăng nhập.
     * @param dangNhapDAO đăng nhập kho dữ liệu
     * @param boBamMatKhau bộ băm mật khẩu
     * @param quanLyPhien bộ quản lý phiên và quyền của nhân viên
     */
    public DangNhapBUS(DangNhapDAO dangNhapDAO, BoBamMatKhau boBamMatKhau,
            QuanLyPhienDangNhap quanLyPhien) {
        this.dangNhapDAO = dangNhapDAO;
        this.boBamMatKhau = boBamMatKhau;
        this.quanLyPhien = quanLyPhien;
    }

    /**
     * Xác thực thông tin đăng nhập để mở phiên làm việc.
     * @param maTaiKhoan mã tài khoản
     * @param matKhau mật khẩu
     * @return phiên đăng nhập
     */
    public PhienDangNhap dangNhap(String maTaiKhoan, char[] matKhau) {
        quanLyPhien.dangXuat();
        try {
            if (maTaiKhoan == null || maTaiKhoan.isBlank() || matKhau == null || matKhau.length == 0)
                throw new IllegalArgumentException("Nhập đầy đủ mã tài khoản và mật khẩu.");
            if (!maTaiKhoan.trim().matches("TK\\d{10}"))
                throw new IllegalArgumentException(
                        "Mã tài khoản phải là mã TK gồm 12 ký tự do hệ thống cấp.");
            TaiKhoan taiKhoan = dangNhapDAO.timTaiKhoan(maTaiKhoan.trim());
            if (taiKhoan == null || !boBamMatKhau.kiemTraMatKhau(matKhau, taiKhoan.getMatKhau()))
                throw new IllegalArgumentException("Mã tài khoản hoặc mật khẩu không đúng.");
            if (taiKhoan.getTrangThai() == TrangThaiTaiKhoan.BI_KHOA)
                throw new IllegalArgumentException("Tài khoản đã bị khóa.");
            NhanVien nhanVien = dangNhapDAO.timNhanVien(taiKhoan.getMaNhanVien());
            if (nhanVien == null)
                throw new IllegalArgumentException("Không tìm thấy nhân viên.");
            if (!nhanVien.isConLamViec())
                throw new IllegalArgumentException("Nhân viên đã ngừng làm việc.");
            PhienDangNhap phien = new PhienDangNhap(nhanVien.getMaNhanVien(), nhanVien.getHoTen(),
                    nhanVien.getChucVu());
            quanLyPhien.batDauPhien(taiKhoan.getMaTaiKhoan(), phien);
            return phien;
        } finally {
            if (matKhau != null)
                Arrays.fill(matKhau, '\0');
        }
    }

    /** Kiểm tra kết nối. */
    public void kiemTraKetNoi() {
        dangNhapDAO.kiemTraKetNoi();
    }
}
