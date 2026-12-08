package entity;

/** Thông tin phiên do DangNhapBUS tạo sau khi xác thực thành công. */
public class PhienDangNhap {
    /** Mã nhân viên. */
    private final String maNhanVien;
    /** Họ tên. */
    private final String hoTen;
    /** Chức vụ. */
    private final ChucVu chucVu;

    /**
     * Khởi tạo phiên đăng nhập.
     * @param maNhanVien mã nhân viên
     * @param hoTen họ tên
     * @param chucVu chức vụ dùng để phân quyền
     */
    public PhienDangNhap(String maNhanVien, String hoTen, ChucVu chucVu) {
        this.maNhanVien = maNhanVien;
        this.hoTen = hoTen;
        this.chucVu = chucVu;
    }

    /** @return mã nhân viên */
    public String getMaNhanVien() {
        return maNhanVien;
    }

    /** @return họ tên */
    public String getHoTen() {
        return hoTen;
    }

    /** @return chức vụ */
    public ChucVu getChucVu() {
        return chucVu;
    }

    /**
     * Tạo chuỗi hiển thị cho phiên đăng nhập.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return hoTen + " (" + chucVu + ")";
    }
}
