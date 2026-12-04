package entity;

import java.math.BigDecimal;
import java.util.Objects;
import util.MaThongBao;

public class DichVu {
    public enum PhamViApDung {
        LINH_HOAT, THEO_RANG, TOAN_CANH
    }

    private PhamViApDung phamViApDung = PhamViApDung.LINH_HOAT;
    private String maDichVu;
    private String tenDichVu;
    private BigDecimal donGiaNiemYet;
    private TrangThaiDichVu trangThai;

    private String nhomDichVu = "Chưa phân nhóm";
    private String donViTinh = "Lần";

    public DichVu() {
    }

    public DichVu(String maDichVu) {
        this.maDichVu = maDichVu;
    }

    public DichVu(String maDichVu, String tenDichVu, BigDecimal donGiaNiemYet, TrangThaiDichVu trangThai) {
        this.maDichVu = maDichVu;
        this.tenDichVu = tenDichVu;
        this.donGiaNiemYet = donGiaNiemYet;
        this.trangThai = trangThai;
    }

    public String getMaDichVu() {
        return maDichVu;
    }

    public void setMaDichVu(String maDichVu) {
        if (this.maDichVu != null && !Objects.equals(this.maDichVu, maDichVu)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maDichVu = maDichVu;
    }

    public String getTenDichVu() {
        return tenDichVu;
    }

    public void setTenDichVu(String tenDichVu) {
        this.tenDichVu = tenDichVu;
    }

    public BigDecimal getDonGiaNiemYet() {
        return donGiaNiemYet;
    }

    public void setDonGiaNiemYet(BigDecimal donGiaNiemYet) {
        this.donGiaNiemYet = donGiaNiemYet;
    }

    public TrangThaiDichVu getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiDichVu trangThai) {
        this.trangThai = trangThai;
    }

    public PhamViApDung getPhamViApDung() {
        return phamViApDung;
    }

    public void setPhamViApDung(PhamViApDung phamViApDung) {
        this.phamViApDung = phamViApDung;
    }

    public String getNhomDichVu() {
        return nhomDichVu;
    }

    public void setNhomDichVu(String nhomDichVu) {
        this.nhomDichVu = nhomDichVu;
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String donViTinh) {
        this.donViTinh = donViTinh;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        DichVu other = (DichVu) obj;
        return maDichVu != null && !maDichVu.isBlank() && maDichVu.equals(other.maDichVu);
    }

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return maDichVu + " - " + tenDichVu;
    }
}
