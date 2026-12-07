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
    private String maHoaDon;
    private LocalDateTime ngayThu;
    private String hinhThucThanhToan; // TIEN_MAT | CHUYEN_KHOAN
    private boolean daThanhToan;
    private BigDecimal tienKhachDua;

    // Quan he doi tuong
    private BenhNhan benhNhan; // khach hang
    private NhanVien nhanVien; // nhan vien lap hoa don
    private PhieuKham phieuKham; // luot kham (NULL voi hoa don phi kham)

    // Thuoc tinh dan xuat: chi entity duoc phep tinh lai, ben ngoai chi doc
    private final List<ChiTietHoaDon> chiTiets = new ArrayList<>();

    public HoaDon() {
    }

    public HoaDon(String maHoaDon) {
        this.maHoaDon = maHoaDon;
    }

    public void themChiTiet(ChiTietHoaDon chiTiet) {
        kiemTraChuaThanhToan();
        if (chiTiet == null || chiTiet.getMaDichVu() == null || chiTiet.getMaDichVu().isBlank()
                || chiTiet.getSoLuong() <= 0 || chiTiet.getDonGia() == null
                || chiTiet.getDonGia().signum() < 0) {
            throw new IllegalArgumentException(MaThongBao.HD01);
        }
        if (chiTiets.stream().anyMatch(ct -> ct.getMaDichVu().equals(chiTiet.getMaDichVu())
                && Objects.equals(ct.getSoRang(), chiTiet.getSoRang()))) {
            throw new IllegalArgumentException(MaThongBao.HD02);
        }
        chiTiet.setHoaDon(this);
        chiTiets.add(chiTiet);
    }

    public List<ChiTietHoaDon> getChiTiets() {
        return Collections.unmodifiableList(chiTiets);
    }

    public BigDecimal getTongTien() {
        return chiTiets.stream().map(ChiTietHoaDon::getThanhTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    boolean chuaChiTiet(ChiTietHoaDon chiTiet) {
        return chiTiets.stream().anyMatch(ct -> ct == chiTiet);
    }

    void kiemTraChuaThanhToan() {
        if (daThanhToan) {
            throw new IllegalStateException(MaThongBao.HD04);
        }
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(String maHoaDon) {
        if (this.maHoaDon != null && !Objects.equals(this.maHoaDon, maHoaDon)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maHoaDon = maHoaDon;
    }

    public LocalDateTime getNgayThu() {
        return ngayThu;
    }

    public void setNgayThu(LocalDateTime ngayThu) {
        kiemTraChuaThanhToan();
        this.ngayThu = ngayThu;
    }

    public String getHinhThucThanhToan() {
        return hinhThucThanhToan;
    }

    public void setHinhThucThanhToan(String hinhThucThanhToan) {
        kiemTraChuaThanhToan();
        if (!"TIEN_MAT".equals(hinhThucThanhToan) && !"CHUYEN_KHOAN".equals(hinhThucThanhToan)) {
            throw new IllegalArgumentException(MaThongBao.HD05);
        }
        this.hinhThucThanhToan = hinhThucThanhToan;
    }

    public boolean isDaThanhToan() {
        return daThanhToan;
    }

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

    public BigDecimal getTienKhachDua() {
        return tienKhachDua;
    }

    public void setTienKhachDua(BigDecimal tienKhachDua) {
        kiemTraChuaThanhToan();
        if (tienKhachDua != null && tienKhachDua.signum() < 0) {
            throw new IllegalArgumentException(MaThongBao.HD06);
        }
        this.tienKhachDua = tienKhachDua;
    }

    public String getHinhThucString() {
        if (hinhThucThanhToan == null) {
            return "";
        }
        return "TIEN_MAT".equals(hinhThucThanhToan) ? "Tiền mặt" : "Chuyển khoản";
    }

    // ---- Quan he BenhNhan (khach hang) ----
    public BenhNhan getBenhNhan() {
        return benhNhan;
    }

    public void setBenhNhan(BenhNhan benhNhan) {
        kiemTraChuaThanhToan();
        this.benhNhan = benhNhan;
    }

    public String getMaBenhNhan() {
        return benhNhan != null ? benhNhan.getMaBenhNhan() : null;
    }

    public void setMaBenhNhan(String maBenhNhan) {
        if (maBenhNhan == null || benhNhan == null || !maBenhNhan.equals(benhNhan.getMaBenhNhan())) {
            kiemTraChuaThanhToan();
            benhNhan = maBenhNhan == null ? null : new BenhNhan(maBenhNhan);
        }
    }

    public String getBenhNhanString() {
        return benhNhan == null ? "" : benhNhan.getMaBenhNhan() + " - " + benhNhan.getHoTen();
    }

    public String getTenBenhNhan() {
        return benhNhan != null ? benhNhan.getHoTen() : null;
    }

    // ---- Quan he NhanVien (nhan vien lap) ----
    public NhanVien getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(NhanVien nhanVien) {
        kiemTraChuaThanhToan();
        this.nhanVien = nhanVien;
    }

    public String getMaNhanVien() {
        return nhanVien != null ? nhanVien.getMaNhanVien() : null;
    }

    public void setMaNhanVien(String maNhanVien) {
        if (maNhanVien == null || nhanVien == null || !maNhanVien.equals(nhanVien.getMaNhanVien())) {
            kiemTraChuaThanhToan();
            nhanVien = maNhanVien == null ? null : new NhanVien(maNhanVien);
        }
    }

    public String getNhanVienString() {
        return nhanVien == null ? "" : nhanVien.getMaNhanVien() + " - " + nhanVien.getHoTen();
    }

    // ---- Quan he PhieuKham (luot kham cuoi luot) ----
    public PhieuKham getPhieuKham() {
        return phieuKham;
    }

    public void setPhieuKham(PhieuKham phieuKham) {
        kiemTraChuaThanhToan();
        this.phieuKham = phieuKham;
    }

    public String getMaPhieuKham() {
        return phieuKham != null ? phieuKham.getMaPhieuKham() : null;
    }

    public void setMaPhieuKham(String maPhieuKham) {
        if (maPhieuKham == null || phieuKham == null || !maPhieuKham.equals(phieuKham.getMaPhieuKham())) {
            kiemTraChuaThanhToan();
            phieuKham = maPhieuKham == null ? null : new PhieuKham(maPhieuKham);
        }
    }

    /** Thuoc tinh dan xuat: tienThua = tienKhachDua - tongTien (chi doc, khong co setter). */
    public BigDecimal getTienThua() {
        if (tienKhachDua == null || tienKhachDua.compareTo(getTongTien()) < 0) {
            return null;
        }
        return tienKhachDua.subtract(getTongTien());
    }

    @Override
    public String toString() {
        return "HoaDon[" + Objects.toString(maHoaDon, "") + ", " + getTongTien() + "]";
    }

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

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }
}
