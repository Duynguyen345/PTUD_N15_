package entity;

import java.time.LocalDate;
import java.util.Objects;
import util.MaThongBao;

/** Thông tin định danh và liên hệ của bệnh nhân. */
public class BenhNhan {
    /** Giới tính ghi trên hồ sơ. */
    private String gioiTinh;
    /** @return giới tính */
    public String getGioiTinh() { return gioiTinh; }
    /** @param gioiTinh giới tính cần gán */
    public void setGioiTinh(String gioiTinh) { this.gioiTinh = gioiTinh; }
    /** Mã định danh của bệnh nhân. */
    private String maBenhNhan;
    /** Họ tên. */
    private String hoTen;
    /** Số điện thoại. */
    private String soDienThoai;
    /** CCCD. */
    private String cccd;
    /** Ngày sinh. */
    private LocalDate ngaySinh;
    /** Địa chỉ. */
    private String diaChi;
    /** Tiền sử dị ứng. */
    private String tienSuDiUng;

    /** Khởi tạo bệnh nhân. */
    public BenhNhan() {
    }

    /**
     * Tạo bệnh nhân từ mã định danh.
     * @param maBenhNhan mã bệnh nhân
     */
    public BenhNhan(String maBenhNhan) {
        this.maBenhNhan = maBenhNhan;
    }

    /**
     * Khởi tạo bệnh nhân.
     * @param maBenhNhan mã bệnh nhân
     * @param hoTen họ tên
     * @param soDienThoai số điện thoại liên hệ
     * @param cccd số căn cước công dân
     * @param ngaySinh ngày sinh
     * @param diaChi địa chỉ
     * @param tienSuDiUng tiền sử dị ứng
     */
    public BenhNhan(String maBenhNhan, String hoTen, String soDienThoai, String cccd,
            LocalDate ngaySinh, String diaChi, String tienSuDiUng) {
        this.maBenhNhan = maBenhNhan;
        this.hoTen = hoTen;
        this.soDienThoai = soDienThoai;
        this.cccd = cccd;
        this.ngaySinh = ngaySinh;
        this.diaChi = diaChi;
        this.tienSuDiUng = tienSuDiUng;
    }

    /** @return mã bệnh nhân */
    public String getMaBenhNhan() {
        return maBenhNhan;
    }

    /**
     * Gán mã bệnh nhân lần đầu và bảo vệ mã đã cấp.
     * @param maBenhNhan mã bệnh nhân
     */
    public void setMaBenhNhan(String maBenhNhan) {
        if (this.maBenhNhan != null && !Objects.equals(this.maBenhNhan, maBenhNhan)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maBenhNhan = maBenhNhan;
    }

    /** @return họ tên */
    public String getHoTen() {
        return hoTen;
    }

    /** @param hoTen họ tên cần gán */
    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    /** @return số điện thoại */
    public String getSoDienThoai() {
        return soDienThoai;
    }

    /** @param soDienThoai số điện thoại cần gán */
    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    /** @return CCCD */
    public String getCccd() {
        return cccd;
    }

    /** @param cccd CCCD cần gán */
    public void setCccd(String cccd) {
        this.cccd = cccd;
    }

    /** @return ngày sinh */
    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    /** @param ngaySinh ngày sinh cần gán */
    public void setNgaySinh(LocalDate ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    /** @return địa chỉ */
    public String getDiaChi() {
        return diaChi;
    }

    /** @param diaChi địa chỉ cần gán */
    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    /** @return tiền sử dị ứng */
    public String getTienSuDiUng() {
        return tienSuDiUng;
    }

    /** @param tienSuDiUng tiền sử dị ứng cần gán */
    public void setTienSuDiUng(String tienSuDiUng) {
        this.tienSuDiUng = tienSuDiUng;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của bệnh nhân.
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
        BenhNhan other = (BenhNhan) obj;
        return maBenhNhan != null && !maBenhNhan.isBlank() && maBenhNhan.equals(other.maBenhNhan);
    }

    /**
     * Cung cấp mã băm dùng khi lưu bệnh nhân trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho bệnh nhân.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return maBenhNhan == null ? Objects.toString(hoTen, "") : maBenhNhan + " - " + Objects.toString(hoTen, "");
    }
}
