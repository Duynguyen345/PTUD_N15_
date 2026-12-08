package entity;

import java.math.BigDecimal;
import java.util.Objects;
import util.MaThongBao;

/** Dòng thu tiền giữ đơn giá lúc lập, độc lập với giá danh mục về sau. */
public class ChiTietHoaDon extends DongDichVu {
    /** Hóa đơn. */
    private HoaDon hoaDon;
    /** Vị trí răng áp dụng cho dòng điều trị. */
    private String soRang = "";

    /** Khởi tạo chi tiết hóa đơn. */
    public ChiTietHoaDon() {
    }

    /**
     * Khởi tạo chi tiết hóa đơn.
     * @param maHoaDon mã hóa đơn
     * @param maDichVu mã dịch vụ
     * @param soLuong số lượng
     * @param donGia đơn giá
     */
    public ChiTietHoaDon(String maHoaDon, String maDichVu, int soLuong, BigDecimal donGia) {
        this(maHoaDon, maDichVu, "", soLuong, donGia);
    }

    /**
     * Khởi tạo chi tiết hóa đơn.
     * @param maHoaDon mã hóa đơn
     * @param maDichVu mã dịch vụ
     * @param soRang số răng
     * @param soLuong số lượng
     * @param donGia đơn giá
     */
    public ChiTietHoaDon(String maHoaDon, String maDichVu, String soRang, int soLuong, BigDecimal donGia) {
        setMaHoaDon(maHoaDon);
        setMaDichVu(maDichVu);
        setSoRang(soRang);
        setSoLuong(soLuong);
        setDonGia(donGia);
    }

    /** @return số răng */
    public String getSoRang() {
        return soRang;
    }

    /**
     * Cập nhật số răng.
     * @param soRang số răng
     */
    public void setSoRang(String soRang) {
        kiemTraCoTheSua();
        this.soRang = soRang == null ? "" : soRang.trim();
    }

    /** @return hóa đơn */
    public HoaDon getHoaDon() {
        return hoaDon;
    }

    /**
     * Cập nhật hóa đơn.
     * @param hoaDon hóa đơn
     */
    public void setHoaDon(HoaDon hoaDon) {
        if (this.hoaDon == hoaDon) {
            return;
        }
        if (this.hoaDon != null && (this.hoaDon.chuaChiTiet(this)
                || getMaHoaDon() != null && (hoaDon == null
                        || !getMaHoaDon().equals(hoaDon.getMaHoaDon())))) {
            throw new IllegalArgumentException(MaThongBao.HD03);
        }
        this.hoaDon = hoaDon;
    }

    /** @return mã hóa đơn, hoặc null nếu chưa có liên kết */
    public String getMaHoaDon() {
        return hoaDon == null ? null : hoaDon.getMaHoaDon();
    }

    /** @param maHoaDon mã hóa đơn cần gán */
    public void setMaHoaDon(String maHoaDon) {
        if (!Objects.equals(getMaHoaDon(), maHoaDon)) {
            setHoaDon(maHoaDon == null ? null : new HoaDon(maHoaDon));
        }
    }

    /**
     * Cập nhật số lượng.
     * @param soLuong số lượng
     */
    @Override
    public void setSoLuong(int soLuong) {
        kiemTraCoTheSua();
        if (soLuong <= 0) {
            throw new IllegalArgumentException(MaThongBao.VL12);
        }
        super.setSoLuong(soLuong);
    }

    /**
     * Cập nhật đơn giá.
     * @param donGia đơn giá
     */
    @Override
    public void setDonGia(BigDecimal donGia) {
        kiemTraCoTheSua();
        if (donGia == null || donGia.signum() < 0) {
            throw new IllegalArgumentException(MaThongBao.VL06);
        }
        super.setDonGia(donGia);
    }

    /**
     * Cập nhật dịch vụ.
     * @param dichVu dịch vụ
     */
    @Override
    public void setDichVu(DichVu dichVu) {
        kiemTraCoTheSua();
        kiemTraMaDichVu(dichVu == null ? null : dichVu.getMaDichVu());
        super.setDichVu(dichVu);
    }

    /**
     * Cập nhật mã dịch vụ.
     * @param maDichVu mã dịch vụ
     */
    @Override
    public void setMaDichVu(String maDichVu) {
        kiemTraCoTheSua();
        kiemTraMaDichVu(maDichVu);
        super.setMaDichVu(maDichVu);
    }

    /**
     * Kiểm tra mã dịch vụ.
     * @param maDichVu mã dịch vụ
     */
    private void kiemTraMaDichVu(String maDichVu) {
        if (hoaDon != null && hoaDon.chuaChiTiet(this)
                && !Objects.equals(getMaDichVu(), maDichVu)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
    }

    /** Kiểm tra có thể sửa. */
    private void kiemTraCoTheSua() {
        if (hoaDon != null) {
            hoaDon.kiemTraChuaThanhToan();
        }
    }

    /**
     * Tạo chuỗi hiển thị cho chi tiết hóa đơn.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "ChiTietHoaDon[" + Objects.toString(getMaHoaDon(), "") + ", "
                + Objects.toString(getMaDichVu(), "") + ", " + getSoLuong() + ", " + getThanhTien() + "]";
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của chi tiết hóa đơn.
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
        ChiTietHoaDon other = (ChiTietHoaDon) obj;
        return getMaHoaDon() != null && !getMaHoaDon().isBlank() && getMaDichVu() != null
                && !getMaDichVu().isBlank() && getMaHoaDon().equals(other.getMaHoaDon())
                && getMaDichVu().equals(other.getMaDichVu())
                && Objects.equals(soRang, other.soRang);
    }

    /**
     * Cung cấp mã băm dùng khi lưu chi tiết hóa đơn trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
