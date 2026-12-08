package entity;

/**
 * Mô tả phòng khám, bác sĩ phụ trách và trạng thái nhận bệnh.
 * @param maPhong mã phòng
 * @param tenPhong tên phòng
 * @param maBacSi mã bác sĩ
 * @param tenBacSi tên bác sĩ
 * @param dangNhanBenh trạng thái nhận bệnh
 */
public record PhongKham(String maPhong, String tenPhong, String maBacSi, String tenBacSi,
        boolean dangNhanBenh) {
    /**
     * Tạo chuỗi hiển thị cho phòng khám.
     * @return chuỗi biểu diễn dùng để hiển thị
     */
    @Override
    public String toString() {
        return tenPhong + (dangNhanBenh ? " — Đang nhận" : " — Tạm ngưng");
    }
}
