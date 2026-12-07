package entity;

import java.math.BigDecimal;
import java.util.Objects;
import util.MaThongBao;

/** Dòng thu tiền giữ đơn giá lúc lập, độc lập với giá danh mục về sau. */
public class ChiTietHoaDon extends DongDichVu {
    private HoaDon hoaDon;
    private String soRang = "";

    public ChiTietHoaDon() {
    }

    public ChiTietHoaDon(String maHoaDon, String maDichVu, int soLuong, BigDecimal donGia) {
        this(maHoaDon, maDichVu, "", soLuong, donGia);
    }

    public ChiTietHoaDon(String maHoaDon, String maDichVu, String soRang, int soLuong, BigDecimal donGia) {
        setMaHoaDon(maHoaDon);
        setMaDichVu(maDichVu);
        setSoRang(soRang);
        setSoLuong(soLuong);
        setDonGia(donGia);
    }

    public String getSoRang() {
        return soRang;
    }

    public void setSoRang(String soRang) {
        kiemTraCoTheSua();
        this.soRang = soRang == null ? "" : soRang.trim();
    }

    public HoaDon getHoaDon() {
        return hoaDon;
    }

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

    public String getMaHoaDon() {
        return hoaDon == null ? null : hoaDon.getMaHoaDon();
    }

    public void setMaHoaDon(String maHoaDon) {
        if (!Objects.equals(getMaHoaDon(), maHoaDon)) {
            setHoaDon(maHoaDon == null ? null : new HoaDon(maHoaDon));
        }
    }

    @Override
    public void setSoLuong(int soLuong) {
        kiemTraCoTheSua();
        if (soLuong <= 0) {
            throw new IllegalArgumentException(MaThongBao.VL12);
        }
        super.setSoLuong(soLuong);
    }

    @Override
    public void setDonGia(BigDecimal donGia) {
        kiemTraCoTheSua();
        if (donGia == null || donGia.signum() < 0) {
            throw new IllegalArgumentException(MaThongBao.VL06);
        }
        super.setDonGia(donGia);
    }

    @Override
    public void setDichVu(DichVu dichVu) {
        kiemTraCoTheSua();
        kiemTraMaDichVu(dichVu == null ? null : dichVu.getMaDichVu());
        super.setDichVu(dichVu);
    }

    @Override
    public void setMaDichVu(String maDichVu) {
        kiemTraCoTheSua();
        kiemTraMaDichVu(maDichVu);
        super.setMaDichVu(maDichVu);
    }

    private void kiemTraMaDichVu(String maDichVu) {
        if (hoaDon != null && hoaDon.chuaChiTiet(this)
                && !Objects.equals(getMaDichVu(), maDichVu)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
    }

    private void kiemTraCoTheSua() {
        if (hoaDon != null) {
            hoaDon.kiemTraChuaThanhToan();
        }
    }

    @Override
    public String toString() {
        return "ChiTietHoaDon[" + Objects.toString(getMaHoaDon(), "") + ", "
                + Objects.toString(getMaDichVu(), "") + ", " + getSoLuong() + ", " + getThanhTien() + "]";
    }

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

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
