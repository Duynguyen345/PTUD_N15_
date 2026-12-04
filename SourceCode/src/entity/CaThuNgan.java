package entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import util.MaThongBao;

/**
 * Ca làm việc của thu ngân (mẫu quản lý ca POS): Mở ca → thu trong ca → CHỐT CA
 * (snapshot doanh thu + xác nhận) → nhân viên sau Nhận ca.
 */
public class CaThuNgan {

    public static final String DANG_MO = "DANG_MO";
    public static final String DA_CHOT = "DA_CHOT";

    private String maCa;
    private NhanVien nhanVien; // nhân viên mở ca
    private LocalDateTime thoiGianMo;
    private LocalDateTime thoiGianChot; // NULL = đang mở
    private BigDecimal doanhThuDichVu; // snapshot lúc chốt
    private BigDecimal phiThuHo; // snapshot lúc chốt
    private String trangThai; // DANG_MO | DA_CHOT

    public CaThuNgan() {
    }

    public CaThuNgan(String maCa) {
        this.maCa = maCa;
    }

    public String getMaCa() {
        return maCa;
    }

    public void setMaCa(String maCa) {
        if (this.maCa != null && !Objects.equals(this.maCa, maCa)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maCa = maCa;
    }

    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        this.nhanVien = nhanVien;
    }

    public String getMaNhanVien() {
        return nhanVien != null ? nhanVien.getMaNhanVien() : null;
    }

    public void setMaNhanVien(String maNhanVien) {
        if (maNhanVien == null || nhanVien == null || !maNhanVien.equals(nhanVien.getMaNhanVien())) {
            nhanVien = maNhanVien == null ? null : new NhanVien(maNhanVien);
        }
    }

    public String getNhanVienString() {
        return nhanVien == null ? "" : nhanVien.getMaNhanVien() + " - " + nhanVien.getHoTen();
    }

    public LocalDateTime getThoiGianMo() {
        return thoiGianMo;
    }

    public void setThoiGianMo(LocalDateTime thoiGianMo) {
        this.thoiGianMo = thoiGianMo;
    }

    public LocalDateTime getThoiGianChot() {
        return thoiGianChot;
    }

    public void setThoiGianChot(LocalDateTime thoiGianChot) {
        this.thoiGianChot = thoiGianChot;
    }

    public BigDecimal getDoanhThuDichVu() {
        return doanhThuDichVu;
    }

    public void setDoanhThuDichVu(BigDecimal doanhThuDichVu) {
        this.doanhThuDichVu = doanhThuDichVu;
    }

    public BigDecimal getPhiThuHo() {
        return phiThuHo;
    }

    public void setPhiThuHo(BigDecimal phiThuHo) {
        this.phiThuHo = phiThuHo;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public boolean isDangMo() {
        return DANG_MO.equals(trangThai);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        CaThuNgan other = (CaThuNgan) obj;
        return maCa != null && !maCa.isBlank() && maCa.equals(other.maCa);
    }

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "CaThuNgan[" + Objects.toString(maCa, "") + "]";
    }
}
