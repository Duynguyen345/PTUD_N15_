package entity;

import java.time.LocalDateTime;

/** Thuốc trong một phiếu khám và hướng dẫn sử dụng do bác sĩ nhập. */
public class ChiTietCapThuoc {
    /** Hàm lượng và dạng dùng. */
    private String hamLuongDangDung;
    /** Liều mỗi lần. */
    private String lieuMoiLan;
    /** Đường dùng thuốc. */
    private String duongDung;
    /** Số lần dùng thuốc mỗi ngày. */
    private Integer soLanNgay;
    /** Số ngày. */
    private Integer soNgay;
    /** Buổi dùng thuốc. */
    private String buoiDung;
    /** Chẩn đoán liên quan. */
    private String chanDoanLienQuan;
    /** Ngày kê đơn. */
    private LocalDateTime ngayKe;
    /** Phiếu khám. */
    private PhieuKham phieuKham;
    private Thuoc thuoc; // quan he voi Thuoc
    /** Số lượng. */
    private int soLuong;
    /** Ghi chú cấp thuốc. */
    private String ghiChuCapThuoc;

    /** Khởi tạo chi tiết cấp thuốc. */
    public ChiTietCapThuoc() {
    }

    /**
     * Khởi tạo chi tiết cấp thuốc.
     * @param maPhieuKham mã phiếu khám
     * @param maThuoc mã thuốc
     * @param soLuong số lượng
     * @param ghiChuCapThuoc ghi chú cấp thuốc
     */
    public ChiTietCapThuoc(String maPhieuKham, String maThuoc, int soLuong, String ghiChuCapThuoc) {
        setMaPhieuKham(maPhieuKham);
        setMaThuoc(maThuoc);
        this.soLuong = soLuong;
        this.ghiChuCapThuoc = ghiChuCapThuoc;
    }

    /** @return hàm lượng và dạng dùng */
    public String getHamLuongDangDung() {
        return hamLuongDangDung;
    }

    /** @param hamLuongDangDung hàm lượng và dạng dùng cần gán */
    public void setHamLuongDangDung(String hamLuongDangDung) {
        this.hamLuongDangDung = hamLuongDangDung;
    }

    /** @return liều mỗi lần */
    public String getLieuMoiLan() {
        return lieuMoiLan;
    }

    /** @param lieuMoiLan liều mỗi lần cần gán */
    public void setLieuMoiLan(String lieuMoiLan) {
        this.lieuMoiLan = lieuMoiLan;
    }

    /** @return đường dùng thuốc */
    public String getDuongDung() {
        return duongDung;
    }

    /** @param duongDung đường dùng thuốc cần gán */
    public void setDuongDung(String duongDung) {
        this.duongDung = duongDung;
    }

    /** @return số lần dùng trong ngày */
    public Integer getSoLanNgay() {
        return soLanNgay;
    }

    /** @param soLanNgay số lần dùng trong ngày cần gán */
    public void setSoLanNgay(Integer soLanNgay) {
        this.soLanNgay = soLanNgay;
    }

    /** @return số ngày */
    public Integer getSoNgay() {
        return soNgay;
    }

    /** @param soNgay số ngày cần gán */
    public void setSoNgay(Integer soNgay) {
        this.soNgay = soNgay;
    }

    /** @return buổi dùng thuốc */
    public String getBuoiDung() {
        return buoiDung;
    }

    /** @param buoiDung buổi dùng thuốc cần gán */
    public void setBuoiDung(String buoiDung) {
        this.buoiDung = buoiDung;
    }

    /** @return chẩn đoán liên quan */
    public String getChanDoanLienQuan() {
        return chanDoanLienQuan;
    }

    /** @param chanDoanLienQuan chẩn đoán liên quan cần gán */
    public void setChanDoanLienQuan(String chanDoanLienQuan) {
        this.chanDoanLienQuan = chanDoanLienQuan;
    }

    /** @return ngày kê đơn */
    public LocalDateTime getNgayKe() {
        return ngayKe;
    }

