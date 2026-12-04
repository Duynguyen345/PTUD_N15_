package entity;

import java.time.LocalDateTime;
import java.util.Objects;
import util.MaThongBao;

/** Kết quả khám gắn với một ghi nhận, gồm nhận xét và tệp kết quả nếu có. */
public class KetQuaKham {
    private String maKetQua;
    private String nhanXet;
    private String lyDoBoSung;
    private String tenTep;
    private String loaiTep;
    private GhiNhanKham ghiNhan;
    private NhanVien nguoiGhi;
    private LocalDateTime ngayThucHien;
    private LocalDateTime thoiDiemGhi;

    public KetQuaKham() {
    }

    public KetQuaKham(String maKetQua) {
        this.maKetQua = maKetQua;
    }

    public String getMaKetQua() {
        return maKetQua;
    }

    public void setMaKetQua(String maKetQua) {
        if (this.maKetQua != null && !Objects.equals(this.maKetQua, maKetQua)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maKetQua = maKetQua;
    }

    public String getNhanXet() {
        return nhanXet;
    }

    public void setNhanXet(String nhanXet) {
        this.nhanXet = nhanXet;
    }

    public String getLyDoBoSung() {
        return lyDoBoSung;
    }

    public void setLyDoBoSung(String lyDoBoSung) {
        this.lyDoBoSung = lyDoBoSung;
    }

    public String getTenTep() {
        return tenTep;
    }

    public void setTenTep(String tenTep) {
        this.tenTep = tenTep;
    }

    public String getLoaiTep() {
        return loaiTep;
    }

    public void setLoaiTep(String loaiTep) {
        this.loaiTep = loaiTep;
    }

    public GhiNhanKham getGhiNhan() {
        return ghiNhan;
    }

    public void setGhiNhan(GhiNhanKham ghiNhan) {
        this.ghiNhan = ghiNhan;
    }

    public NhanVien getNguoiGhi() {
        return nguoiGhi;
    }

    public void setNguoiGhi(NhanVien nguoiGhi) {
        this.nguoiGhi = nguoiGhi;
    }

    public LocalDateTime getNgayThucHien() {
        return ngayThucHien;
    }

    public void setNgayThucHien(LocalDateTime ngayThucHien) {
        this.ngayThucHien = ngayThucHien;
    }

    public LocalDateTime getThoiDiemGhi() {
        return thoiDiemGhi;
    }

    public void setThoiDiemGhi(LocalDateTime thoiDiemGhi) {
        this.thoiDiemGhi = thoiDiemGhi;
    }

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

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "KetQuaKham[" + Objects.toString(maKetQua, "") + "]";
    }
}
