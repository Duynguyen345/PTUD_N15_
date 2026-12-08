package entity;

import java.math.BigDecimal;

/** Mô tả dịch vụ, giá niêm yết và trạng thái phục vụ. */
public class DichVu {
    /** Mã dịch vụ trong danh mục. */
    private String maDichVu;
    /** Tên dịch vụ. */
    private String tenDichVu;
    /** Đơn giá hiện hành trong danh mục dịch vụ. */
    private BigDecimal donGiaNiemYet;
    /** Trạng thái của dịch vụ. */
    private TrangThaiDichVu trangThai;

    /** Khởi tạo dịch vụ. */
    public DichVu() {
    }

    /**
     * Tạo dịch vụ từ mã định danh.
     * @param maDichVu mã dịch vụ
     */
    public DichVu(String maDichVu) {
        this.maDichVu = maDichVu;
    }

    /**
     * Khởi tạo dịch vụ.
     * @param maDichVu mã dịch vụ
     * @param tenDichVu tên dịch vụ
     * @param donGiaNiemYet giá niêm yết của dịch vụ
     * @param trangThai trạng thái nghiệp vụ
     */
    public DichVu(String maDichVu, String tenDichVu, BigDecimal donGiaNiemYet, TrangThaiDichVu trangThai) {
        this.maDichVu = maDichVu;
        this.tenDichVu = tenDichVu;
        this.donGiaNiemYet = donGiaNiemYet;
        this.trangThai = trangThai;
    }

    /** @return mã dịch vụ */
    public String getMaDichVu() {
        return maDichVu;
    }

    /** @param maDichVu mã dịch vụ cần gán */
    public void setMaDichVu(String maDichVu) {
        this.maDichVu = maDichVu;
    }

    /** @return tên dịch vụ */
    public String getTenDichVu() {
        return tenDichVu;
    }

    /** @param tenDichVu tên dịch vụ cần gán */
    public void setTenDichVu(String tenDichVu) {
        this.tenDichVu = tenDichVu;
    }

    /** @return đơn giá niêm yết */
    public BigDecimal getDonGiaNiemYet() {
        return donGiaNiemYet;
    }

    /** @param donGiaNiemYet đơn giá niêm yết cần gán */
    public void setDonGiaNiemYet(BigDecimal donGiaNiemYet) {
        this.donGiaNiemYet = donGiaNiemYet;
    }

    /** @return trạng thái */
    public TrangThaiDichVu getTrangThai() {
        return trangThai;
    }

    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(TrangThaiDichVu trangThai) {
        this.trangThai = trangThai;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của dịch vụ.
     * @param obj đối tượng cần xét
     * @return true nếu hai đối tượng bằng nhau
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof DichVu other))
            return false;
        return java.util.Objects.equals(maDichVu, other.maDichVu);
    }

    /**
     * Cung cấp mã băm dùng khi lưu dịch vụ trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        return java.util.Objects.hash(maDichVu);
    }

    /**
     * Tạo chuỗi hiển thị cho dịch vụ.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return maDichVu + " - " + tenDichVu;
    }
}
