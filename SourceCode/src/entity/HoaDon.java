package entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import util.MaThongBao;

/** Hóa đơn thu tiền; tổng tiền luôn được tính từ các chi tiết đã nạp. */
public class HoaDon {
    /** Mã định danh của hóa đơn. */
    private String maHoaDon;
    /** Ngày thu tiền. */
    private LocalDateTime ngayThu;
    private String hinhThucThanhToan; // TIEN_MAT | CHUYEN_KHOAN
    /** Đánh dấu hóa đơn đã hoàn tất thanh toán. */
    private boolean daThanhToan;
    /** Tiền khách đưa. */
    private BigDecimal tienKhachDua;

    // Liên kết của phiếu với các thực thể liên quan.
    private BenhNhan benhNhan; // khach hang
    private NhanVien nhanVien; // nhan vien lap hoa don
    private PhieuKham phieuKham; // luot kham (NULL voi hoa don phi kham)

    // Thuoc tinh dan xuat: chi entity duoc phep tinh lai, ben ngoai chi doc
    /** Các dòng chi tiết của hóa đơn. */
    private final List<ChiTietHoaDon> chiTiets = new ArrayList<>();

    /** Khởi tạo hóa đơn. */
    public HoaDon() {
    }

    /**
     * Tạo hóa đơn từ mã định danh.
     * @param maHoaDon mã hóa đơn
     */
    public HoaDon(String maHoaDon) {
        this.maHoaDon = maHoaDon;
    }

    /**
     * Thêm chi tiết.
     * @param chiTiet chi tiết
     */
    public void themChiTiet(ChiTietHoaDon chiTiet) {
        kiemTraChuaThanhToan();
        if (chiTiet == null || chiTiet.getMaDichVu() == null || chiTiet.getMaDichVu().isBlank()
                || chiTiet.getSoLuong() <= 0 || chiTiet.getDonGia() == null
                || chiTiet.getDonGia().signum() < 0) {
            throw new IllegalArgumentException(MaThongBao.HD01);
        }
        // Phân biệt dòng dịch vụ theo vị trí răng để phát hiện chỉ định trùng.
        if (chiTiets.stream().anyMatch(ct -> ct.getMaDichVu().equals(chiTiet.getMaDichVu())
                && Objects.equals(ct.getSoRang(), chiTiet.getSoRang()))) {
            throw new IllegalArgumentException(MaThongBao.HD02);
        }
        chiTiet.setHoaDon(this);
        chiTiets.add(chiTiet);
    }

    /** @return các dòng chi tiết */
    public List<ChiTietHoaDon> getChiTiets() {
        return Collections.unmodifiableList(chiTiets);
    }

