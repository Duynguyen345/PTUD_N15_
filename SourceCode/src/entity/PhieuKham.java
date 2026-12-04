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
    private String maPhieuKham;
    private LocalDate ngayKham;
    private int soThuTu;
    private String lyDoKham;
    private String chanDoan;
    private String ketQuaDieuTri;
    private String ghiChuThuocSuDung;
    private String ghiChuThuocTuMua;
    private String tenDonThuoc;
    public String getTenDonThuoc() { return tenDonThuoc; }
    public void setTenDonThuoc(String value) { tenDonThuoc = value; }
    private TrangThaiPhieuKham trangThai;
    private HoSoBenhAn hoSoBenhAn; // hồ sơ bệnh án của bệnh nhân
    private String phacDieuTri; // phac do dieu tri (Gop y GV 2/7)
    private LocalDate ngayHenTiep; // ngay hen tai kham tiep theo
    private int lanThu; // số thứ tự lượt khám của bệnh nhân, không phải buổi phác đồ

    // Quan he doi tuong
    private BenhNhan benhNhan;
    private NhanVien nhanVien; // bac si phu trach
    private PhongKham phong;
    private HoaDon hoaDonPhiKham; // hoa don phi kham da thu truoc khi lap phieu

    private String trieuChung;
    private String khamLamSang;
    private String tienSuTaiLanKham;
    private String diUngTaiLanKham;
    private String thuocDangDung;
    private String danDo;
    private boolean chanDoanSoBo;
    private int phienBan;

    public PhieuKham() {
    }

    public PhieuKham(String maPhieuKham) {
        this.maPhieuKham = maPhieuKham;
    }

    public String getTrieuChung() {
        return trieuChung;
    }

    public void setTrieuChung(String trieuChung) {
        this.trieuChung = trieuChung;
    }

    public String getKhamLamSang() {
        return khamLamSang;
    }

    public void setKhamLamSang(String khamLamSang) {
        this.khamLamSang = khamLamSang;
    }

    public String getTienSuTaiLanKham() {
        return tienSuTaiLanKham;
    }

    public void setTienSuTaiLanKham(String tienSuTaiLanKham) {
        this.tienSuTaiLanKham = tienSuTaiLanKham;
    }

    public String getDiUngTaiLanKham() {
        return diUngTaiLanKham;
    }

    public void setDiUngTaiLanKham(String diUngTaiLanKham) {
        this.diUngTaiLanKham = diUngTaiLanKham;
    }

    public String getThuocDangDung() {
        return thuocDangDung;
    }

    public void setThuocDangDung(String thuocDangDung) {
        this.thuocDangDung = thuocDangDung;
    }

    public String getDanDo() {
        return danDo;
    }

    public void setDanDo(String danDo) {
        this.danDo = danDo;
    }

    public boolean isChanDoanSoBo() {
        return chanDoanSoBo;
    }

    public void setChanDoanSoBo(boolean chanDoanSoBo) {
        this.chanDoanSoBo = chanDoanSoBo;
    }

    public int getPhienBan() {
        return phienBan;
    }

    public void setPhienBan(int phienBan) {
        this.phienBan = phienBan;
    }

    public String getMaPhieuKham() {
        return maPhieuKham;
    }

    public void setMaPhieuKham(String maPhieuKham) {
        if (this.maPhieuKham != null && !Objects.equals(this.maPhieuKham, maPhieuKham)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maPhieuKham = maPhieuKham;
    }

    public LocalDate getNgayKham() {
        return ngayKham;
    }

    public void setNgayKham(LocalDate ngayKham) {
        this.ngayKham = ngayKham;
    }

    public int getSoThuTu() {
        return soThuTu;
    }

    public void setSoThuTu(int soThuTu) {
        this.soThuTu = soThuTu;
    }

    public String getLyDoKham() {
        return lyDoKham;
    }

    public void setLyDoKham(String lyDoKham) {
        this.lyDoKham = lyDoKham;
    }

    public String getChanDoan() {
        return chanDoan;
    }

    public void setChanDoan(String chanDoan) {
        this.chanDoan = chanDoan;
    }

    public String getKetQuaDieuTri() {
        return ketQuaDieuTri;
    }

    public void setKetQuaDieuTri(String ketQuaDieuTri) {
        this.ketQuaDieuTri = ketQuaDieuTri;
    }

    public String getGhiChuThuocSuDung() {
        return ghiChuThuocSuDung;
    }

    public void setGhiChuThuocSuDung(String ghiChuThuocSuDung) {
        this.ghiChuThuocSuDung = ghiChuThuocSuDung;
    }

    public String getGhiChuThuocTuMua() {
        return ghiChuThuocTuMua;
    }

    public void setGhiChuThuocTuMua(String ghiChuThuocTuMua) {
        this.ghiChuThuocTuMua = ghiChuThuocTuMua;
    }

    public TrangThaiPhieuKham getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiPhieuKham trangThai) {
        this.trangThai = trangThai;
    }

    public String getMaHoSo() {
        return hoSoBenhAn == null ? null : hoSoBenhAn.getMaHoSo();
    }

    public void setMaHoSo(String maHoSo) {
        if (maHoSo == null) {
            hoSoBenhAn = null;
        } else if (hoSoBenhAn == null || !maHoSo.equals(hoSoBenhAn.getMaHoSo())) {
            hoSoBenhAn = new HoSoBenhAn(maHoSo);
        }
    }

    public HoSoBenhAn getHoSoBenhAn() {
        return hoSoBenhAn;
    }

    public void setHoSoBenhAn(HoSoBenhAn hoSoBenhAn) {
        this.hoSoBenhAn = hoSoBenhAn;
    }

    public String getPhacDieuTri() {
        return phacDieuTri;
    }

    public void setPhacDieuTri(String phacDieuTri) {
        this.phacDieuTri = phacDieuTri;
    }

    public LocalDate getNgayHenTiep() {
        return ngayHenTiep;
    }

    public void setNgayHenTiep(LocalDate ngayHenTiep) {
        this.ngayHenTiep = ngayHenTiep;
    }

    public int getLanThu() {
        return lanThu;
    }

    public void setLanThu(int lanThu) {
        this.lanThu = lanThu;
    }

    // ---- Quan he BenhNhan ----
    public BenhNhan getBenhNhan() {
        return benhNhan;
    }

    public void setBenhNhan(BenhNhan benhNhan) {
        this.benhNhan = benhNhan;
    }

    public String getMaBenhNhan() {
        return benhNhan != null ? benhNhan.getMaBenhNhan() : null;
    }

    public void setMaBenhNhan(String maBenhNhan) {
        if (maBenhNhan == null || benhNhan == null || !maBenhNhan.equals(benhNhan.getMaBenhNhan())) {
            benhNhan = maBenhNhan == null ? null : new BenhNhan(maBenhNhan);
        }
    }

    public String getBenhNhanString() {
        return benhNhan == null ? "" : benhNhan.getMaBenhNhan() + " - " + benhNhan.getHoTen();
    }

    public String getTenBenhNhan() {
        return benhNhan != null ? benhNhan.getHoTen() : null;
    }

    // ---- Quan he NhanVien (bac si) ----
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

    public String getTenBacSi() {
        return nhanVien != null ? nhanVien.getHoTen() : null;
    }

    // ---- Quan he PhongKham ----
    public PhongKham getPhong() {
        return phong;
    }

    public void setPhong(PhongKham phong) {
        this.phong = phong;
    }

    public String getMaPhong() {
        return phong != null ? phong.getMaPhong() : null;
    }

    public void setMaPhong(String maPhong) {
        if (maPhong == null || phong == null || !maPhong.equals(phong.getMaPhong())) {
            phong = maPhong == null ? null : new PhongKham(maPhong);
        }
    }

    public String getTenPhong() {
        return phong != null ? phong.getTenPhong() : null;
    }

    // ---- Quan he HoaDon (phi kham da thu) ----
    public HoaDon getHoaDonPhiKham() {
        return hoaDonPhiKham;
    }

    public void setHoaDonPhiKham(HoaDon hoaDonPhiKham) {
        this.hoaDonPhiKham = hoaDonPhiKham;
    }

    public String getMaHoaDonPhiKham() {
        return hoaDonPhiKham != null ? hoaDonPhiKham.getMaHoaDon() : null;
    }

    public void setMaHoaDonPhiKham(String maHoaDonPhiKham) {
        if (maHoaDonPhiKham == null || hoaDonPhiKham == null
                || !maHoaDonPhiKham.equals(hoaDonPhiKham.getMaHoaDon())) {
            hoaDonPhiKham = maHoaDonPhiKham == null ? null : new HoaDon(maHoaDonPhiKham);
        }
    }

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

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "PhieuKham[" + Objects.toString(maPhieuKham, "") + "]";
    }
}
