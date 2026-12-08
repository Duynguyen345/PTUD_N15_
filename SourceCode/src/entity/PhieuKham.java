package entity;

import java.time.LocalDate;
import java.util.Objects;
import util.MaThongBao;

/**
 * Phiếu khám — entity OOP theo mẫu chuẩn N11: KHÔNG khai báo lại khóa ngoại dạng String,
 * quan hệ biểu diễn bằng đối tượng (BenhNhan, NhanVien = bác sĩ, PhongKham, HoaDon phí khám).
 * Mã liên quan đọc qua delegate getter; setter nhận mã tạo đối tượng "shell" (chỉ mang mã),
 * khi nạp từ JOIN object được điền đầy đủ.
 */
public class PhieuKham {
    /** Mã xác định lượt khám. */
    private String maPhieuKham;
    /** Ngày khám. */
    private LocalDate ngayKham;
    /** Số thứ tự của bệnh nhân trong hàng chờ của phòng. */
    private int soThuTu;
    /** Lý do khám. */
    private String lyDoKham;
    /** Chẩn đoán. */
    private String chanDoan;
    /** Kết quả điều trị. */
    private String ketQuaDieuTri;
    /** Ghi chú thuốc sử dụng. */
    private String ghiChuThuocSuDung;
    /** Ghi chú về thuốc bệnh nhân tự mua. */
    private String ghiChuThuocTuMua;
    /** Tên đơn thuốc. */
    private String tenDonThuoc;
    /** @return tên đơn thuốc */
    public String getTenDonThuoc() { return tenDonThuoc; }
    /** @param value tên đơn thuốc cần gán */
    public void setTenDonThuoc(String value) { tenDonThuoc = value; }
    /** Trạng thái của phiếu khám. */
    private TrangThaiPhieuKham trangThai;
    private HoSoBenhAn hoSoBenhAn; // hồ sơ bệnh án của bệnh nhân
    private String phacDieuTri; // Phác đồ điều trị của phiếu khám.
    private LocalDate ngayHenTiep; // Ngày hẹn tái khám kế tiếp.
    private int lanThu; // số thứ tự lượt khám của bệnh nhân, không phải buổi phác đồ

    // Liên kết của phiếu với các thực thể liên quan.
    /** Bệnh nhân. */
    private BenhNhan benhNhan;
    private NhanVien nhanVien; // Bác sĩ phụ trách.
    /** Phòng. */
    private PhongKham phong;
    private HoaDon hoaDonPhiKham; // Hóa đơn phí khám đã thu trước khi lập phiếu.

    /** Triệu chứng. */
    private String trieuChung;
    /** Khám lâm sàng. */
    private String khamLamSang;
    /** Tiền sử tại lần khám. */
    private String tienSuTaiLanKham;
    /** Dị ứng tại lần khám. */
    private String diUngTaiLanKham;
    /** Thuốc đang dùng. */
    private String thuocDangDung;
    /** Lời dặn của bác sĩ sau buổi khám. */
    private String danDo;
    /** Chẩn đoán sơ bộ. */
    private boolean chanDoanSoBo;
    /** Số phiên bản dùng để phát hiện hồ sơ đã được cập nhật ở nơi khác. */
    private int phienBan;

    /** Khởi tạo phiếu khám. */
    public PhieuKham() {
    }

    /**
     * Tạo phiếu khám từ mã định danh.
     * @param maPhieuKham mã phiếu khám
     */
    public PhieuKham(String maPhieuKham) {
        this.maPhieuKham = maPhieuKham;
    }

    /** @return triệu chứng */
    public String getTrieuChung() {
        return trieuChung;
    }

    /** @param trieuChung triệu chứng cần gán */
    public void setTrieuChung(String trieuChung) {
        this.trieuChung = trieuChung;
    }

    /** @return khám lâm sàng */
    public String getKhamLamSang() {
        return khamLamSang;
    }

    /** @param khamLamSang khám lâm sàng cần gán */
    public void setKhamLamSang(String khamLamSang) {
        this.khamLamSang = khamLamSang;
    }

    /** @return tiền sử tại lần khám */
    public String getTienSuTaiLanKham() {
        return tienSuTaiLanKham;
    }

    /** @param tienSuTaiLanKham tiền sử tại lần khám cần gán */
    public void setTienSuTaiLanKham(String tienSuTaiLanKham) {
        this.tienSuTaiLanKham = tienSuTaiLanKham;
    }

    /** @return dị ứng tại lần khám */
    public String getDiUngTaiLanKham() {
        return diUngTaiLanKham;
    }

