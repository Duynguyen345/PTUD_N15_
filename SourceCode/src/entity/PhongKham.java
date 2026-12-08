package entity;

import java.util.Objects;
import util.MaThongBao;

/** Mô tả phòng khám, bác sĩ phụ trách và trạng thái nhận bệnh. */
public class PhongKham {
    /** Mã phòng. */
    private String maPhong;
    /** Tên phòng. */
    private String tenPhong;
    /** Trạng thái nhận bệnh. */
    private boolean dangNhanBenh;
    /** Bác sĩ. */
    private NhanVien bacSi;

    /** Khởi tạo phòng khám. */
    public PhongKham() {
    }

    /**
     * Tạo phòng khám từ mã định danh.
     * @param maPhong mã phòng
     */
    public PhongKham(String maPhong) {
        this.maPhong = maPhong;
    }

    /**
     * Khởi tạo phòng khám.
     * @param maPhong mã phòng
     * @param tenPhong tên phòng
     * @param dangNhanBenh trạng thái nhận bệnh
     */
    public PhongKham(String maPhong, String tenPhong, boolean dangNhanBenh) {
        this.maPhong = maPhong;
        this.tenPhong = tenPhong;
        this.dangNhanBenh = dangNhanBenh;
    }

    /**
     * Khởi tạo phòng khám.
     * @param maPhong mã phòng
     * @param tenPhong tên phòng
     * @param dangNhanBenh trạng thái nhận bệnh
     * @param maBacSi mã bác sĩ
     */
    public PhongKham(String maPhong, String tenPhong, boolean dangNhanBenh,
            String maBacSi) {
        this(maPhong, tenPhong, dangNhanBenh);
        setMaBacSi(maBacSi);
    }

    /** @return mã phòng */
    public String getMaPhong() {
        return maPhong;
    }

    /**
     * Gán mã phòng lần đầu và bảo vệ mã đã cấp.
     * @param maPhong mã phòng
     */
    public void setMaPhong(String maPhong) {
        if (this.maPhong != null && !Objects.equals(this.maPhong, maPhong)) {
            throw new IllegalArgumentException(MaThongBao.EN01);
        }
        this.maPhong = maPhong;
    }

    /** @return tên phòng */
    public String getTenPhong() {
        return tenPhong;
    }

    /** @param tenPhong tên phòng cần gán */
    public void setTenPhong(String tenPhong) {
        this.tenPhong = tenPhong;
    }

    /**
     * Kiểm tra trạng thái nhận bệnh.
     * @return true nếu phòng đang nhận bệnh
     */
    public boolean isDangNhanBenh() {
        return dangNhanBenh;
    }

    /** @param dangNhanBenh trạng thái nhận bệnh cần gán */
    public void setDangNhanBenh(boolean dangNhanBenh) {
        this.dangNhanBenh = dangNhanBenh;
    }

    /** @return mã bác sĩ, hoặc null nếu chưa có liên kết */
    public String getMaBacSi() {
        return bacSi == null ? null : bacSi.getMaNhanVien();
    }

    /** @param maBacSi mã bác sĩ cần gán */
    public void setMaBacSi(String maBacSi) {
        if (maBacSi == null) {
            bacSi = null;
        } else if (bacSi == null || !maBacSi.equals(bacSi.getMaNhanVien())) {
            bacSi = new NhanVien(maBacSi);
        }
    }

    /** @return bác sĩ */
    public NhanVien getBacSi() {
        return bacSi;
    }

    /** @param bacSi bác sĩ cần gán */
    public void setBacSi(NhanVien bacSi) {
        this.bacSi = bacSi;
    }

    /**
     * So sánh hai đối tượng theo điều kiện định danh của phòng khám.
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
        PhongKham other = (PhongKham) obj;
        return maPhong != null && !maPhong.isBlank() && maPhong.equals(other.maPhong);
    }

    /**
     * Cung cấp mã băm dùng khi lưu phòng khám trong tập hợp.
     * @return mã băm của đối tượng
     */
    @Override
    public int hashCode() {
        // Giữ nguyên bucket khi đối tượng mới được cấp mã sau lúc khởi tạo.
        return getClass().hashCode();
    }

    /**
     * Tạo chuỗi hiển thị cho phòng khám.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return maPhong + " - " + tenPhong + (dangNhanBenh ? " (đang nhận bệnh)" : "");
    }
}
