package entity;

import java.math.BigDecimal;
import java.util.Objects;
import util.MaThongBao;

/** Mô tả dịch vụ, giá niêm yết và trạng thái phục vụ. */
public class DichVu {
    /** Phạm vi tính dịch vụ khi chỉ định theo răng hoặc toàn cảnh. */
    public enum PhamViApDung {
        LINH_HOAT, THEO_RANG, TOAN_CANH
    }

    /** Phạm vi áp dụng. */
    private PhamViApDung phamViApDung = PhamViApDung.LINH_HOAT;
    /** Mã dịch vụ trong danh mục. */
    private String maDichVu;
    /** Tên dịch vụ. */
    private String tenDichVu;
    /** Đơn giá hiện hành trong danh mục dịch vụ. */
    private BigDecimal donGiaNiemYet;
    /** Trạng thái của dịch vụ. */
    private TrangThaiDichVu trangThai;

    /** Nhóm dịch vụ. */
    private String nhomDichVu = "Chưa phân nhóm";
    /** Đơn vị tính. */
    private String donViTinh = "Lần";

    /** Khởi tạo dịch vụ. */
    public DichVu() {
    }

    /**
     * Tạo dịch vụ từ mã định danh.
     * @param maDichVu mã dịch vụ
     */
    public DichVu(String maDichVu) {
        this.maDichVu = maDichVu;
    }

    /**
     * Khởi tạo dịch vụ.
     * @param maDichVu mã dịch vụ
     * @param tenDichVu tên dịch vụ
     * @param donGiaNiemYet giá niêm yết của dịch vụ
     * @param trangThai trạng thái nghiệp vụ
     */
    public DichVu(String maDichVu, String tenDichVu, BigDecimal donGiaNiemYet, TrangThaiDichVu trangThai) {
        this.maDichVu = maDichVu;
        this.tenDichVu = tenDichVu;
        this.donGiaNiemYet = donGiaNiemYet;
        this.trangThai = trangThai;
    }

    /** @return mã dịch vụ */
    public String getMaDichVu() {
        return maDichVu;
    }

    /**
     * Gán mã dịch vụ lần đầu và bảo vệ mã đã cấp.
     * @param maDichVu mã dịch vụ
     */
    public void setMaDichVu(String maDichVu) {
        if (this.maDichVu != null && !Objects.equals(this.maDichVu, maDichVu)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maDichVu = maDichVu;
    }

    /** @return tên dịch vụ */
    public String getTenDichVu() {
        return tenDichVu;
    }

    /** @param tenDichVu tên dịch vụ cần gán */
    public void setTenDichVu(String tenDichVu) {
        this.tenDichVu = tenDichVu;
    }

    /** @return đơn giá niêm yết */
    public BigDecimal getDonGiaNiemYet() {
        return donGiaNiemYet;
    }

    /** @param donGiaNiemYet đơn giá niêm yết cần gán */
    public void setDonGiaNiemYet(BigDecimal donGiaNiemYet) {
        this.donGiaNiemYet = donGiaNiemYet;
    }

    /** @return trạng thái */
    public TrangThaiDichVu getTrangThai() {
        return trangThai;
    }

    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(TrangThaiDichVu trangThai) {
        this.trangThai = trangThai;
    }

    /** @return phạm vi áp dụng */
    public PhamViApDung getPhamViApDung() {
        return phamViApDung;
    }

    /** @param phamViApDung phạm vi áp dụng cần gán */
    public void setPhamViApDung(PhamViApDung phamViApDung) {
        this.phamViApDung = phamViApDung;
    }

    /** @return nhóm dịch vụ */
    public String getNhomDichVu() {
        return nhomDichVu;
    }

    /** @param nhomDichVu nhóm dịch vụ cần gán */
    public void setNhomDichVu(String nhomDichVu) {
        this.nhomDichVu = nhomDichVu;
    }

    /** @return đơn vị tính */
    public String getDonViTinh() {
        return donViTinh;
    }

    /** @param donViTinh đơn vị tính cần gán */
    public void setDonViTinh(String donViTinh) {
        this.donViTinh = donViTinh;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của dịch vụ.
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
        DichVu other = (DichVu) obj;
        return maDichVu != null && !maDichVu.isBlank() && maDichVu.equals(other.maDichVu);
    }

    /**
     * Cung cấp mã băm dùng khi lưu dịch vụ trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho dịch vụ.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return maDichVu + " - " + tenDichVu;
    }
}
