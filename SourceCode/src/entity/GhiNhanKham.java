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
    /** Vị trí áp dụng ghi nhận trên răng hoặc hàm. */
    public enum PhamVi {
        THEO_RANG("Theo răng"), HAM_TREN("Hàm trên"), HAM_DUOI("Hàm dưới"), HAI_HAM("Hai hàm"),
        KHAC("Khác / khám chung");

        /** Nhãn hiển thị trên giao diện. */
        private final String nhan;

        /**
         * Gán tên hiển thị cho phạm vi khám.
         * @param nhan nhãn hiển thị
         */
        PhamVi(String nhan) {
            this.nhan = nhan;
        }

        /**
         * Tạo chuỗi hiển thị cho phạm vi.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        @Override
        public String toString() {
            return nhan;
        }
    }

    /** Các trạng thái của ghi nhận khám. */
    public enum TrangThai {
        GHI_NHAN("Khám / ghi nhận"), CHO_THUC_HIEN("Chờ thực hiện"), DANG_THUC_HIEN("Đang thực hiện"),
        DA_THUC_HIEN("Đã thực hiện"), CO_KET_QUA("Có kết quả"), HUY("Đã hủy");

        /** Nhãn hiển thị trên giao diện. */
        private final String nhan;

        /**
         * Gán tên hiển thị cho trạng thái.
         * @param nhan nhãn hiển thị
         */
        TrangThai(String nhan) {
            this.nhan = nhan;
        }

        /**
         * Tạo chuỗi hiển thị cho trạng thái.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        @Override
        public String toString() {
            return nhan;
        }
    }

    /** Hạng mục. */
    private KeHoachDieuTri.HangMuc hangMuc;
    /** Ngày thực hiện. */
    private LocalDateTime ngayThucHien;

    /** Mã ghi nhận. */
    private String maGhiNhan;
    /** Phiếu khám. */
    private PhieuKham phieuKham;
    /** Phạm vi. */
    private PhamVi phamVi = PhamVi.KHAC;
    /** Danh sách răng. */
    private final Set<String> dsRang = new LinkedHashSet<>();
    /** Vị trí khác. */
    private String viTriKhac;
    /** Chẩn đoán. */
    private String chanDoan;
    /** Nội dung nghiệp vụ được ghi nhận. */
    private String noiDung;
    /** Kết quả. */
    private String ketQua;
    /** Trạng thái của ghi nhận khám. */
    private TrangThai trangThai = TrangThai.GHI_NHAN;
    /** Người ghi. */
    private NhanVien nguoiGhi;
    /** Thời điểm. */
    private LocalDateTime thoiDiem;

    /** Khởi tạo ghi nhận khám. */
    public GhiNhanKham() {
    }

    /**
     * Tạo ghi nhận khám từ mã định danh.
     * @param maGhiNhan mã ghi nhận
     */
    public GhiNhanKham(String maGhiNhan) {
        this.maGhiNhan = maGhiNhan;
    }

    /** @return hạng mục */
    public KeHoachDieuTri.HangMuc getHangMuc() {
        return hangMuc;
    }

    /** @param hangMuc hạng mục cần gán */
    public void setHangMuc(KeHoachDieuTri.HangMuc hangMuc) {
        this.hangMuc = hangMuc;
    }

    /** @return ngày thực hiện */
    public LocalDateTime getNgayThucHien() {
        return ngayThucHien;
    }

    /** @param ngayThucHien ngày thực hiện cần gán */
    public void setNgayThucHien(LocalDateTime ngayThucHien) {
        this.ngayThucHien = ngayThucHien;
    }

    /** @return mã ghi nhận */
    public String getMaGhiNhan() {
        return maGhiNhan;
    }

    /**
     * Gán mã ghi nhận lần đầu và bảo vệ mã đã cấp.
     * @param maGhiNhan mã ghi nhận
     */
    public void setMaGhiNhan(String maGhiNhan) {
        if (this.maGhiNhan != null && !Objects.equals(this.maGhiNhan, maGhiNhan)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maGhiNhan = maGhiNhan;
    }

    /** @return phiếu khám */
    public PhieuKham getPhieuKham() {
        return phieuKham;
    }

    /** @param phieuKham phiếu khám cần gán */
    public void setPhieuKham(PhieuKham phieuKham) {
        this.phieuKham = phieuKham;
    }

    /** @return phạm vi */
    public PhamVi getPhamVi() {
        return phamVi;
    }

    /** @param phamVi phạm vi cần gán */
    public void setPhamVi(PhamVi phamVi) {
        this.phamVi = phamVi;
    }

    /** @return danh sách răng */
    public Set<String> getDsRang() {
        return Collections.unmodifiableSet(dsRang);
    }

    /**
     * Cập nhật danh sách răng.
     * @param value danh sách răng cần gán
     */
    public void setDsRang(Collection<String> value) {
        Set<String> moi = value == null ? Set.of() : new LinkedHashSet<>(value);
        if (moi.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(MaThongBao.EN02);
        }
        dsRang.clear();
        dsRang.addAll(moi);
    }

    /** @return số răng */
    public String getSoRang() {
        return String.join(",", dsRang);
    }

    /** @return vị trí string */
    public String getViTriString() {
        return phamVi == PhamVi.THEO_RANG ? "Răng " + getSoRang()
                : phamVi + (viTriKhac == null ? "" : " · " + viTriKhac);
    }

    /** @return vị trí khác */
    public String getViTriKhac() {
        return viTriKhac;
    }

    /** @param viTriKhac vị trí khác cần gán */
    public void setViTriKhac(String viTriKhac) {
        this.viTriKhac = viTriKhac;
    }

    /** @return chẩn đoán */
    public String getChanDoan() {
        return chanDoan;
    }

    /** @param chanDoan chẩn đoán cần gán */
    public void setChanDoan(String chanDoan) {
        this.chanDoan = chanDoan;
    }

    /** @return nội dung */
    public String getNoiDung() {
        return noiDung;
    }

    /** @param noiDung nội dung cần gán */
    public void setNoiDung(String noiDung) {
        this.noiDung = noiDung;
    }

    /** @return kết quả */
    public String getKetQua() {
        return ketQua;
    }

    /** @param ketQua kết quả cần gán */
    public void setKetQua(String ketQua) {
        this.ketQua = ketQua;
    }

    /** @return trạng thái */
    public TrangThai getTrangThai() {
        return trangThai;
    }

    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(TrangThai trangThai) {
        this.trangThai = trangThai;
    }

    /** @return người ghi */
    public NhanVien getNguoiGhi() {
        return nguoiGhi;
    }

    /** @param nguoiGhi người ghi cần gán */
    public void setNguoiGhi(NhanVien nguoiGhi) {
        this.nguoiGhi = nguoiGhi;
    }

    /** @return thời điểm */
    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    /** @param thoiDiem thời điểm cần gán */
    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của ghi nhận khám.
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
        GhiNhanKham other = (GhiNhanKham) obj;
        return maGhiNhan != null && !maGhiNhan.isBlank() && maGhiNhan.equals(other.maGhiNhan);
    }

    /**
     * Cung cấp mã băm dùng khi lưu ghi nhận khám trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho ghi nhận khám.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "GhiNhanKham[" + Objects.toString(maGhiNhan, "") + "]";
    }
}
