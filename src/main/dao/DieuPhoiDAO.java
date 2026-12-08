package dao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import entity.*;

/** Hợp đồng lưu trữ; bản JDBC và bản bộ nhớ thực hiện cùng nghiệp vụ nguyên tử. */
public interface DieuPhoiDAO {
    /**
     * Tra danh sách phòng và tình trạng nhận bệnh.
     * @return danh sách phòng khám
     */
    List<PhongKham> layDanhSachPhong();
    /**
     * Lấy hàng chờ đúng ngày/phòng, tăng dần theo số thứ tự.
     * @param maPhong mã phòng
     * @param ngay ngày cần xử lý
     * @return danh sách lượt trong hàng chờ
     */
    List<LuotChoKham> layHangCho(String maPhong, LocalDate ngay);
    /**
     * Tìm theo mã, tên hoặc số điện thoại; từ khóa đã được BUS kiểm tra.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách bệnh nhân
     */
    List<BenhNhan> timBenhNhan(String tuKhoa);
    /**
     * Lấy lịch sử khám theo định danh bệnh nhân.
     * @param maBenhNhan mã bệnh nhân
     * @return danh sách lịch sử khám
     */
    List<LichSuKham> layLichSuKham(String maBenhNhan);
    /**
     * Bật/tắt nhận bệnh trong giao dịch có khóa phòng.
     * @param maPhong mã phòng
     * @param nhanBenh nhận bệnh
     * @param ngay ngày cần xử lý
     */
    void datNhanBenh(String maPhong, boolean nhanBenh, LocalDate ngay);
    /**
     * Gọi lượt đã trả phí nhỏ nhất; khóa phòng để tránh hai máy cùng gọi.
     * @param maPhong mã phòng
     * @param ngay ngày cần xử lý
     * @param thoiDiem thời điểm ghi nhận
     * @return lượt khám được gọi
     */
    LuotChoKham goiTiepTheo(String maPhong, LocalDate ngay, LocalDateTime thoiDiem);
    /**
     * Gọi lại, xác nhận hoặc đánh dấu vắng, có kiểm tra trạng thái hiện tại.
     * @param maPhieuKham mã phiếu khám
     * @param maPhong mã phòng
     * @param ngay ngày cần xử lý
     * @param dich trường nhận nội dung được chọn
     * @param thoiDiem thời điểm ghi nhận
     * @return lượt khám sau khi chuyển trạng thái
     */
    LuotChoKham chuyenTrangThai(String maPhieuKham, String maPhong, LocalDate ngay,
            TrangThaiHangCho dich, LocalDateTime thoiDiem);
}
