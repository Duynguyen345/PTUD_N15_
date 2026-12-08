package bus;

import java.math.BigDecimal;
import java.util.List;
import dao.DichVuDAO;
import entity.*;

/** Kiểm tra dữ liệu và quyền quản lý trước khi lưu dịch vụ. */
public final class DichVuBUS {
    /** Kho dữ liệu dịch vụ. */
    private final DichVuDAO dichVuDAO;
    /** Đối tượng quản lý phiên và kiểm tra quyền truy cập. */
    private final QuanLyPhienDangNhap quanLyPhien;

    /**
     * Gắn các thành phần cần cho nghiệp vụ dịch vụ.
     * @param dichVuDAO kho dữ liệu dịch vụ
     * @param quanLyPhien bộ quản lý phiên và quyền của nhân viên
     */
    public DichVuBUS(DichVuDAO dichVuDAO, QuanLyPhienDangNhap quanLyPhien) {
        this.dichVuDAO = dichVuDAO;
        this.quanLyPhien = quanLyPhien;
    }

    /** @return danh sách dịch vụ */
    public List<DichVu> danhSachDichVu() {
        quanLyPhien.kiemTraQuyenQuanLy();
        return dichVuDAO.danhSachDichVu();
    }

    /**
     * Lưu dịch vụ.
     * @param dichVu dịch vụ
     * @param themMoi tạo bản ghi mới khi đúng
     */
    public void luuDichVu(DichVu dichVu, boolean themMoi) {
        quanLyPhien.kiemTraQuyenQuanLy();
        if (dichVu == null || dichVu.getTenDichVu() == null)
            throw new IllegalArgumentException("Nhập tên dịch vụ.");
        if (!themMoi && (dichVu.getMaDichVu() == null || dichVu.getMaDichVu().isBlank()))
            throw new IllegalArgumentException("Chọn dịch vụ cần cập nhật.");
        dichVu.setTenDichVu(dichVu.getTenDichVu().trim());
        if (dichVu.getTenDichVu().isEmpty() || dichVu.getTenDichVu().length() > 100)
            throw new IllegalArgumentException("Tên dịch vụ cần từ 1 đến 100 ký tự.");
        BigDecimal donGia = dichVu.getDonGiaNiemYet();
        if (donGia == null || donGia.signum() <= 0 || donGia.stripTrailingZeros().scale() > 2
                || donGia.compareTo(new BigDecimal("9999999999999999.99")) > 0)
            throw new IllegalArgumentException(
                    "Đơn giá phải lớn hơn 0, tối đa 2 chữ số thập phân và nằm trong decimal(18,2).");
        if (themMoi)
            dichVu.setTrangThai(TrangThaiDichVu.DANG_PHUC_VU);
        if (dichVu.getTrangThai() == null)
            throw new IllegalArgumentException("Chọn trạng thái dịch vụ.");
        dichVuDAO.luuDichVu(dichVu, themMoi);
    }
}
