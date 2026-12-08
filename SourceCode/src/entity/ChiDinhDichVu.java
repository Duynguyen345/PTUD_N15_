package entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import util.MaThongBao;

/** Dịch vụ được chỉ định trong một phiếu khám, giữ đơn giá tại thời điểm lưu. */
public class ChiDinhDichVu extends DongDichVu {
    /** Hạng mục. */
    private KeHoachDieuTri.HangMuc hangMuc;
    /** Danh sách ghi nhận. */
    private final List<GhiNhanKham> dsGhiNhan = new ArrayList<>();
    /** Phiếu khám. */
    private PhieuKham phieuKham;
    /** Giá dịch vụ tham khảo tại thời điểm lập chỉ định. */
    private boolean giaThamKhao;
    private String soRang; // so rang bi dieu tri (FDI, vd "36,37")
    /** Chi tiết răng. */
    private final Map<String, DieuTriRang> chiTietRang = new LinkedHashMap<>();
    /** Các dòng chi tiết đã được ghi nhận trước khi chỉnh sửa. */
    private boolean chiTietDaLuu;
    /**
     * Kiểm tra chi tiết đã lưu.
     * @return true nếu chi tiết đã lưu
     */
    public boolean isChiTietDaLuu() { return chiTietDaLuu; }
    /** @param value chi tiết đã lưu cần gán */
    public void setChiTietDaLuu(boolean value) { chiTietDaLuu = value; }

    /** @return chi tiết răng */
    public Map<String, DieuTriRang> getChiTietRang() { return chiTietRang; }

    /** @return thành tiền tính từ đơn giá và số lượng */
    @Override
    public java.math.BigDecimal getThanhTien() {
        if (chiTietRang.isEmpty()) return super.getThanhTien();
        return chiTietRang.values().stream().filter(r -> r.getTrangThai() == DieuTriRang.TrangThai.XONG)
                .map(DieuTriRang::getGia).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
    }

    /** Khởi tạo chỉ định dịch vụ. */
    public ChiDinhDichVu() {
    }

    /**
     * Khởi tạo chỉ định dịch vụ.
     * @param maPhieuKham mã phiếu khám
     * @param maDichVu mã dịch vụ
     */
    public ChiDinhDichVu(String maPhieuKham, String maDichVu) {
        setMaPhieuKham(maPhieuKham);
        setMaDichVu(maDichVu);
    }

    /** @return danh sách ghi nhận */
    public List<GhiNhanKham> getDsGhiNhan() {
        return Collections.unmodifiableList(dsGhiNhan);
    }

    /**
     * Cập nhật danh sách ghi nhận.
     * @param ds tập hợp ghi nhận khám
     */
    public void setDsGhiNhan(Collection<GhiNhanKham> ds) {
        List<GhiNhanKham> moi = ds == null ? List.of() : new ArrayList<>(ds);
        if (moi.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(MaThongBao.EN02);
        }
        dsGhiNhan.clear();
        dsGhiNhan.addAll(moi);
    }

    /** @return danh sách hạng mục */
    public List<KeHoachDieuTri.HangMuc> getDsHangMuc() {
        Map<String, KeHoachDieuTri.HangMuc> ds = new LinkedHashMap<>();
        if (hangMuc != null)
            ds.put(hangMuc.getMaHangMuc(), hangMuc);
        for (GhiNhanKham g : dsGhiNhan)
            if (g.getHangMuc() != null)
                ds.put(g.getHangMuc().getMaHangMuc(), g.getHangMuc());
        return new ArrayList<>(ds.values());
    }

    /** @return hạng mục */
    public KeHoachDieuTri.HangMuc getHangMuc() {
        return hangMuc;
    }

    /** @param hangMuc hạng mục cần gán */
    public void setHangMuc(KeHoachDieuTri.HangMuc hangMuc) {
        this.hangMuc = hangMuc;
    }

    /** @return ghi nhận */
    public GhiNhanKham getGhiNhan() {
        return dsGhiNhan.isEmpty() ? null : dsGhiNhan.getFirst();
    }

    /** @param value ghi nhận cần gán */
    public void setGhiNhan(GhiNhanKham value) {
        dsGhiNhan.clear();
        if (value != null)
            dsGhiNhan.add(value);
    }

    /**
     * Kiểm tra giá tham khảo.
     * @return true nếu đơn giá là giá tham khảo
     */
    public boolean isGiaThamKhao() {
        return giaThamKhao;
    }

    /** @param giaThamKhao giá tham khảo cần gán */
    public void setGiaThamKhao(boolean giaThamKhao) {
        this.giaThamKhao = giaThamKhao;
    }

    /** @return phiếu khám */
    public PhieuKham getPhieuKham() {
        return phieuKham;
    }

    /** @param phieuKham phiếu khám cần gán */
    public void setPhieuKham(PhieuKham phieuKham) {
        this.phieuKham = phieuKham;
    }

    /** @return mã phiếu khám, hoặc null nếu chưa có liên kết */
    public String getMaPhieuKham() {
        return phieuKham == null ? null : phieuKham.getMaPhieuKham();
    }

    /** @param maPhieuKham mã phiếu khám cần gán */
    public void setMaPhieuKham(String maPhieuKham) {
        if (maPhieuKham == null) {
            phieuKham = null;
        } else if (phieuKham == null || !maPhieuKham.equals(phieuKham.getMaPhieuKham())) {
            phieuKham = new PhieuKham(maPhieuKham);
        }
    }

    /** @return số răng */
    public String getSoRang() {
        return soRang;
    }

    /** @param soRang số răng cần gán */
    public void setSoRang(String soRang) {
        this.soRang = soRang;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của chỉ định dịch vụ.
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
        ChiDinhDichVu other = (ChiDinhDichVu) obj;
        return getMaPhieuKham() != null && !getMaPhieuKham().isBlank()
                && getMaPhieuKham().equals(other.getMaPhieuKham())
                && getMaDichVu() != null && !getMaDichVu().isBlank() && getMaDichVu().equals(other.getMaDichVu());
    }

    /**
     * Cung cấp mã băm dùng khi lưu chỉ định dịch vụ trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
