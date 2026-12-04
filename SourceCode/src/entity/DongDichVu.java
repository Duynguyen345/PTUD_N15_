package entity;

import java.math.BigDecimal;

/** Dòng dịch vụ có số lượng và đơn giá chụp tại thời điểm lập. Không phải một dịch vụ danh mục. */
public abstract class DongDichVu {
    private DichVu dichVu;
    private int soLuong = 1;
    private BigDecimal donGia;
    private String donViTinh;

    public DichVu getDichVu() {
        return dichVu;
    }

    public void setDichVu(DichVu dichVu) {
        this.dichVu = dichVu;
    }

    public String getMaDichVu() {
        return dichVu == null ? null : dichVu.getMaDichVu();
    }

    public void setMaDichVu(String ma) {
        if (ma == null)
            dichVu = null;
        else if (dichVu == null || !ma.equals(dichVu.getMaDichVu()))
            dichVu = new DichVu(ma);
    }

    public String getTenDichVu() {
        return dichVu == null ? null : dichVu.getTenDichVu();
    }

    public String getDichVuString() {
        return dichVu == null ? "" : dichVu.getMaDichVu() + " - " + dichVu.getTenDichVu();
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        this.soLuong = soLuong;
    }

    public BigDecimal getDonGia() {
        return donGia;
    }

    public void setDonGia(BigDecimal donGia) {
        this.donGia = donGia;
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String donViTinh) {
        this.donViTinh = donViTinh;
    }

    public BigDecimal getThanhTien() {
        return donGia == null ? BigDecimal.ZERO : donGia.multiply(BigDecimal.valueOf(soLuong));
    }
}
