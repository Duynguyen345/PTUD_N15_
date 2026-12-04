package entity;

import java.util.Objects;
import util.MaThongBao;

public class TaiKhoan {
    private String tenDangNhap;
    private String matKhau; // hash SHA-256
    private TrangThaiTaiKhoan trangThai;
    private NhanVien nhanVien; // tai khoan thuoc mot nhan vien

    public TaiKhoan() {
    }

    public TaiKhoan(String tenDangNhap, String matKhau, TrangThaiTaiKhoan trangThai, String maNhanVien) {
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
        this.trangThai = trangThai;
        setMaNhanVien(maNhanVien);
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        if (this.tenDangNhap != null && !Objects.equals(this.tenDangNhap, tenDangNhap)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.tenDangNhap = tenDangNhap;
    }

    public String getMatKhau() {
        return matKhau;
    }

    public void setMatKhau(String matKhau) {
        this.matKhau = matKhau;
    }

    public TrangThaiTaiKhoan getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiTaiKhoan trangThai) {
        this.trangThai = trangThai;
    }

    public String getMaNhanVien() {
        return nhanVien == null ? null : nhanVien.getMaNhanVien();
    }

    public void setMaNhanVien(String maNhanVien) {
        if (!Objects.equals(getMaNhanVien(), maNhanVien))
            nhanVien = maNhanVien == null ? null : new NhanVien(maNhanVien);
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        this.nhanVien = nhanVien;
    }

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

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "TaiKhoan[" + Objects.toString(tenDangNhap, "") + "]";
    }
}
