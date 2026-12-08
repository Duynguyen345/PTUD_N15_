package entity;

import java.time.LocalDate;

/**
 * Thông tin phiếu khám dùng để theo dõi bệnh nhân từ lúc lập phiếu đến thanh toán.
 * @param maPhieuKham mã phiếu khám
 * @param ngayKham ngày khám
 * @param soThuTu số thứ tự
 * @param maPhong mã phòng
 * @param maBenhNhan mã bệnh nhân
 * @param tenBenhNhan tên bệnh nhân
 * @param maBacSi mã bác sĩ
 * @param tenBacSi tên bác sĩ
 * @param lyDoKham lý do khám
 * @param trangThai trạng thái nghiệp vụ
 * @param maHoaDonPhiKham mã hóa đơn phí khám
 */
public record PhieuLeTan(String maPhieuKham, LocalDate ngayKham, int soThuTu,
        String maPhong, String maBenhNhan, String tenBenhNhan, String maBacSi,
        String tenBacSi, String lyDoKham, String trangThai, String maHoaDonPhiKham) {
}
