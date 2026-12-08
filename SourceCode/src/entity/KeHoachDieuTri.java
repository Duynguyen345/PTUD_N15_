package entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import util.MaThongBao;

/** Kế hoạch của một bệnh nhân; các buổi thực tế là GhiNhanKham liên kết về từng phiếu. */
public class KeHoachDieuTri {
    /** Các trạng thái của kế hoạch điều trị. */
    public enum TrangThai {
        DU_KIEN("Dự kiến"), DANG_THUC_HIEN("Đang thực hiện"), HOAN_THANH("Hoàn thành"), TAM_HOAN("Tạm hoãn"),
        HUY("Hủy");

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

    /** Trạng thái đồng ý của bệnh nhân đối với hạng mục điều trị. */
    public enum DongY {
        CHUA_XAC_NHAN("Chưa xác nhận"), DONG_Y("Đồng ý"), TU_CHOI("Từ chối"), TRI_HOAN("Muốn trì hoãn");

        /** Nhãn hiển thị trên giao diện. */
        private final String nhan;

        /**
         * Gán nhãn cho lựa chọn của bệnh nhân.
         * @param nhan nhãn hiển thị
         */
        DongY(String nhan) {
            this.nhan = nhan;
        }

        /**
         * Lấy nhãn lựa chọn của bệnh nhân.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        @Override
        public String toString() {
            return nhan;
        }
    }

    /** Mã liên kết với kế hoạch điều trị. */
    private String maKeHoach;
    /** Bệnh nhân. */
    private BenhNhan benhNhan;
    /** Bác sĩ. */
    private NhanVien bacSi;
    /** Tên kế hoạch. */
    private String tenKeHoach;
    /** Chẩn đoán. */
    private String chanDoan;
    /** Mục tiêu. */
    private String mucTieu;
    /** Từ vấn. */
    private String tuVan;
    /** Lý do thay đổi. */
    private String lyDoThayDoi;
    /** Ghi chú. */
    private String ghiChu;
    /** Đồng ý. */
    private DongY dongY = DongY.CHUA_XAC_NHAN;
    /** Trạng thái của kế hoạch điều trị. */
    private TrangThai trangThai = TrangThai.DU_KIEN;
    /** Số buổi dự kiến. */
    private Integer soBuoiDuKien;
    /** Số phiên bản dùng để phát hiện hồ sơ đã được cập nhật ở nơi khác. */
    private int phienBan = 0;
    /** Thời điểm. */
    private LocalDateTime thoiDiem;
    /** Danh sách hạng mục. */
    private final List<HangMuc> dsHangMuc = new ArrayList<>();
    /** Danh sách thực hiện. */
    private final List<GhiNhanKham> dsThucHien = new ArrayList<>();

    /** Khởi tạo kế hoạch điều trị. */
    public KeHoachDieuTri() {
    }

    /**
     * Tạo kế hoạch điều trị từ mã định danh.
     * @param ma mã định danh cần xử lý
     */
    public KeHoachDieuTri(String ma) {
        maKeHoach = ma;
    }

    /** @return mã kế hoạch */
    public String getMaKeHoach() {
        return maKeHoach;
    }

    /**
     * Gán mã kế hoạch lần đầu và bảo vệ mã đã cấp.
     * @param maKeHoach mã kế hoạch
     */
    public void setMaKeHoach(String maKeHoach) {
        if (this.maKeHoach != null && !Objects.equals(this.maKeHoach, maKeHoach)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maKeHoach = maKeHoach;
    }

    /** @return bệnh nhân */
    public BenhNhan getBenhNhan() {
        return benhNhan;
    }

    /** @param benhNhan bệnh nhân cần gán */
    public void setBenhNhan(BenhNhan benhNhan) {
        this.benhNhan = benhNhan;
    }

    /** @return bác sĩ */
    public NhanVien getBacSi() {
        return bacSi;
    }

    /** @param bacSi bác sĩ cần gán */
    public void setBacSi(NhanVien bacSi) {
        this.bacSi = bacSi;
    }

    /** @return tên kế hoạch */
    public String getTenKeHoach() {
        return tenKeHoach;
    }

    /** @param tenKeHoach tên kế hoạch cần gán */
    public void setTenKeHoach(String tenKeHoach) {
        this.tenKeHoach = tenKeHoach;
    }

    /** @return chẩn đoán */
    public String getChanDoan() {
        return chanDoan;
    }

    /** @param chanDoan chẩn đoán cần gán */
    public void setChanDoan(String chanDoan) {
        this.chanDoan = chanDoan;
    }

    /** @return mục tiêu */
    public String getMucTieu() {
        return mucTieu;
    }

    /** @param mucTieu mục tiêu cần gán */
    public void setMucTieu(String mucTieu) {
        this.mucTieu = mucTieu;
    }

    /** @return từ vấn */
    public String getTuVan() {
        return tuVan;
    }

    /** @param tuVan từ vấn cần gán */
    public void setTuVan(String tuVan) {
        this.tuVan = tuVan;
    }

    /** @return lý do thay đổi */
    public String getLyDoThayDoi() {
        return lyDoThayDoi;
    }

    /** @param lyDoThayDoi lý do thay đổi cần gán */
    public void setLyDoThayDoi(String lyDoThayDoi) {
        this.lyDoThayDoi = lyDoThayDoi;
    }

    /** @return ghi chú */
    public String getGhiChu() {
        return ghiChu;
    }

    /** @param ghiChu ghi chú liên quan */
    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    /** @return đồng ý */
    public DongY getDongY() {
        return dongY;
    }

    /** @param dongY đồng ý cần gán */
    public void setDongY(DongY dongY) {
        this.dongY = dongY;
    }

    /** @return trạng thái */
    public TrangThai getTrangThai() {
        return trangThai;
    }

    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(TrangThai trangThai) {
        this.trangThai = trangThai;
    }

    /** @return số buổi dự kiến */
    public Integer getSoBuoiDuKien() {
        return soBuoiDuKien;
    }

    /** @param soBuoiDuKien số buổi dự kiến cần gán */
    public void setSoBuoiDuKien(Integer soBuoiDuKien) {
        this.soBuoiDuKien = soBuoiDuKien;
    }

    /** @return phiên bản dữ liệu */
    public int getPhienBan() {
        return phienBan;
    }

    /** @param phienBan phiên bản dữ liệu cần gán */
    public void setPhienBan(int phienBan) {
        this.phienBan = phienBan;
    }

    /** @return thời điểm */
    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    /** @param thoiDiem thời điểm cần gán */
    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }

