package entity;

/** Một dòng dự toán thuộc hạng mục; không phải chỉ định thu tiền trong phiếu khám. */
public class DuToanDichVu extends DongDichVu {
    /** Hạng mục. */
    private KeHoachDieuTri.HangMuc hangMuc;

    /** Khởi tạo dự toán dịch vụ. */
    public DuToanDichVu() {
    }

    /**
     * Khởi tạo dự toán dịch vụ.
     * @param hangMuc hạng mục
     * @param dichVu dịch vụ
     */
    public DuToanDichVu(KeHoachDieuTri.HangMuc hangMuc, DichVu dichVu) {
        this.hangMuc = hangMuc;
        setDichVu(dichVu);
    }

    /** @return hạng mục */
    public KeHoachDieuTri.HangMuc getHangMuc() {
        return hangMuc;
    }

    /** @param hangMuc hạng mục cần gán */
    public void setHangMuc(KeHoachDieuTri.HangMuc hangMuc) {
        this.hangMuc = hangMuc;
    }

    /** @return mã hạng mục */
    private String maHangMuc() {
        return hangMuc == null ? null : hangMuc.getMaHangMuc();
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của dự toán dịch vụ.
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
        DuToanDichVu other = (DuToanDichVu) obj;
        return maHangMuc() != null && !maHangMuc().isBlank() && maHangMuc().equals(other.maHangMuc())
                && getMaDichVu() != null && !getMaDichVu().isBlank() && getMaDichVu().equals(other.getMaDichVu());
    }

    /**
     * Cung cấp mã băm dùng khi lưu dự toán dịch vụ trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
