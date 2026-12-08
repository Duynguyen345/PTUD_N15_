package entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Thông tin khoản thu, hình thức thanh toán và tiền khách đưa tại quầy.
 * @param maHoaDon mã hóa đơn
 * @param maBenhNhan mã bệnh nhân
 * @param tenBenhNhan tên bệnh nhân
 * @param maPhieuKham mã phiếu khám
 * @param ngayThu ngày thu tiền
 * @param tongTien tổng tiền
 * @param tienKhachDua số tiền khách đã đưa
 * @param hinhThuc hình thức thanh toán
 * @param maNhanVien mã nhân viên
 */
public record HoaDonLeTan(String maHoaDon, String maBenhNhan, String tenBenhNhan,
        String maPhieuKham, LocalDateTime ngayThu, BigDecimal tongTien,
        BigDecimal tienKhachDua, HinhThucThanhToan hinhThuc, String maNhanVien) {
    /**
     * Tính phần chênh lệch giữa tiền khách đưa và tiền phải trả.
     * @return tiền khách đưa trừ khoản cần thanh toán
     */
    public BigDecimal tienThua() { return tienKhachDua.subtract(tongTien); }
    /**
     * Kiểm tra hóa đơn có phải khoản thu phí khám ban đầu.
     * @return true nếu đây là hóa đơn phí khám
     */
    public boolean laPhiKham() { return maPhieuKham == null; }
}
