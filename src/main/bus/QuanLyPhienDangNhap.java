package bus;

import dao.DangNhapDAO;
import entity.*;

/** Session thuộc về một ứng dụng, không dùng biến toàn cục. */
public final class QuanLyPhienDangNhap {
    /** Kho dữ liệu đăng nhập. */
    private final DangNhapDAO dangNhapDAO;
    /** Phiên đăng nhập đang được quản lý. */
    private volatile PhienDangNhap phienHienTai;
    /** Mã tài khoản. */
    private volatile String maTaiKhoan;

    /**
     * Gắn các thành phần cần cho nghiệp vụ quản lý phiên đăng nhập.
     * @param dangNhapDAO đăng nhập kho dữ liệu
     */
    public QuanLyPhienDangNhap(DangNhapDAO dangNhapDAO) {
        this.dangNhapDAO = dangNhapDAO;
    }

    /**
     * Đặt phiên vừa xác thực làm phiên hiện tại.
     * @param maTaiKhoan mã tài khoản
     * @param phien thành phần quản lý phiên đăng nhập
     */
    synchronized void batDauPhien(String maTaiKhoan, PhienDangNhap phien) {
        this.maTaiKhoan = maTaiKhoan;
        phienHienTai = phien;
    }

    /** Kết thúc phiên làm việc hiện tại. */
    public synchronized void dangXuat() {
        phienHienTai = null;
        maTaiKhoan = null;
    }

    /**
     * Lấy thông tin phiên đang làm việc.
     * @return phiên đăng nhập
     */
    public PhienDangNhap phienHienTai() {
        return phienHienTai;
    }

    /** Kiểm tra quyền thao tác quản lý. */
    public void kiemTraQuyenQuanLy() {
        kiemTraQuyen(Quyen.QUAN_TRI);
    }

    /**
     * Đối chiếu quyền của phiên với yêu cầu của thao tác.
     * @param vaiTro vai trò
     * @return phiên đăng nhập
     */
    public synchronized PhienDangNhap kiemTraQuyen(ChucVu vaiTro) {
        kiemTraQuyen(Quyen.LE_TAN);
        if (phienHienTai.getChucVu() != vaiTro)
            throw new SecurityException("Bạn không có quyền thực hiện chức năng này.");
        return phienHienTai;
    }

    /**
     * Kiểm tra lại tài khoản và vai trò hiện hành, kể cả sau khi đã đăng nhập.
     * @param quyen quyền thao tác
     */
    public synchronized void kiemTraQuyen(Quyen quyen) {
        PhienDangNhap phien = phienHienTai;
        String dangNhap = maTaiKhoan;
        if (phien == null || dangNhap == null)
            throw new SecurityException("Vui lòng đăng nhập trước khi sử dụng chức năng.");
        TaiKhoan taiKhoan = dangNhapDAO.timTaiKhoan(dangNhap);
        NhanVien nhanVien = dangNhapDAO.timNhanVien(phien.getMaNhanVien());
        // Thu hồi phiên nếu thông tin nhân sự hoặc trạng thái tài khoản đã thay đổi.
        if (taiKhoan == null || taiKhoan.getTrangThai() != TrangThaiTaiKhoan.HOAT_DONG || nhanVien == null
                || !taiKhoan.getMaNhanVien().equals(phien.getMaNhanVien())
                || !nhanVien.isConLamViec() || nhanVien.getChucVu() != phien.getChucVu()) {
            dangXuat();
            throw new SecurityException("Quyền truy cập đã thay đổi. Vui lòng đăng xuất.");
        }
        if (!PhanQuyenBUS.layQuyen(nhanVien.getChucVu()).contains(quyen))
            throw new SecurityException("Vai trò " + nhanVien.getChucVu() + " không được thực hiện chức năng này.");
    }
}
