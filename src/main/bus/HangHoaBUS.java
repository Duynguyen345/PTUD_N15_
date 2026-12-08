package bus;

import java.util.List;
import dao.HangHoaDAO;
import entity.*;

/** Quản lý danh mục hàng hóa và kiểm tra các mức tồn kho. */
public final class HangHoaBUS {
    /** Kho dữ liệu hàng hóa. */
    private final HangHoaDAO hangHoaDAO;
    /** Đối tượng quản lý phiên và kiểm tra quyền truy cập. */
    private final QuanLyPhienDangNhap quanLyPhien;

    /**
     * Gắn các thành phần cần cho nghiệp vụ hàng hóa.
     * @param hangHoaDAO kho dữ liệu hàng hóa
     * @param quanLyPhien bộ quản lý phiên và quyền của nhân viên
     */
    public HangHoaBUS(HangHoaDAO hangHoaDAO, QuanLyPhienDangNhap quanLyPhien) {
        this.hangHoaDAO = hangHoaDAO;
        this.quanLyPhien = quanLyPhien;
    }

    /** @return danh sách hàng hóa */
    public List<HangHoa> danhSachHangHoa() {
        quanLyPhien.kiemTraQuyenQuanLy();
        return hangHoaDAO.danhSachHangHoa();
    }

    /**
     * Lưu hàng hóa.
     * @param hangHoa hàng hóa
     * @param themMoi tạo bản ghi mới khi đúng
     */
    public void luuHangHoa(HangHoa hangHoa, boolean themMoi) {
        quanLyPhien.kiemTraQuyenQuanLy();
        if (hangHoa == null || hangHoa.ten() == null || hangHoa.donVi() == null)
            throw new IllegalArgumentException("Nhập tên hàng và đơn vị tính.");
        if (!themMoi && (hangHoa.ma() == null || hangHoa.ma().isBlank()))
            throw new IllegalArgumentException("Chọn hàng hóa cần cập nhật.");
        if (hangHoa.ten().isBlank() || hangHoa.ten().trim().length() > 100 || hangHoa.donVi().isBlank()
                || hangHoa.donVi().trim().length() > 30)
            throw new IllegalArgumentException(
                    "Tên hàng tối đa 100 và đơn vị tối đa 30 ký tự, không để trống.");
        if (hangHoa.ton() < 0 || hangHoa.toiThieu() < 0)
            throw new IllegalArgumentException("Tồn kho và ngưỡng tối thiểu phải là số nguyên không âm.");
        hangHoaDAO.luuHangHoa(new HangHoa(hangHoa.ma(), hangHoa.ten().trim(), hangHoa.donVi().trim(),
                hangHoa.ton(), hangHoa.toiThieu()), themMoi);
    }
}
