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
    public enum TrangThai {
        DU_KIEN("Dự kiến"), DANG_THUC_HIEN("Đang thực hiện"), HOAN_THANH("Hoàn thành"), TAM_HOAN("Tạm hoãn"),
        HUY("Hủy");

        private final String nhan;

        TrangThai(String nhan) {
            this.nhan = nhan;
        }

        @Override
        public String toString() {
            return nhan;
        }
    }

    public enum DongY {
        CHUA_XAC_NHAN("Chưa xác nhận"), DONG_Y("Đồng ý"), TU_CHOI("Từ chối"), TRI_HOAN("Muốn trì hoãn");

        private final String nhan;

        DongY(String nhan) {
            this.nhan = nhan;
        }

        @Override
        public String toString() {
            return nhan;
        }
    }

    private String maKeHoach;
    private BenhNhan benhNhan;
    private NhanVien bacSi;
    private String tenKeHoach;
    private String chanDoan;
    private String mucTieu;
    private String tuVan;
    private String lyDoThayDoi;
    private String ghiChu;
    private DongY dongY = DongY.CHUA_XAC_NHAN;
    private TrangThai trangThai = TrangThai.DU_KIEN;
    private Integer soBuoiDuKien;
    private int phienBan = 0;
    private LocalDateTime thoiDiem;
    private final List<HangMuc> dsHangMuc = new ArrayList<>();
    private final List<GhiNhanKham> dsThucHien = new ArrayList<>();

    public KeHoachDieuTri() {
    }

    public KeHoachDieuTri(String ma) {
        maKeHoach = ma;
    }

    public String getMaKeHoach() {
        return maKeHoach;
    }

    public void setMaKeHoach(String maKeHoach) {
        if (this.maKeHoach != null && !Objects.equals(this.maKeHoach, maKeHoach)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maKeHoach = maKeHoach;
    }

    public BenhNhan getBenhNhan() {
        return benhNhan;
    }

    public void setBenhNhan(BenhNhan benhNhan) {
        this.benhNhan = benhNhan;
    }

    public NhanVien getBacSi() {
        return bacSi;
    }

    public void setBacSi(NhanVien bacSi) {
        this.bacSi = bacSi;
    }

    public String getTenKeHoach() {
        return tenKeHoach;
    }

    public void setTenKeHoach(String tenKeHoach) {
        this.tenKeHoach = tenKeHoach;
    }

    public String getChanDoan() {
        return chanDoan;
    }

    public void setChanDoan(String chanDoan) {
        this.chanDoan = chanDoan;
    }

    public String getMucTieu() {
        return mucTieu;
    }

    public void setMucTieu(String mucTieu) {
        this.mucTieu = mucTieu;
    }

    public String getTuVan() {
        return tuVan;
    }

    public void setTuVan(String tuVan) {
        this.tuVan = tuVan;
    }

    public String getLyDoThayDoi() {
        return lyDoThayDoi;
    }

    public void setLyDoThayDoi(String lyDoThayDoi) {
        this.lyDoThayDoi = lyDoThayDoi;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public DongY getDongY() {
        return dongY;
    }

    public void setDongY(DongY dongY) {
        this.dongY = dongY;
    }

    public TrangThai getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThai trangThai) {
        this.trangThai = trangThai;
    }

    public Integer getSoBuoiDuKien() {
        return soBuoiDuKien;
    }

    public void setSoBuoiDuKien(Integer soBuoiDuKien) {
        this.soBuoiDuKien = soBuoiDuKien;
    }

    public int getPhienBan() {
        return phienBan;
    }

    public void setPhienBan(int phienBan) {
        this.phienBan = phienBan;
    }

    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }

    public List<HangMuc> getDsHangMuc() {
        return Collections.unmodifiableList(dsHangMuc);
    }

    public List<GhiNhanKham> getDsThucHien() {
        return Collections.unmodifiableList(dsThucHien);
    }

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

    public void setDsThucHien(Collection<GhiNhanKham> ghiNhans) {
        List<GhiNhanKham> moi = ghiNhans == null ? List.of() : new ArrayList<>(ghiNhans);
        if (moi.stream().anyMatch(Objects::isNull)
                || moi.stream().distinct().count() != moi.size()) {
            throw new IllegalArgumentException(MaThongBao.EN02);
        }
        dsThucHien.clear();
        dsThucHien.addAll(moi);
    }

    public long getSoBuoiDaThucHien() {
        return dsThucHien.stream()
                .filter(g -> g.getTrangThai() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                        || g.getTrangThai() == GhiNhanKham.TrangThai.CO_KET_QUA)
                .filter(g -> g.getPhieuKham() != null && g.getPhieuKham().getMaPhieuKham() != null)
                .map(g -> g.getPhieuKham().getMaPhieuKham()).distinct().count();
    }

    @Override
    public String toString() {
        return tenKeHoach + " · " + trangThai;
    }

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

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /** Thành phần của kế hoạch, không dùng làm một lượt khám độc lập. */
    public static class HangMuc {
        private String maHangMuc;
        private KeHoachDieuTri keHoach;
        private int thuTu = 1;
        private GhiNhanKham.PhamVi phamVi = GhiNhanKham.PhamVi.KHAC;
        private String soRang;
        private String viTriKhac;
        private String noiDung;
        private String ghiChu;
        private TrangThai trangThai = TrangThai.DU_KIEN;
        private final List<DuToanDichVu> dsDichVu = new ArrayList<>();

        public HangMuc() {
        }

        public HangMuc(String ma) {
            maHangMuc = ma;
        }

        public String getMaHangMuc() {
            return maHangMuc;
        }

        public void setMaHangMuc(String maHangMuc) {
            if (this.maHangMuc != null && !Objects.equals(this.maHangMuc, maHangMuc)) {
                throw new IllegalArgumentException(MaThongBao.EN01);
            }
            this.maHangMuc = maHangMuc;
        }

        public String getMaKeHoach() {
            return keHoach == null ? null : keHoach.getMaKeHoach();
        }

        public void setMaKeHoach(String maKeHoach) {
            if (maKeHoach == null)
                keHoach = null;
            else if (keHoach == null || !maKeHoach.equals(keHoach.getMaKeHoach()))
                keHoach = new KeHoachDieuTri(maKeHoach);
        }

        public int getThuTu() {
            return thuTu;
        }

        public void setThuTu(int thuTu) {
            this.thuTu = thuTu;
        }

        public GhiNhanKham.PhamVi getPhamVi() {
            return phamVi;
        }

        public void setPhamVi(GhiNhanKham.PhamVi phamVi) {
            this.phamVi = phamVi;
        }

        public String getSoRang() {
            return soRang;
        }

        public void setSoRang(String soRang) {
            this.soRang = soRang;
        }

        public String getViTriKhac() {
            return viTriKhac;
        }

        public void setViTriKhac(String viTriKhac) {
            this.viTriKhac = viTriKhac;
        }

        public String getNoiDung() {
            return noiDung;
        }

        public void setNoiDung(String noiDung) {
            this.noiDung = noiDung;
        }

        public String getGhiChu() {
            return ghiChu;
        }

        public void setGhiChu(String ghiChu) {
            this.ghiChu = ghiChu;
        }

        public TrangThai getTrangThai() {
            return trangThai;
        }

        public void setTrangThai(TrangThai trangThai) {
            this.trangThai = trangThai;
        }

        public KeHoachDieuTri getKeHoach() {
            return keHoach;
        }

        public void setKeHoach(KeHoachDieuTri keHoach) {
            this.keHoach = keHoach;
        }

        public List<DuToanDichVu> getDsDichVu() {
            return Collections.unmodifiableList(dsDichVu);
        }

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

        public BigDecimal getDuToan() {
            return dsDichVu.stream().map(DuToanDichVu::getThanhTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        public String getViTriString() {
            return phamVi == GhiNhanKham.PhamVi.THEO_RANG ? "Răng " + soRang : Objects.toString(phamVi, "");
        }

        @Override
        public String toString() {
            return thuTu + ". " + noiDung + " · " + getViTriString();
        }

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

        @Override
        public int hashCode() {
            return getClass().hashCode();
        }
    }
}
