package entity;

/** Thông tin đăng nhập và trạng thái tài khoản gắn với nhân viên. */
public class TaiKhoan {
    /** Mã tài khoản. */
    private String maTaiKhoan;
    private String matKhau; // PBKDF2; hỗ trợ đọc hash SHA-256 cũ qua BoBamMatKhau
    /** Trạng thái của tài khoản. */
    private TrangThaiTaiKhoan trangThai;
    /** Mã nhân viên. */
    private String maNhanVien;
    private NhanVien nhanVien; // hien thi, khong luu DB

    /** Khởi tạo tài khoản. */
    public TaiKhoan() {
    }

    /**
     * Khởi tạo tài khoản.
     * @param maTaiKhoan mã tài khoản
     * @param matKhau mật khẩu
     * @param trangThai trạng thái nghiệp vụ
     * @param maNhanVien mã nhân viên
     */
    public TaiKhoan(String maTaiKhoan, String matKhau, TrangThaiTaiKhoan trangThai, String maNhanVien) {
        this.maTaiKhoan = maTaiKhoan;
        this.matKhau = matKhau;
        this.trangThai = trangThai;
        this.maNhanVien = maNhanVien;
    }

    /** @return mã tài khoản */
    public String getMaTaiKhoan() {
        return maTaiKhoan;
    }

    /** @param maTaiKhoan mã tài khoản cần gán */
    public void setMaTaiKhoan(String maTaiKhoan) {
        this.maTaiKhoan = maTaiKhoan;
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

    /** @return mã nhân viên */
    public String getMaNhanVien() {
        return maNhanVien;
    }

    /** @param maNhanVien mã nhân viên cần gán */
    public void setMaNhanVien(String maNhanVien) {
        this.maNhanVien = maNhanVien;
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
        if (this == obj)
            return true;
        if (!(obj instanceof TaiKhoan other))
            return false;
        return java.util.Objects.equals(maTaiKhoan, other.maTaiKhoan);
    }

    /**
     * Cung cấp mã băm dùng khi lưu tài khoản trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        return java.util.Objects.hash(maTaiKhoan);
    }
}
