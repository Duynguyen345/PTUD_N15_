package entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Ca thu ngân.
 * @param maCa mã ca
 * @param maNhanVien mã nhân viên
 * @param tenNhanVien tên nhân viên
 * @param moLuc thời điểm mở ca
 * @param chotLuc thời điểm chốt ca
 * @param doanhThuDichVu doanh thu dịch vụ
 * @param phiKhamThuHo phí khám thu hồ
 */
public record CaThuNgan(String maCa, String maNhanVien, String tenNhanVien,
        LocalDateTime moLuc, LocalDateTime chotLuc,
        BigDecimal doanhThuDichVu, BigDecimal phiKhamThuHo) {
    /**
     * Kiểm tra ca chưa được chốt.
     * @return true nếu ca còn mở
     */
    public boolean dangMo() { return chotLuc == null; }
}