    /** @param ngayKe ngày kê đơn cần gán */
    public void setNgayKe(LocalDateTime ngayKe) {
        this.ngayKe = ngayKe;
    }

    /** @return chỉ dẫn string, hoặc null nếu chưa có liên kết */
    public String getHuongDanString() {
        return java.util.stream.Stream
                .of(hamLuongDangDung, lieuMoiLan == null || lieuMoiLan.isBlank() ? null : "Liều/lần: " + lieuMoiLan, duongDung,
                        soLanNgay == null ? null : soLanNgay + " lần/ngày",
                        soNgay == null ? null : soNgay + " ngày",
                        buoiDung, ghiChuCapThuoc)
                .filter(s -> s != null && !s.isBlank()).collect(java.util.stream.Collectors.joining(" · "));
    }

    /**
     * Tạo bản sao để thao tác sau đó độc lập với dữ liệu ban đầu.
     * @param maPhieu mã phiếu khám
     * @return chi tiết cấp thuốc
     */
    public ChiTietCapThuoc saoChep(String maPhieu) {
        ChiTietCapThuoc t = new ChiTietCapThuoc(maPhieu, getMaThuoc(), soLuong, ghiChuCapThuoc);
        if (thuoc != null)
            t.setThuoc(new Thuoc(thuoc.getMaThuoc(), thuoc.getTenThuoc(), thuoc.getDonViTinh()));
        t.hamLuongDangDung = hamLuongDangDung;
        t.lieuMoiLan = lieuMoiLan;
        t.duongDung = duongDung;
        t.soLanNgay = soLanNgay;
        t.soNgay = soNgay;
        t.buoiDung = buoiDung;
        t.chanDoanLienQuan = chanDoanLienQuan;
        t.ngayKe = ngayKe;
        return t;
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

    /** @return số lượng */
    public int getSoLuong() {
        return soLuong;
    }

    /** @param soLuong số lượng cần gán */
    public void setSoLuong(int soLuong) {
        this.soLuong = soLuong;
    }

    /** @return ghi chú cấp thuốc */
    public String getGhiChuCapThuoc() {
        return ghiChuCapThuoc;
    }

    /** @param ghiChuCapThuoc ghi chú cấp thuốc cần gán */
    public void setGhiChuCapThuoc(String ghiChuCapThuoc) {
        this.ghiChuCapThuoc = ghiChuCapThuoc;
    }

    /** @return thuốc */
    public Thuoc getThuoc() {
        return thuoc;
    }

    /** @param thuoc thuốc cần gán */
    public void setThuoc(Thuoc thuoc) {
        this.thuoc = thuoc;
    }

    /** @return mã thuốc */
    public String getMaThuoc() {
        return thuoc != null ? thuoc.getMaThuoc() : null;
    }

    /** @param maThuoc mã thuốc cần gán */
    public void setMaThuoc(String maThuoc) {
        if (maThuoc == null) {
            thuoc = null;
        } else if (thuoc == null || !maThuoc.equals(thuoc.getMaThuoc())) {
            thuoc = new Thuoc(maThuoc);
        }
    }

    /** @return tên thuốc */
    public String getTenThuoc() {
        return thuoc != null ? thuoc.getTenThuoc() : null;
    }

    /** @return đơn vị tính */
    public String getDonViTinh() {
        return thuoc != null ? thuoc.getDonViTinh() : null;
    }

    /** @return thuốc string */
    public String getThuocString() {
        return thuoc == null ? "" : thuoc.getMaThuoc() + " - " + thuoc.getTenThuoc();
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của chi tiết cấp thuốc.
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
        ChiTietCapThuoc other = (ChiTietCapThuoc) obj;
        return getMaPhieuKham() != null && !getMaPhieuKham().isBlank()
                && getMaPhieuKham().equals(other.getMaPhieuKham())
                && getMaThuoc() != null && !getMaThuoc().isBlank() && getMaThuoc().equals(other.getMaThuoc());
    }

    /**
     * Cung cấp mã băm dùng khi lưu chi tiết cấp thuốc trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