    /** @param diUngTaiLanKham dị ứng tại lần khám cần gán */
    public void setDiUngTaiLanKham(String diUngTaiLanKham) {
        this.diUngTaiLanKham = diUngTaiLanKham;
    }

    /** @return thuốc đang dùng */
    public String getThuocDangDung() {
        return thuocDangDung;
    }

    /** @param thuocDangDung thuốc đang dùng cần gán */
    public void setThuocDangDung(String thuocDangDung) {
        this.thuocDangDung = thuocDangDung;
    }

    /** @return dẫn do */
    public String getDanDo() {
        return danDo;
    }

    /** @param danDo dẫn do cần gán */
    public void setDanDo(String danDo) {
        this.danDo = danDo;
    }

    /**
     * Kiểm tra chẩn đoán sơ bộ.
     * @return true nếu chẩn đoán trên phiếu là sơ bộ
     */
    public boolean isChanDoanSoBo() {
        return chanDoanSoBo;
    }

    /** @param chanDoanSoBo chẩn đoán sơ bộ cần gán */
    public void setChanDoanSoBo(boolean chanDoanSoBo) {
        this.chanDoanSoBo = chanDoanSoBo;
    }

    /** @return phiên bản dữ liệu */
    public int getPhienBan() {
        return phienBan;
    }

    /** @param phienBan phiên bản dữ liệu cần gán */
    public void setPhienBan(int phienBan) {
        this.phienBan = phienBan;
    }

    /** @return mã phiếu khám */
    public String getMaPhieuKham() {
        return maPhieuKham;
    }