    /** @return danh sách hạng mục */
    public List<HangMuc> getDsHangMuc() {
        return Collections.unmodifiableList(dsHangMuc);
    }

    /** @return danh sách thực hiện */
    public List<GhiNhanKham> getDsThucHien() {
        return Collections.unmodifiableList(dsThucHien);
    }

    /**
     * Cập nhật danh sách hạng mục.
     * @param hangMucs hàng mucs
     */
    public void setDsHangMuc(Collection<HangMuc> hangMucs) {
        List<HangMuc> moi = hangMucs == null ? List.of() : new ArrayList<>(hangMucs);
        if (moi.stream().anyMatch(Objects::isNull)
                || moi.stream().distinct().count() != moi.size()) {
            throw new IllegalArgumentException(MaThongBao.EN02);
        }
        moi.forEach(h -> h.setKeHoach(this));
        dsHangMuc.clear();
        dsHangMuc.addAll(moi);
    }

    /**
     * Cập nhật danh sách thực hiện.
     * @param ghiNhans ghi nhans
     */
    public void setDsThucHien(Collection<GhiNhanKham> ghiNhans) {
        List<GhiNhanKham> moi = ghiNhans == null ? List.of() : new ArrayList<>(ghiNhans);
        if (moi.stream().anyMatch(Objects::isNull)
                || moi.stream().distinct().count() != moi.size()) {
            throw new IllegalArgumentException(MaThongBao.EN02);
        }
        dsThucHien.clear();
        dsThucHien.addAll(moi);
    }

    /** @return số buổi đã thực hiện */
    public long getSoBuoiDaThucHien() {
        return dsThucHien.stream()
                .filter(g -> g.getTrangThai() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                        || g.getTrangThai() == GhiNhanKham.TrangThai.CO_KET_QUA)
                .filter(g -> g.getPhieuKham() != null && g.getPhieuKham().getMaPhieuKham() != null)
                .map(g -> g.getPhieuKham().getMaPhieuKham()).distinct().count();
    }

    /**
     * Tạo chuỗi hiển thị cho kế hoạch điều trị.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return tenKeHoach + " · " + trangThai;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của kế hoạch điều trị.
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
        KeHoachDieuTri other = (KeHoachDieuTri) obj;
        return maKeHoach != null && !maKeHoach.isBlank() && maKeHoach.equals(other.maKeHoach);
    }

    /**
     * Cung cấp mã băm dùng khi lưu kế hoạch điều trị trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /** Thành phần của kế hoạch, không dùng làm một lượt khám độc lập. */
    public static class HangMuc {
        /** Mã hạng mục. */
        private String maHangMuc;
        /** kế hoạch. */
        private KeHoachDieuTri keHoach;
        /** Thứ tự. */
        private int thuTu = 1;
        /** Phạm vi. */
        private GhiNhanKham.PhamVi phamVi = GhiNhanKham.PhamVi.KHAC;
        /** Vị trí răng áp dụng cho dòng điều trị. */
        private String soRang;
        /** Vị trí khác. */
        private String viTriKhac;
        /** Nội dung nghiệp vụ được ghi nhận. */
        private String noiDung;
        /** Ghi chú. */
        private String ghiChu;
        /** Trạng thái của kế hoạch điều trị. */
        private TrangThai trangThai = TrangThai.DU_KIEN;
        /** Danh sách dịch vụ. */
        private final List<DuToanDichVu> dsDichVu = new ArrayList<>();

        /** Khởi tạo hạng mục. */
        public HangMuc() {
        }

        /**
         * Tạo hạng mục điều trị theo mã.
         * @param ma mã định danh cần xử lý
         */
        public HangMuc(String ma) {
            maHangMuc = ma;
        }

