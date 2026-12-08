package entity;

import java.util.Objects;

/** Mặt hàng trong kho cùng đơn vị tính, lượng tồn và ngưỡng cần bổ sung. */
public class HangHoa {
    /** Mã hàng hóa. */
    private final String maHangHoa;
    /** Tên hàng hóa. */
    private final String tenHangHoa;
    /** Đơn vị tính. */
    private final String donViTinh;
    /** Số lượng hiện còn trong kho. */
    private final int soLuongTon;
    /** Ngưỡng tồn dùng để cảnh báo cần bổ sung hàng. */
    private final int mucTonToiThieu;

    /**
     * Khởi tạo hàng hóa.
     * @param maHangHoa mã hàng hóa
     * @param tenHangHoa tên hàng hóa
     * @param donViTinh đơn vị tính
     * @param soLuongTon số lượng tồn
     * @param mucTonToiThieu mục tồn tối thiểu
     */
    public HangHoa(String maHangHoa, String tenHangHoa, String donViTinh, int soLuongTon, int mucTonToiThieu) {
        this.maHangHoa = maHangHoa;
        this.tenHangHoa = tenHangHoa;
        this.donViTinh = donViTinh;
        this.soLuongTon = soLuongTon;
        this.mucTonToiThieu = mucTonToiThieu;
    }

    /** @return mã hàng hóa */
    public String getMaHangHoa() {
        return maHangHoa;
    }

    /** @return tên hàng hóa */
    public String getTenHangHoa() {
        return tenHangHoa;
    }

    /** @return đơn vị tính */
    public String getDonViTinh() {
        return donViTinh;
    }

    /** @return số lượng tồn */
    public int getSoLuongTon() {
        return soLuongTon;
    }

    /** @return mục tồn tối thiểu */
    public int getMucTonToiThieu() {
        return mucTonToiThieu;
    }

    /**
     * So sánh lượng tồn hiện tại với mức tối thiểu cần duy trì.
     * @return true nếu số lượng tồn nhỏ hơn hoặc bằng mức tối thiểu
     */
    public boolean canBoSung() {
        return soLuongTon <= mucTonToiThieu;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của hàng hóa.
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
        HangHoa other = (HangHoa) obj;
        return maHangHoa != null && !maHangHoa.isBlank() && maHangHoa.equals(other.maHangHoa);
    }

    /**
     * Cung cấp mã băm dùng khi lưu hàng hóa trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho hàng hóa.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return Objects.toString(maHangHoa, "") + " - " + Objects.toString(tenHangHoa, "");
    }
}