    /**
     * Gán mã phiếu khám lần đầu và bảo vệ mã đã cấp.
     * @param maPhieuKham mã phiếu khám
     */
    public void setMaPhieuKham(String maPhieuKham) {
        if (this.maPhieuKham != null && !Objects.equals(this.maPhieuKham, maPhieuKham)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maPhieuKham = maPhieuKham;
    }

    /** @return ngày khám */
    public LocalDate getNgayKham() {
        return ngayKham;
    }

    /** @param ngayKham ngày khám cần gán */
    public void setNgayKham(LocalDate ngayKham) {
        this.ngayKham = ngayKham;
    }

    /** @return số thứ tự */
    public int getSoThuTu() {
        return soThuTu;
    }

    /** @param soThuTu số thứ tự cần gán */
    public void setSoThuTu(int soThuTu) {
        this.soThuTu = soThuTu;
    }

    /** @return lý do khám */
    public String getLyDoKham() {
        return lyDoKham;
    }

    /** @param lyDoKham lý do khám cần gán */
    public void setLyDoKham(String lyDoKham) {
        this.lyDoKham = lyDoKham;
    }

    /** @return chẩn đoán */
    public String getChanDoan() {
        return chanDoan;
    }

    /** @param chanDoan chẩn đoán cần gán */
    public void setChanDoan(String chanDoan) {
        this.chanDoan = chanDoan;
    }

    /** @return kết quả điều trị */
    public String getKetQuaDieuTri() {
        return ketQuaDieuTri;
    }

    /** @param ketQuaDieuTri kết quả điều trị cần gán */
    public void setKetQuaDieuTri(String ketQuaDieuTri) {
        this.ketQuaDieuTri = ketQuaDieuTri;
    }

    /** @return ghi chú thuốc sử dụng */
    public String getGhiChuThuocSuDung() {
        return ghiChuThuocSuDung;
    }

    /** @param ghiChuThuocSuDung ghi chú thuốc sử dụng cần gán */
    public void setGhiChuThuocSuDung(String ghiChuThuocSuDung) {
        this.ghiChuThuocSuDung = ghiChuThuocSuDung;
    }

    /** @return ghi chú về thuốc bệnh nhân tự mua */
    public String getGhiChuThuocTuMua() {
        return ghiChuThuocTuMua;
    }

    /** @param ghiChuThuocTuMua ghi chú về thuốc bệnh nhân tự mua */
    public void setGhiChuThuocTuMua(String ghiChuThuocTuMua) {
        this.ghiChuThuocTuMua = ghiChuThuocTuMua;
    }

    /** @return trạng thái */
    public TrangThaiPhieuKham getTrangThai() {
        return trangThai;
    }

    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(TrangThaiPhieuKham trangThai) {
        this.trangThai = trangThai;
    }

    /** @return mã hồ sơ, hoặc null nếu chưa có liên kết */
    public String getMaHoSo() {
        return hoSoBenhAn == null ? null : hoSoBenhAn.getMaHoSo();
    }

    /** @param maHoSo mã hồ sơ cần gán */
    public void setMaHoSo(String maHoSo) {
        if (maHoSo == null) {
            hoSoBenhAn = null;
        } else if (hoSoBenhAn == null || !maHoSo.equals(hoSoBenhAn.getMaHoSo())) {
            hoSoBenhAn = new HoSoBenhAn(maHoSo);
        }
    }

    /** @return hồ sơ bệnh án */
    public HoSoBenhAn getHoSoBenhAn() {
        return hoSoBenhAn;
    }

    /** @param hoSoBenhAn hồ sơ bệnh án cần gán */
    public void setHoSoBenhAn(HoSoBenhAn hoSoBenhAn) {
        this.hoSoBenhAn = hoSoBenhAn;
    }

    /** @return phác đồ điều trị */
    public String getPhacDieuTri() {
        return phacDieuTri;
    }

    /** @param phacDieuTri phác đồ điều trị cần gán */
    public void setPhacDieuTri(String phacDieuTri) {
        this.phacDieuTri = phacDieuTri;
    }

    /** @return ngày hẹn tiếp theo */
    public LocalDate getNgayHenTiep() {
        return ngayHenTiep;
    }

    /** @param ngayHenTiep ngày hẹn tiếp theo cần gán */
    public void setNgayHenTiep(LocalDate ngayHenTiep) {
        this.ngayHenTiep = ngayHenTiep;
    }

    /** @return lần thu */
    public int getLanThu() {
        return lanThu;
    }

    /** @param lanThu lần thu cần gán */
    public void setLanThu(int lanThu) {
        this.lanThu = lanThu;
    }

    // ---- Quan he BenhNhan ----
    /** @return bệnh nhân */
    public BenhNhan getBenhNhan() {
        return benhNhan;
    }

    /** @param benhNhan bệnh nhân cần gán */
    public void setBenhNhan(BenhNhan benhNhan) {
        this.benhNhan = benhNhan;
    }

    /** @return mã bệnh nhân */
    public String getMaBenhNhan() {
        return benhNhan != null ? benhNhan.getMaBenhNhan() : null;
    }

    /** @param maBenhNhan mã bệnh nhân cần gán */
    public void setMaBenhNhan(String maBenhNhan) {
        if (maBenhNhan == null || benhNhan == null || !maBenhNhan.equals(benhNhan.getMaBenhNhan())) {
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

    // ---- Quan he NhanVien (bac si) ----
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

    /** @return tên bác sĩ */
    public String getTenBacSi() {
        return nhanVien != null ? nhanVien.getHoTen() : null;
    }

    // ---- Quan he PhongKham ----
    /** @return phòng */
    public PhongKham getPhong() {
        return phong;
    }

    /** @param phong phòng cần gán */
    public void setPhong(PhongKham phong) {
        this.phong = phong;
    }

    /** @return mã phòng */
    public String getMaPhong() {
        return phong != null ? phong.getMaPhong() : null;
    }

    /** @param maPhong mã phòng cần gán */
    public void setMaPhong(String maPhong) {
        if (maPhong == null || phong == null || !maPhong.equals(phong.getMaPhong())) {
            phong = maPhong == null ? null : new PhongKham(maPhong);
        }
    }

    /** @return tên phòng */
    public String getTenPhong() {
        return phong != null ? phong.getTenPhong() : null;
    }

    // ---- Quan he HoaDon (phi kham da thu) ----
    /** @return hóa đơn phí khám */
    public HoaDon getHoaDonPhiKham() {
        return hoaDonPhiKham;
    }

    /** @param hoaDonPhiKham hóa đơn phí khám cần gán */
    public void setHoaDonPhiKham(HoaDon hoaDonPhiKham) {
        this.hoaDonPhiKham = hoaDonPhiKham;
    }

    /** @return mã hóa đơn phí khám */
    public String getMaHoaDonPhiKham() {
        return hoaDonPhiKham != null ? hoaDonPhiKham.getMaHoaDon() : null;
    }

    /** @param maHoaDonPhiKham mã hóa đơn phí khám cần gán */
    public void setMaHoaDonPhiKham(String maHoaDonPhiKham) {
        if (maHoaDonPhiKham == null || hoaDonPhiKham == null
                || !maHoaDonPhiKham.equals(hoaDonPhiKham.getMaHoaDon())) {
            hoaDonPhiKham = maHoaDonPhiKham == null ? null : new HoaDon(maHoaDonPhiKham);
        }
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của phiếu khám.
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
        PhieuKham other = (PhieuKham) obj;
        return maPhieuKham != null && !maPhieuKham.isBlank() && maPhieuKham.equals(other.maPhieuKham);
    }

    /**
     * Cung cấp mã băm dùng khi lưu phiếu khám trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho phiếu khám.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "PhieuKham[" + Objects.toString(maPhieuKham, "") + "]";
    }
}
