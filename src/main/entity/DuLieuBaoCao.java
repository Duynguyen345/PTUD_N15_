package entity;

import java.time.LocalDate;
import java.util.List;

/**
 * Tập hợp các dòng thống kê lượt khám và dịch vụ trong kỳ báo cáo.
 * @param tuNgay ngày đầu của khoảng tra cứu
 * @param denNgay ngày cuối của khoảng tra cứu
 * @param danhSachLuotKham danh sách lượt khám
 * @param danhSachDichVu danh sách dịch vụ
 */
public record DuLieuBaoCao(LocalDate tuNgay, LocalDate denNgay, List<DongThongKe> danhSachLuotKham,
        List<DongThongKe> danhSachDichVu) {
    /**
     * Khởi tạo dữ liệu báo cáo.
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     * @param danhSachLuotKham danh sách lượt khám
     * @param danhSachDichVu danh sách dịch vụ
     */
    public DuLieuBaoCao {
        danhSachLuotKham = List.copyOf(danhSachLuotKham);
        danhSachDichVu = List.copyOf(danhSachDichVu);
    }

    /**
     * Một mục và giá trị tương ứng trong báo cáo.
     * @param nhan nhãn hiển thị
     * @param soLuong số lượng
     */
    public record DongThongKe(String nhan, long soLuong) {
    }
}
