package entity;

import java.time.LocalDate;

/**
 * Kết quả tra cứu một phiếu khám, không cung cấp thao tác sửa ở màn hình tra cứu.
 * @param maPhieuKham mã phiếu khám
 * @param ngayKham ngày khám
 * @param tenBacSi tên bác sĩ
 * @param chanDoan chẩn đoán
 * @param dieuTri điều trị
 * @param ghiChu ghi chú liên quan
 * @param trangThai trạng thái nghiệp vụ
 */
public record LichSuKham(String maPhieuKham, LocalDate ngayKham, String tenBacSi,
        String chanDoan, String dieuTri, String ghiChu, String trangThai) {
}
