package entity;

import java.math.BigDecimal;

/** Dòng dịch vụ có số lượng và đơn giá chụp tại thời điểm lập. Không phải một dịch vụ danh mục. */
public abstract class DongDichVu {
    /** Thông tin dịch vụ liên quan đến nghiệp vụ. */
    private DichVu dichVu;
    /** Số lượng. */
    private int soLuong = 1;
    /** Đơn giá. */
    private BigDecimal donGia;
    /** Đơn vị tính. */
    private String donViTinh;

    /** @return dịch vụ */
    public DichVu getDichVu() {
        return dichVu;
    }

    /** @param dichVu dịch vụ cần gán */
    public void setDichVu(DichVu dichVu) {
        this.dichVu = dichVu;
    }

    /** @return mã dịch vụ, hoặc null nếu chưa có liên kết */
    public String getMaDichVu() {
        return dichVu == null ? null : dichVu.getMaDichVu();
    }

    /** @param ma mã dịch vụ cần gán */
    public void setMaDichVu(String ma) {
        if (ma == null)
            dichVu = null;
        else if (dichVu == null || !ma.equals(dichVu.getMaDichVu()))
            dichVu = new DichVu(ma);
    }

    /** @return tên dịch vụ, hoặc null nếu chưa có liên kết */
    public String getTenDichVu() {
        return dichVu == null ? null : dichVu.getTenDichVu();
    }

    /** @return dịch vụ string */
    public String getDichVuString() {
        return dichVu == null ? "" : dichVu.getMaDichVu() + " - " + dichVu.getTenDichVu();
    }

    /** @return số lượng */
    public int getSoLuong() {
        return soLuong;
    }

    /** @param soLuong số lượng cần gán */
    public void setSoLuong(int soLuong) {
        this.soLuong = soLuong;
    }

    /** @return đơn giá */
    public BigDecimal getDonGia() {
        return donGia;
    }

    /** @param donGia đơn giá cần gán */
    public void setDonGia(BigDecimal donGia) {
        this.donGia = donGia;
    }

    /** @return đơn vị tính */
    public String getDonViTinh() {
        return donViTinh;
    }

    /** @param donViTinh đơn vị tính cần gán */
    public void setDonViTinh(String donViTinh) {
        this.donViTinh = donViTinh;
    }

    /** @return thành tiền tính từ đơn giá và số lượng */
    public BigDecimal getThanhTien() {
        return donGia == null ? BigDecimal.ZERO : donGia.multiply(BigDecimal.valueOf(soLuong));
    }
}
