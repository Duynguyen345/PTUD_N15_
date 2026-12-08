package entity;

import java.math.BigDecimal;

/**
 * Thông tin dịch vụ trên phiếu dùng để tính tiền.
 * @param maDichVu mã dịch vụ
 * @param tenDichVu tên dịch vụ
 * @param donGia đơn giá
 */
public record DichVuThanhToan(String maDichVu, String tenDichVu, BigDecimal donGia) {
}