        /** @return mã hạng mục */
        public String getMaHangMuc() {
            return maHangMuc;
        }

        /**
         * Gán mã hạng mục lần đầu và bảo vệ mã đã cấp.
         * @param maHangMuc mã hạng mục điều trị
         */
        public void setMaHangMuc(String maHangMuc) {
            if (this.maHangMuc != null && !Objects.equals(this.maHangMuc, maHangMuc)) {
                throw new IllegalArgumentException(MaThongBao.EN01);
            }
            this.maHangMuc = maHangMuc;
        }

        /** @return mã kế hoạch, hoặc null nếu chưa có liên kết */
        public String getMaKeHoach() {
            return keHoach == null ? null : keHoach.getMaKeHoach();
        }

        /** @param maKeHoach mã kế hoạch cần gán */
        public void setMaKeHoach(String maKeHoach) {
            if (maKeHoach == null)
                keHoach = null;
            else if (keHoach == null || !maKeHoach.equals(keHoach.getMaKeHoach()))
                keHoach = new KeHoachDieuTri(maKeHoach);
        }

        /** @return thứ tự */
        public int getThuTu() {
            return thuTu;
        }

        /** @param thuTu thứ tự cần gán */
        public void setThuTu(int thuTu) {
            this.thuTu = thuTu;
        }

        /** @return phạm vi */
        public GhiNhanKham.PhamVi getPhamVi() {
            return phamVi;
        }

        /** @param phamVi phạm vi cần gán */
        public void setPhamVi(GhiNhanKham.PhamVi phamVi) {
            this.phamVi = phamVi;
        }

        /** @return số răng */
        public String getSoRang() {
            return soRang;
        }

        /** @param soRang số răng cần gán */
        public void setSoRang(String soRang) {
            this.soRang = soRang;
        }

        /** @return vị trí khác */
        public String getViTriKhac() {
            return viTriKhac;
        }

        /** @param viTriKhac vị trí khác cần gán */
        public void setViTriKhac(String viTriKhac) {
            this.viTriKhac = viTriKhac;
        }

        /** @return nội dung */
        public String getNoiDung() {
            return noiDung;
        }

        /** @param noiDung nội dung cần gán */
        public void setNoiDung(String noiDung) {
            this.noiDung = noiDung;
        }

        /** @return ghi chú */
        public String getGhiChu() {
            return ghiChu;
        }

        /** @param ghiChu ghi chú liên quan */
        public void setGhiChu(String ghiChu) {
            this.ghiChu = ghiChu;
        }

        /** @return trạng thái */
        public TrangThai getTrangThai() {
            return trangThai;
        }

        /** @param trangThai trạng thái cần gán */
        public void setTrangThai(TrangThai trangThai) {
            this.trangThai = trangThai;
        }

        /** @return kế hoạch */
        public KeHoachDieuTri getKeHoach() {
            return keHoach;
        }

        /** @param keHoach kế hoạch cần gán */
        public void setKeHoach(KeHoachDieuTri keHoach) {
            this.keHoach = keHoach;
        }

        /** @return danh sách dịch vụ */
        public List<DuToanDichVu> getDsDichVu() {
            return Collections.unmodifiableList(dsDichVu);
        }

        /**
         * Cập nhật danh sách dịch vụ.
         * @param ds tập hợp extends dòng dịch vụ
         */
        public void setDsDichVu(Collection<? extends DongDichVu> ds) {
            List<DuToanDichVu> moi = new ArrayList<>();
            if (ds != null)
                for (DongDichVu d : ds) {
                    if (d == null) {
                        throw new IllegalArgumentException(MaThongBao.EN02);
                    }
                    DuToanDichVu n = new DuToanDichVu(this, d.getDichVu());
                    n.setSoLuong(d.getSoLuong());
                    n.setDonGia(d.getDonGia());
                    n.setDonViTinh(d.getDonViTinh());
                    moi.add(n);
                }
            dsDichVu.clear();
            dsDichVu.addAll(moi);
        }

        /** @return dự toán */
        public BigDecimal getDuToan() {
            return dsDichVu.stream().map(DuToanDichVu::getThanhTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        /** @return vị trí string */
        public String getViTriString() {
            return phamVi == GhiNhanKham.PhamVi.THEO_RANG ? "Răng " + soRang : Objects.toString(phamVi, "");
        }

        /**
         * Tạo chuỗi hiển thị cho hạng mục.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        @Override
        public String toString() {
            return thuTu + ". " + noiDung + " · " + getViTriString();
        }

        /**
         * So sánh hai đối tượng theo điều kiện định danh của hạng mục.
         * @param o đối tượng cần xét
         * @return true nếu hai đối tượng bằng nhau
         */
        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            HangMuc h = (HangMuc) o;
            return maHangMuc != null && !maHangMuc.isBlank() && maHangMuc.equals(h.maHangMuc);
        }

        /**
         * Cung cấp mã băm dùng khi lưu hạng mục trong tập hợp.
         * @return mã băm của đối tượng
         */
        @Override
        public int hashCode() {
            return getClass().hashCode();
        }
    }
}