    /** @return tổng tiền */
    public BigDecimal getTongTien() {
        return chiTiets.stream().map(ChiTietHoaDon::getThanhTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Kiểm tra hóa đơn đã có dòng dịch vụ tương ứng.
     * @param chiTiet chi tiết
     * @return true nếu dòng chi tiết đã thuộc hóa đơn
     */
    boolean chuaChiTiet(ChiTietHoaDon chiTiet) {
        return chiTiets.stream().anyMatch(ct -> ct == chiTiet);
    }

    /** Chặn chỉnh sửa chi tiết của hóa đơn đã thanh toán. */
    void kiemTraChuaThanhToan() {
        if (daThanhToan) {
            throw new IllegalStateException(MaThongBao.HD04);
        }
    }

    /** @return mã hóa đơn */
    public String getMaHoaDon() {
        return maHoaDon;
    }

    /**
     * Gán mã hóa đơn lần đầu và bảo vệ mã đã cấp.
     * @param maHoaDon mã hóa đơn
     */
    public void setMaHoaDon(String maHoaDon) {
        if (this.maHoaDon != null && !Objects.equals(this.maHoaDon, maHoaDon)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maHoaDon = maHoaDon;
    }

    /** @return ngày thu tiền */
    public LocalDateTime getNgayThu() {
        return ngayThu;
    }

    /**
     * Cập nhật ngày thu tiền.
     * @param ngayThu ngày thu tiền
     */
    public void setNgayThu(LocalDateTime ngayThu) {
        kiemTraChuaThanhToan();
        this.ngayThu = ngayThu;
    }

    /** @return hình thức thanh toán */
    public String getHinhThucThanhToan() {
        return hinhThucThanhToan;
    }

    /**
     * Cập nhật hình thức thanh toán.
     * @param hinhThucThanhToan hình thức thanh toán
     */
    public void setHinhThucThanhToan(String hinhThucThanhToan) {
        kiemTraChuaThanhToan();
        if (!"TIEN_MAT".equals(hinhThucThanhToan) && !"CHUYEN_KHOAN".equals(hinhThucThanhToan)) {
            throw new IllegalArgumentException(MaThongBao.HD05);
        }
        this.hinhThucThanhToan = hinhThucThanhToan;
    }

    /**
     * Kiểm tra đã thanh toán.
     * @return true nếu hóa đơn đã được thanh toán
     */
    public boolean isDaThanhToan() {
        return daThanhToan;
    }

    /**
     * Cập nhật đã thanh toán.
     * @param daThanhToan đã thanh toán
     */
    public void setDaThanhToan(boolean daThanhToan) {
        if (this.daThanhToan == daThanhToan) {
            return;
        }
        kiemTraChuaThanhToan();
        if (chiTiets.isEmpty()) {
            throw new IllegalStateException(MaThongBao.HD07);
        }
        if (hinhThucThanhToan == null) {
            throw new IllegalStateException(MaThongBao.HD05);
        }
        // CSDL cũ cho phép tiền khách đưa NULL; BUS luôn kiểm tra tiền cho giao dịch mới.
        if (tienKhachDua != null && tienKhachDua.compareTo(getTongTien()) < 0) {
            throw new IllegalArgumentException(MaThongBao.HD06);
        }
        this.daThanhToan = daThanhToan;
    }

    /** @return tiền khách đưa */
    public BigDecimal getTienKhachDua() {
        return tienKhachDua;
    }

    /**
     * Cập nhật tiền khách đưa.
     * @param tienKhachDua số tiền khách đã đưa
     */
    public void setTienKhachDua(BigDecimal tienKhachDua) {
        kiemTraChuaThanhToan();
        if (tienKhachDua != null && tienKhachDua.signum() < 0) {
            throw new IllegalArgumentException(MaThongBao.HD06);
        }
        this.tienKhachDua = tienKhachDua;
    }

    /** @return tên hình thức thanh toán */
    public String getHinhThucString() {
        if (hinhThucThanhToan == null) {
            return "";
        }
        return "TIEN_MAT".equals(hinhThucThanhToan) ? "Tiền mặt" : "Chuyển khoản";
    }

    // ---- Quan he BenhNhan (khach hang) ----
    /** @return bệnh nhân */
    public BenhNhan getBenhNhan() {
        return benhNhan;
    }

    /**
     * Cập nhật bệnh nhân.
     * @param benhNhan bệnh nhân
     */
    public void setBenhNhan(BenhNhan benhNhan) {
        kiemTraChuaThanhToan();
        this.benhNhan = benhNhan;
    }

    /** @return mã bệnh nhân */
    public String getMaBenhNhan() {
        return benhNhan != null ? benhNhan.getMaBenhNhan() : null;
    }

    /**
     * Cập nhật mã bệnh nhân.
     * @param maBenhNhan mã bệnh nhân
     */
    public void setMaBenhNhan(String maBenhNhan) {
        if (maBenhNhan == null || benhNhan == null || !maBenhNhan.equals(benhNhan.getMaBenhNhan())) {
            kiemTraChuaThanhToan();
            benhNhan = maBenhNhan == null ? null : new BenhNhan(maBenhNhan);
        }
    }

    /** @return thông tin hiển thị của bệnh nhân */
    public String getBenhNhanString() {
        return benhNhan == null ? "" : benhNhan.getMaBenhNhan() + " - " + benhNhan.getHoTen();
    }

    /** @return tên bệnh nhân */
    public String getTenBenhNhan() {
        return benhNhan != null ? benhNhan.getHoTen() : null;
    }

    // ---- Quan he NhanVien (nhan vien lap) ----
    /** @return nhân viên */
    public NhanVien getNhanVien() {
        return nhanVien;
    }

    /**
     * Cập nhật nhân viên.
     * @param nhanVien nhân viên
     */
    public void setNhanVien(NhanVien nhanVien) {
        kiemTraChuaThanhToan();
        this.nhanVien = nhanVien;
    }

    /** @return mã nhân viên */
    public String getMaNhanVien() {
        return nhanVien != null ? nhanVien.getMaNhanVien() : null;
    }

    /**
     * Cập nhật mã nhân viên.
     * @param maNhanVien mã nhân viên
     */
    public void setMaNhanVien(String maNhanVien) {
        if (maNhanVien == null || nhanVien == null || !maNhanVien.equals(nhanVien.getMaNhanVien())) {
            kiemTraChuaThanhToan();
            nhanVien = maNhanVien == null ? null : new NhanVien(maNhanVien);
        }
    }

    /** @return thông tin hiển thị của nhân viên */
    public String getNhanVienString() {
        return nhanVien == null ? "" : nhanVien.getMaNhanVien() + " - " + nhanVien.getHoTen();
    }

    // ---- Quan he PhieuKham (luot kham cuoi luot) ----
    /** @return phiếu khám */
    public PhieuKham getPhieuKham() {
        return phieuKham;
    }

    /**
     * Cập nhật phiếu khám.
     * @param phieuKham phiếu khám
     */
    public void setPhieuKham(PhieuKham phieuKham) {
        kiemTraChuaThanhToan();
        this.phieuKham = phieuKham;
    }

    /** @return mã phiếu khám */
    public String getMaPhieuKham() {
        return phieuKham != null ? phieuKham.getMaPhieuKham() : null;
    }

    /**
     * Cập nhật mã phiếu khám.
     * @param maPhieuKham mã phiếu khám
     */
    public void setMaPhieuKham(String maPhieuKham) {
        if (maPhieuKham == null || phieuKham == null || !maPhieuKham.equals(phieuKham.getMaPhieuKham())) {
            kiemTraChuaThanhToan();
            phieuKham = maPhieuKham == null ? null : new PhieuKham(maPhieuKham);
        }
    }

    /**
     * tienKhachDua - tongTien (chi doc, khong co setter).=Tính tiền thừa từ tiền khách đưa và tổng hóa đơn tại thời điểm đọc.= tienKhachDua - tongTien (chi doc, khong co setter).
     * @return tiền thừa
     */
    public BigDecimal getTienThua() {
        if (tienKhachDua == null || tienKhachDua.compareTo(getTongTien()) < 0) {
            return null;
        }
        return tienKhachDua.subtract(getTongTien());
    }

    /**
     * Tạo chuỗi hiển thị cho hóa đơn.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "HoaDon[" + Objects.toString(maHoaDon, "") + ", " + getTongTien() + "]";
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của hóa đơn.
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
        HoaDon other = (HoaDon) obj;
        return maHoaDon != null && !maHoaDon.isBlank() && maHoaDon.equals(other.maHoaDon);
    }

    /**
     * Cung cấp mã băm dùng khi lưu hóa đơn trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }
}
