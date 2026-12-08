package entity;

import java.time.LocalDateTime;
import java.util.Objects;
import util.MaThongBao;

/** Kết quả khám gắn với một ghi nhận, gồm nhận xét và tệp kết quả nếu có. */
public class KetQuaKham {
    /** Mã kết quả. */
    private String maKetQua;
    /** Nhận xét về kết quả khám. */
    private String nhanXet;
    /** Lý do bổ sung. */
    private String lyDoBoSung;
    /** Tên tệp. */
    private String tenTep;
    /** Loại tệp. */
    private String loaiTep;
    /** Ghi nhận. */
    private GhiNhanKham ghiNhan;
    /** Người ghi. */
    private NhanVien nguoiGhi;
    /** Ngày thực hiện. */
    private LocalDateTime ngayThucHien;
    /** Thời điểm ghi. */
    private LocalDateTime thoiDiemGhi;

    /** Khởi tạo kết quả khám. */
    public KetQuaKham() {
    }

    /**
     * Tạo kết quả khám từ mã định danh.
     * @param maKetQua mã kết quả
     */
    public KetQuaKham(String maKetQua) {
        this.maKetQua = maKetQua;
    }

    /** @return mã kết quả */
    public String getMaKetQua() {
        return maKetQua;
    }

    /**
     * Gán mã kết quả lần đầu và bảo vệ mã đã cấp.
     * @param maKetQua mã kết quả
     */
    public void setMaKetQua(String maKetQua) {
        if (this.maKetQua != null && !Objects.equals(this.maKetQua, maKetQua)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maKetQua = maKetQua;
    }

    /** @return nhận xét */
    public String getNhanXet() {
        return nhanXet;
    }

    /** @param nhanXet nhận xét cần gán */
    public void setNhanXet(String nhanXet) {
        this.nhanXet = nhanXet;
    }

    /** @return lý do bổ sung */
    public String getLyDoBoSung() {
        return lyDoBoSung;
    }

    /** @param lyDoBoSung lý do bổ sung cần gán */
    public void setLyDoBoSung(String lyDoBoSung) {
        this.lyDoBoSung = lyDoBoSung;
    }

    /** @return tên tệp */
    public String getTenTep() {
        return tenTep;
    }

    /** @param tenTep tên tệp cần gán */
    public void setTenTep(String tenTep) {
        this.tenTep = tenTep;
    }

    /** @return loại tệp */
    public String getLoaiTep() {
        return loaiTep;
    }

    /** @param loaiTep loại tệp cần gán */
    public void setLoaiTep(String loaiTep) {
        this.loaiTep = loaiTep;
    }

    /** @return ghi nhận */
    public GhiNhanKham getGhiNhan() {
        return ghiNhan;
    }

    /** @param ghiNhan ghi nhận cần gán */
    public void setGhiNhan(GhiNhanKham ghiNhan) {
        this.ghiNhan = ghiNhan;
    }

    /** @return người ghi */
    public NhanVien getNguoiGhi() {
        return nguoiGhi;
    }

    /** @param nguoiGhi người ghi cần gán */
    public void setNguoiGhi(NhanVien nguoiGhi) {
        this.nguoiGhi = nguoiGhi;
    }

    /** @return ngày thực hiện */
    public LocalDateTime getNgayThucHien() {
        return ngayThucHien;
    }

    /** @param ngayThucHien ngày thực hiện cần gán */
    public void setNgayThucHien(LocalDateTime ngayThucHien) {
        this.ngayThucHien = ngayThucHien;
    }

    /** @return thời điểm ghi */
    public LocalDateTime getThoiDiemGhi() {
        return thoiDiemGhi;
    }

    /** @param thoiDiemGhi thời điểm ghi cần gán */
    public void setThoiDiemGhi(LocalDateTime thoiDiemGhi) {
        this.thoiDiemGhi = thoiDiemGhi;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của kết quả khám.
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
        KetQuaKham other = (KetQuaKham) obj;
        return maKetQua != null && !maKetQua.isBlank() && maKetQua.equals(other.maKetQua);
    }

    /**
     * Cung cấp mã băm dùng khi lưu kết quả khám trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho kết quả khám.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "KetQuaKham[" + Objects.toString(maKetQua, "") + "]";
    }
}
