package entity;

/** Một dòng dự toán thuộc hạng mục; không phải chỉ định thu tiền trong phiếu khám. */
public class DuToanDichVu extends DongDichVu {
    private KeHoachDieuTri.HangMuc hangMuc;

    public DuToanDichVu() {
    }

    public DuToanDichVu(KeHoachDieuTri.HangMuc hangMuc, DichVu dichVu) {
        this.hangMuc = hangMuc;
        setDichVu(dichVu);
    }

    public KeHoachDieuTri.HangMuc getHangMuc() {
        return hangMuc;
    }

    public void setHangMuc(KeHoachDieuTri.HangMuc hangMuc) {
        this.hangMuc = hangMuc;
    }

    private String maHangMuc() {
        return hangMuc == null ? null : hangMuc.getMaHangMuc();
    }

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

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
