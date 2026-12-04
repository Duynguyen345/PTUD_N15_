package entity;

import java.util.Objects;
import util.MaThongBao;

public class PhongKham {
    private String maPhong;
    private String tenPhong;
    private boolean dangNhanBenh;
    private NhanVien bacSi;

    public PhongKham() {
    }

    public PhongKham(String maPhong) {
        this.maPhong = maPhong;
    }

    public PhongKham(String maPhong, String tenPhong, boolean dangNhanBenh) {
        this.maPhong = maPhong;
        this.tenPhong = tenPhong;
        this.dangNhanBenh = dangNhanBenh;
    }

    public PhongKham(String maPhong, String tenPhong, boolean dangNhanBenh,
            String maBacSi) {
        this(maPhong, tenPhong, dangNhanBenh);
        setMaBacSi(maBacSi);
    }

    public String getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(String maPhong) {
        if (this.maPhong != null && !Objects.equals(this.maPhong, maPhong)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maPhong = maPhong;
    }

    public String getTenPhong() {
        return tenPhong;
    }

    public void setTenPhong(String tenPhong) {
        this.tenPhong = tenPhong;
    }

    public boolean isDangNhanBenh() {
        return dangNhanBenh;
    }

    public void setDangNhanBenh(boolean dangNhanBenh) {
        this.dangNhanBenh = dangNhanBenh;
    }

    public String getMaBacSi() {
        return bacSi == null ? null : bacSi.getMaNhanVien();
    }

    public void setMaBacSi(String maBacSi) {
        if (maBacSi == null) {
            bacSi = null;
        } else if (bacSi == null || !maBacSi.equals(bacSi.getMaNhanVien())) {
            bacSi = new NhanVien(maBacSi);
        }
    }

    public NhanVien getBacSi() {
        return bacSi;
    }

    public void setBacSi(NhanVien bacSi) {
        this.bacSi = bacSi;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        PhongKham other = (PhongKham) obj;
        return maPhong != null && !maPhong.isBlank() && maPhong.equals(other.maPhong);
    }

    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return maPhong + " - " + tenPhong + (dangNhanBenh ? " (đang nhận bệnh)" : "");
    }
}
