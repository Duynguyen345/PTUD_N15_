package entity;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import util.MaThongBao;

/** Một ghi nhận chuyên môn tại một vị trí. Dịch vụ tính phí nằm riêng trong ChiDinhDichVu. */
public class GhiNhanKham {
    public enum PhamVi {
        THEO_RANG("Theo răng"), HAM_TREN("Hàm trên"), HAM_DUOI("Hàm dưới"), HAI_HAM("Hai hàm"),
        KHAC("Khác / khám chung");

        private final String nhan;

        PhamVi(String nhan) {
            this.nhan = nhan;
        }

        @Override
        public String toString() {
            return nhan;
        }
    }

    public enum TrangThai {
        GHI_NHAN("Khám / ghi nhận"), CHO_THUC_HIEN("Chờ thực hiện"), DANG_THUC_HIEN("Đang thực hiện"),
        DA_THUC_HIEN("Đã thực hiện"), CO_KET_QUA("Có kết quả"), HUY("Đã hủy");

        private final String nhan;

        TrangThai(String nhan) {
            this.nhan = nhan;
        }

        @Override
        public String toString() {
            return nhan;
        }
    }

    private KeHoachDieuTri.HangMuc hangMuc;
    private LocalDateTime ngayThucHien;

    private String maGhiNhan;
    private PhieuKham phieuKham;
    private PhamVi phamVi = PhamVi.KHAC;
    private final Set<String> dsRang = new LinkedHashSet<>();
    private String viTriKhac;
    private String chanDoan;
    private String noiDung;
    private String ketQua;
    private TrangThai trangThai = TrangThai.GHI_NHAN;
    private NhanVien nguoiGhi;
    private LocalDateTime thoiDiem;

    public GhiNhanKham() {
    }

    public GhiNhanKham(String maGhiNhan) {
        this.maGhiNhan = maGhiNhan;
    }

    public KeHoachDieuTri.HangMuc getHangMuc() {
        return hangMuc;
    }

    public void setHangMuc(KeHoachDieuTri.HangMuc hangMuc) {
        this.hangMuc = hangMuc;
    }

    public LocalDateTime getNgayThucHien() {
        return ngayThucHien;
    }

    public void setNgayThucHien(LocalDateTime ngayThucHien) {
        this.ngayThucHien = ngayThucHien;
    }

    public String getMaGhiNhan() {
        return maGhiNhan;
    }

    public void setMaGhiNhan(String maGhiNhan) {
        if (this.maGhiNhan != null && !Objects.equals(this.maGhiNhan, maGhiNhan)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maGhiNhan = maGhiNhan;
    }

    public PhieuKham getPhieuKham() {
        return phieuKham;
    }

    public void setPhieuKham(PhieuKham phieuKham) {
        this.phieuKham = phieuKham;
    }

    public PhamVi getPhamVi() {
        return phamVi;
    }

    public void setPhamVi(PhamVi phamVi) {
        this.phamVi = phamVi;
    }

    public Set<String> getDsRang() {
        return Collections.unmodifiableSet(dsRang);
    }

    public void setDsRang(Collection<String> value) {
        Set<String> moi = value == null ? Set.of() : new LinkedHashSet<>(value);
        if (moi.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(MaThongBao.EN02);
        }
        dsRang.clear();
        dsRang.addAll(moi);
    }

    public String getSoRang() {
        return String.join(",", dsRang);
    }

    public String getViTriString() {
        return phamVi == PhamVi.THEO_RANG ? "Răng " + getSoRang()
                : phamVi + (viTriKhac == null ? "" : " · " + viTriKhac);
    }

    public String getViTriKhac() {
        return viTriKhac;
    }

    public void setViTriKhac(String viTriKhac) {
        this.viTriKhac = viTriKhac;
    }

    public String getChanDoan() {
        return chanDoan;
    }

    public void setChanDoan(String chanDoan) {
        this.chanDoan = chanDoan;
    }

    public String getNoiDung() {
        return noiDung;
    }

    public void setNoiDung(String noiDung) {
        this.noiDung = noiDung;
    }

    public String getKetQua() {
        return ketQua;
    }

    public void setKetQua(String ketQua) {
        this.ketQua = ketQua;
    }

    public TrangThai getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThai trangThai) {
        this.trangThai = trangThai;
    }

    public NhanVien getNguoiGhi() {
        return nguoiGhi;
    }

    public void setNguoiGhi(NhanVien nguoiGhi) {
        this.nguoiGhi = nguoiGhi;
    }

    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        GhiNhanKham other = (GhiNhanKham) obj;
        return maGhiNhan != null && !maGhiNhan.isBlank() && maGhiNhan.equals(other.maGhiNhan);
    }

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "GhiNhanKham[" + Objects.toString(maGhiNhan, "") + "]";
    }
}
