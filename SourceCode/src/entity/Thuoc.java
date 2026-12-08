package entity;

import java.util.Objects;
import util.MaThongBao;

/** Thuốc trong danh mục dùng khi bác sĩ kê đơn. */
public class Thuoc {
    /** Mã thuốc. */
    private String maThuoc;
    /** Tên thuốc. */
    private String tenThuoc;
    /** Đơn vị tính. */
    private String donViTinh;

    /** Khởi tạo thuốc. */
    public Thuoc() {
    }

    /**
     * Tạo thuốc từ mã định danh.
     * @param maThuoc mã thuốc
     */
    public Thuoc(String maThuoc) {
        this.maThuoc = maThuoc;
    }

    /**
     * Khởi tạo thuốc.
     * @param maThuoc mã thuốc
     * @param tenThuoc tên thuốc
     * @param donViTinh đơn vị tính
     */
    public Thuoc(String maThuoc, String tenThuoc, String donViTinh) {
        this.maThuoc = maThuoc;
        this.tenThuoc = tenThuoc;
        this.donViTinh = donViTinh;
    }

    /** @return mã thuốc */
    public String getMaThuoc() {
        return maThuoc;
    }

    /**
     * Gán mã thuốc lần đầu và bảo vệ mã đã cấp.
     * @param maThuoc mã thuốc
     */
    public void setMaThuoc(String maThuoc) {
        if (this.maThuoc != null && !Objects.equals(this.maThuoc, maThuoc)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maThuoc = maThuoc;
    }

    /** @return tên thuốc */
    public String getTenThuoc() {
        return tenThuoc;
    }

    /** @param tenThuoc tên thuốc cần gán */
    public void setTenThuoc(String tenThuoc) {
        this.tenThuoc = tenThuoc;
    }

    /** @return đơn vị tính */
    public String getDonViTinh() {
        return donViTinh;
    }

    /** @param donViTinh đơn vị tính cần gán */
    public void setDonViTinh(String donViTinh) {
        this.donViTinh = donViTinh;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của thuốc.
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
        Thuoc other = (Thuoc) obj;
        return maThuoc != null && !maThuoc.isBlank() && maThuoc.equals(other.maThuoc);
    }

    /**
     * Cung cấp mã băm dùng khi lưu thuốc trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho thuốc.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return maThuoc + " - " + tenThuoc + " (" + donViTinh + ")";
    }
}
