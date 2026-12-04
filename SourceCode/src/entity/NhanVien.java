package entity;

import java.time.LocalDate;
import java.util.Objects;
import util.MaThongBao;

public class NhanVien {
    private String maNhanVien;
    private String hoTen;
    private String soDienThoai;
    private LocalDate ngaySinh;
    private Boolean gioiTinh; // true = nam
    private String cccd;
    private ChucVu chucVu;
    private boolean conLamViec;

    public NhanVien() {
    }

    public NhanVien(String maNhanVien) {
        this.maNhanVien = maNhanVien;
    }

    public NhanVien(String maNhanVien, String hoTen, String soDienThoai, LocalDate ngaySinh,
            Boolean gioiTinh, String cccd, ChucVu chucVu, boolean conLamViec) {
        this.maNhanVien = maNhanVien;
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
        this.ngaySinh = ngaySinh;
        this.gioiTinh = gioiTinh;
        this.cccd = cccd;
        this.chucVu = chucVu;
        this.conLamViec = conLamViec;
    }

    public String getMaNhanVien() {
        return maNhanVien;
    }

    public void setMaNhanVien(String maNhanVien) {
        if (this.maNhanVien != null && !Objects.equals(this.maNhanVien, maNhanVien)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maNhanVien = maNhanVien;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    public void setNgaySinh(LocalDate ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public Boolean getGioiTinh() {
        return gioiTinh;
    }

    public void setGioiTinh(Boolean gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    public String getCccd() {
        return cccd;
    }

    public void setCccd(String cccd) {
        this.cccd = cccd;
    }

    public ChucVu getChucVu() {
        return chucVu;
    }

    public void setChucVu(ChucVu chucVu) {
        this.chucVu = chucVu;
    }

    public boolean isConLamViec() {
        return conLamViec;
    }

    public void setConLamViec(boolean conLamViec) {
        this.conLamViec = conLamViec;
    }

    public String getGioiTinhString() {
        return gioiTinh == null ? "" : (gioiTinh ? "Nam" : "Nữ");
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        NhanVien other = (NhanVien) obj;
        return maNhanVien != null && !maNhanVien.isBlank() && maNhanVien.equals(other.maNhanVien);
    }

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return Objects.toString(hoTen, "");
    }
}
