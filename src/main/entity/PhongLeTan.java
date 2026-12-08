package entity;

/**
 * Tình trạng nhân sự và hàng chờ của phòng khám tại quầy tiếp nhận.
 * @param maPhong mã phòng
 * @param tenPhong tên phòng
 * @param dangNhanBenh trạng thái nhận bệnh
 * @param maBacSi mã bác sĩ
 * @param tenBacSi tên bác sĩ
 * @param maPhuTa mã phụ tá
 * @param tenPhuTa tên phụ tá
 * @param soCho số lượt chờ
 * @param soDangKham số lượt đang khám
 */
public record PhongLeTan(String maPhong, String tenPhong, boolean dangNhanBenh,
        String maBacSi, String tenBacSi, String maPhuTa, String tenPhuTa,
        int soCho, int soDangKham) {
    /**
     * Kiểm tra phòng đang nhận bệnh và đã có bác sĩ cùng phụ tá.
     * @return true nếu phòng đang nhận bệnh và đã có đủ bác sĩ, phụ tá
     */
    public boolean sanSang() {
        return dangNhanBenh && maBacSi != null && maPhuTa != null;
    }
}
