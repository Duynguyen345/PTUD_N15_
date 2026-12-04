package entity;

import java.util.Objects;

public class HangHoa {
    private final String maHangHoa;
    private final String tenHangHoa;
    private final String donViTinh;
    private final int soLuongTon;
    private final int mucTonToiThieu;

    public HangHoa(String maHangHoa, String tenHangHoa, String donViTinh, int soLuongTon, int mucTonToiThieu) {
        this.maHangHoa = maHangHoa;
        this.tenHangHoa = tenHangHoa;
        this.donViTinh = donViTinh;
        this.soLuongTon = soLuongTon;
        this.mucTonToiThieu = mucTonToiThieu;
    }

    public String getMaHangHoa() {
        return maHangHoa;
    }

    public String getTenHangHoa() {
        return tenHangHoa;
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public int getSoLuongTon() {
        return soLuongTon;
    }

    public int getMucTonToiThieu() {
        return mucTonToiThieu;
    }

    public boolean canBoSung() {
        return soLuongTon <= mucTonToiThieu;
    }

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

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return Objects.toString(maHangHoa, "") + " - " + Objects.toString(tenHangHoa, "");
    }
}
