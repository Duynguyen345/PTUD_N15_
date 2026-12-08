package entity;

import java.util.Objects;
import util.MaThongBao;

/** Lưu tiền sử và thông tin chuyên môn dùng qua nhiều lần khám của bệnh nhân. */
public class HoSoBenhAn {
    /** Mã hồ sơ. */
    private String maHoSo;
    /** Tiền sử bệnh lý. */
    private String tienSuBenhLy;
    /** Ghi chú chuyên môn. */
    private String ghiChuChuyenMon;
    /** Bệnh nhân. */
    private BenhNhan benhNhan;

    /** Khởi tạo hồ sơ bệnh án. */
    public HoSoBenhAn() {
    }

    /**
     * Tạo hồ sơ bệnh án từ mã định danh.
     * @param maHoSo mã hồ sơ
     */
    public HoSoBenhAn(String maHoSo) {
        this.maHoSo = maHoSo;
    }

    /**
     * Khởi tạo hồ sơ bệnh án.
     * @param maHoSo mã hồ sơ
     * @param tienSuBenhLy tiền sử bệnh lý
     * @param ghiChuChuyenMon ghi chú chuyên môn
     * @param maBenhNhan mã bệnh nhân
     */
    public HoSoBenhAn(String maHoSo, String tienSuBenhLy, String ghiChuChuyenMon, String maBenhNhan) {
        this.maHoSo = maHoSo;
        this.tienSuBenhLy = tienSuBenhLy;
        this.ghiChuChuyenMon = ghiChuChuyenMon;
        setMaBenhNhan(maBenhNhan);
    }

    /** @return mã hồ sơ */
    public String getMaHoSo() {
        return maHoSo;
    }

    /**
     * Gán mã hồ sơ lần đầu và bảo vệ mã đã cấp.
     * @param maHoSo mã hồ sơ
     */
    public void setMaHoSo(String maHoSo) {
        if (this.maHoSo != null && !Objects.equals(this.maHoSo, maHoSo)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maHoSo = maHoSo;
    }

    /** @return tiền sử bệnh lý */
    public String getTienSuBenhLy() {
        return tienSuBenhLy;
    }

    /** @param tienSuBenhLy tiền sử bệnh lý cần gán */
    public void setTienSuBenhLy(String tienSuBenhLy) {
        this.tienSuBenhLy = tienSuBenhLy;
    }

    /** @return ghi chú chuyên môn */
    public String getGhiChuChuyenMon() {
        return ghiChuChuyenMon;
    }

    /** @param ghiChuChuyenMon ghi chú chuyên môn cần gán */
    public void setGhiChuChuyenMon(String ghiChuChuyenMon) {
        this.ghiChuChuyenMon = ghiChuChuyenMon;
    }

    /** @return mã bệnh nhân, hoặc null nếu chưa có liên kết */
    public String getMaBenhNhan() {
        return benhNhan == null ? null : benhNhan.getMaBenhNhan();
    }

    /** @param maBenhNhan mã bệnh nhân cần gán */
    public void setMaBenhNhan(String maBenhNhan) {
        if (maBenhNhan == null) {
            benhNhan = null;
        } else if (benhNhan == null || !maBenhNhan.equals(benhNhan.getMaBenhNhan())) {
            benhNhan = new BenhNhan(maBenhNhan);
        }
    }

    /** @return bệnh nhân */
    public BenhNhan getBenhNhan() {
        return benhNhan;
    }

    /** @param benhNhan bệnh nhân cần gán */
    public void setBenhNhan(BenhNhan benhNhan) {
        this.benhNhan = benhNhan;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của hồ sơ bệnh án.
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
        HoSoBenhAn other = (HoSoBenhAn) obj;
        return maHoSo != null && !maHoSo.isBlank() && maHoSo.equals(other.maHoSo);
    }

    /**
     * Cung cấp mã băm dùng khi lưu hồ sơ bệnh án trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho hồ sơ bệnh án.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return "HoSoBenhAn[" + Objects.toString(maHoSo, "") + "]";
    }
}
