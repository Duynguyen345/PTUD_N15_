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

    /** Đang mở. */
    public static final String DANG_MO = "DANG_MO";
    /** Đã chốt. */
    public static final String DA_CHOT = "DA_CHOT";

    /** Mã ca. */
    private String maCa;
    private NhanVien nhanVien; // nhân viên mở ca
    /** Thời gian mở. */
    private LocalDateTime thoiGianMo;
    private LocalDateTime thoiGianChot; // NULL = đang mở
    private BigDecimal doanhThuDichVu; // snapshot lúc chốt
    private BigDecimal phiThuHo; // snapshot lúc chốt
    private String trangThai; // DANG_MO | DA_CHOT

    /** Khởi tạo ca thu ngân. */
    public CaThuNgan() {
    }

    /**
     * Tạo ca thu ngân từ mã định danh.
     * @param maCa mã ca
     */
    public CaThuNgan(String maCa) {
        this.maCa = maCa;
    }

    /** @return mã ca */
    public String getMaCa() {
        return maCa;
    }

    /**
     * Gán mã ca lần đầu và bảo vệ mã đã cấp.
     * @param maCa mã ca
     */
    public void setMaCa(String maCa) {
        if (this.maCa != null && !Objects.equals(this.maCa, maCa)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maCa = maCa;
    }

    /** @return nhân viên */
    public NhanVien getNhanVien() {
        return nhanVien;
    }

    /** @param nhanVien nhân viên cần gán */
    public void setNhanVien(NhanVien nhanVien) {
        this.nhanVien = nhanVien;
    }

    /** @return mã nhân viên */
    public String getMaNhanVien() {
        return nhanVien != null ? nhanVien.getMaNhanVien() : null;
    }

    /** @param maNhanVien mã nhân viên cần gán */
    public void setMaNhanVien(String maNhanVien) {
        if (maNhanVien == null || nhanVien == null || !maNhanVien.equals(nhanVien.getMaNhanVien())) {
            nhanVien = maNhanVien == null ? null : new NhanVien(maNhanVien);
        }
    }

    /** @return thông tin hiển thị của nhân viên */
    public String getNhanVienString() {
        return nhanVien == null ? "" : nhanVien.getMaNhanVien() + " - " + nhanVien.getHoTen();
    }

    /** @return thời gian mở */
    public LocalDateTime getThoiGianMo() {
        return thoiGianMo;
    }

    /** @param thoiGianMo thời gian mở cần gán */
    public void setThoiGianMo(LocalDateTime thoiGianMo) {
        this.thoiGianMo = thoiGianMo;
    }

    /** @return thời gian chốt */
    public LocalDateTime getThoiGianChot() {
        return thoiGianChot;
    }

    /** @param thoiGianChot thời gian chốt cần gán */
    public void setThoiGianChot(LocalDateTime thoiGianChot) {
        this.thoiGianChot = thoiGianChot;
    }

    /** @return doanh thu dịch vụ */
    public BigDecimal getDoanhThuDichVu() {
        return doanhThuDichVu;
    }

    /** @param doanhThuDichVu doanh thu dịch vụ cần gán */
    public void setDoanhThuDichVu(BigDecimal doanhThuDichVu) {
        this.doanhThuDichVu = doanhThuDichVu;
    }

    /** @return phí thu hộ */
    public BigDecimal getPhiThuHo() {
        return phiThuHo;
    }

    /** @param phiThuHo phí thu hộ cần gán */
    public void setPhiThuHo(BigDecimal phiThuHo) {
        this.phiThuHo = phiThuHo;
    }

    /** @return trạng thái */
    public String getTrangThai() {
        return trangThai;
    }

    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    /**
     * Kiểm tra đang mở.
     * @return true nếu ca còn mở
     */
    public boolean isDangMo() {
        return DANG_MO.equals(trangThai);
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của ca thu ngân.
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
        CaThuNgan other = (CaThuNgan) obj;
        return maCa != null && !maCa.isBlank() && maCa.equals(other.maCa);
    }

    /**
     * Cung cấp mã băm dùng khi lưu ca thu ngân trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho ca thu ngân.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "CaThuNgan[" + Objects.toString(maCa, "") + "]";
    }
}
