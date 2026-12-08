package bus;

import java.util.List;
import dao.DieuPhoiDAO;
import entity.*;

/** Tra cứu hồ sơ chỉ đọc; luôn kiểm tra quyền trước khi truy xuất dữ liệu. */
public final class TraCuuHoSoBUS {
    /** Kho dữ liệu điều phối. */
    private final DieuPhoiDAO dieuPhoiDAO;
    /** Đối tượng quản lý phiên và kiểm tra quyền truy cập. */
    private final QuanLyPhienDangNhap quanLyPhien;

    /**
     * Nhận kho dữ liệu và phiên đăng nhập do composition root cung cấp.
     * @param dieuPhoiDAO kho dữ liệu hàng chờ
     * @param quanLyPhien bộ quản lý phiên và quyền của nhân viên
     */
    public TraCuuHoSoBUS(DieuPhoiDAO dieuPhoiDAO, QuanLyPhienDangNhap quanLyPhien) {
        this.dieuPhoiDAO = dieuPhoiDAO;
        this.quanLyPhien = quanLyPhien;
    }

    /**
     * Tìm chuỗi con theo mã, tên không dấu hoặc SĐT; không tự tải tất cả hồ sơ.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách bệnh nhân
     */
    public List<BenhNhan> timBenhNhan(String tuKhoa) {
        quanLyPhien.kiemTraQuyen(Quyen.TRA_CUU_HO_SO);
        if (tuKhoa == null || tuKhoa.isBlank())
            throw new IllegalArgumentException("Nhập mã bệnh nhân, họ tên hoặc số điện thoại để tìm.");
        if (tuKhoa.trim().length() > 100)
            throw new IllegalArgumentException("Từ khóa tối đa 100 ký tự.");
        return dieuPhoiDAO.timBenhNhan(tuKhoa.trim());
    }

    /**
     * Trả lịch sử đúng bệnh nhân đã chọn, quyền được kiểm tra ở mỗi lần đọc.
     * @param maBenhNhan mã bệnh nhân
     * @return danh sách lịch sử khám
     */
    public List<LichSuKham> layLichSuKham(String maBenhNhan) {
        quanLyPhien.kiemTraQuyen(Quyen.TRA_CUU_HO_SO);
        if (maBenhNhan == null || !maBenhNhan.matches("BN[0-9]{10}"))
            throw new IllegalArgumentException("Mã bệnh nhân phải có dạng BNyyMMddNNNN.");
        return dieuPhoiDAO.layLichSuKham(maBenhNhan);
    }
}
