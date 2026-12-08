package entity;

import java.util.Objects;
import util.MaThongBao;

/** Thông tin đăng nhập và trạng thái tài khoản gắn với nhân viên. */
public class TaiKhoan {
    /** Tên đăng nhập. */
    private String tenDangNhap;
    private String matKhau; // hash SHA-256
    /** Trạng thái của tài khoản. */
    private TrangThaiTaiKhoan trangThai;
    private NhanVien nhanVien; // tai khoan thuoc mot nhan vien

    /** Khởi tạo tài khoản. */
    public TaiKhoan() {
    }

    /**
     * Khởi tạo tài khoản.
     * @param tenDangNhap tên đăng nhập
     * @param matKhau mật khẩu
     * @param trangThai trạng thái nghiệp vụ
     * @param maNhanVien mã nhân viên
     */
    public TaiKhoan(String tenDangNhap, String matKhau, TrangThaiTaiKhoan trangThai, String maNhanVien) {
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
        this.trangThai = trangThai;
        setMaNhanVien(maNhanVien);
    }

    /** @return tên đăng nhập */
    public String getTenDangNhap() {
        return tenDangNhap;
    }

    /**
     * Gán tên đăng nhập lần đầu và bảo vệ mã đã cấp.
     * @param tenDangNhap tên đăng nhập
     */
    public void setTenDangNhap(String tenDangNhap) {
        if (this.tenDangNhap != null && !Objects.equals(this.tenDangNhap, tenDangNhap)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.tenDangNhap = tenDangNhap;
    }

    /** @return mật khẩu */
    public String getMatKhau() {
        return matKhau;
    }

    /** @param matKhau mật khẩu cần gán */
    public void setMatKhau(String matKhau) {
        this.matKhau = matKhau;
    }

    /** @return trạng thái */
    public TrangThaiTaiKhoan getTrangThai() {
        return trangThai;
    }

    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(TrangThaiTaiKhoan trangThai) {
        this.trangThai = trangThai;
    }

    /** @return mã nhân viên, hoặc null nếu chưa có liên kết */
    public String getMaNhanVien() {
        return nhanVien == null ? null : nhanVien.getMaNhanVien();
    }

    /** @param maNhanVien mã nhân viên cần gán */
    public void setMaNhanVien(String maNhanVien) {
        if (!Objects.equals(getMaNhanVien(), maNhanVien))
            nhanVien = maNhanVien == null ? null : new NhanVien(maNhanVien);
    }

    /** @return nhân viên */
    public NhanVien getNhanVien() {
        return nhanVien;
    }

    /** @param nhanVien nhân viên cần gán */
    public void setNhanVien(NhanVien nhanVien) {
        this.nhanVien = nhanVien;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của tài khoản.
     * @param obj đối tượng cần xét
     * @return true nếu hai đối tượng bằng nhau
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        TaiKhoan other = (TaiKhoan) obj;
        return tenDangNhap != null && !tenDangNhap.isBlank() && tenDangNhap.equals(other.tenDangNhap);
    }

    /**
     * Cung cấp mã băm dùng khi lưu tài khoản trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho tài khoản.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "TaiKhoan[" + Objects.toString(tenDangNhap, "") + "]";
    }
}
