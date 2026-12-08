package dao;

import java.time.LocalDate;
import java.util.*;
import entity.*;

/** Cung cấp dữ liệu hàng hóa d trong bộ nhớ cho kiểm thử. */
public final class HangHoaDuLieuMauDAO extends HangHoaDAO {
    /** Các bản ghi của bộ dữ liệu đang dùng. */
    private final DuLieuMauDungChung duLieu;

    /**
     * Khởi tạo kho dữ liệu mẫu cho nghiệp vụ hàng hóa.
     * @param duLieu nội dung cần đọc hoặc ghi
     */
    HangHoaDuLieuMauDAO(DuLieuMauDungChung duLieu) {
        super(() -> { throw new java.sql.SQLException("DEMO không sử dụng JDBC."); });
        this.duLieu = duLieu;
    }

    /** @return danh sách hàng hóa */
    @Override
    public List<HangHoa> danhSachHangHoa() {
        synchronized (duLieu) {
            return List.copyOf(duLieu.danhSachHangHoa.values());
        }
    }

    /**
     * Lưu hàng hóa.
     * @param hangHoa hàng hóa
     * @param themMoi tạo bản ghi mới khi đúng
     */
    @Override
    public void luuHangHoa(HangHoa hangHoa, boolean themMoi) {
        synchronized (duLieu) {
            if (duLieu.danhSachHangHoa.values().stream().anyMatch(
                    h -> h.ten().equalsIgnoreCase(hangHoa.ten()) && (themMoi || !h.ma().equals(hangHoa.ma()))))
                throw new IllegalArgumentException("Tên hàng đã tồn tại.");
            String ma = themMoi ? duLieu.taoMaTheoNgay("HH", LocalDate.now(), duLieu.danhSachHangHoa::containsKey)
                    : hangHoa.ma();
            if (!themMoi && !duLieu.danhSachHangHoa.containsKey(ma))
                throw new IllegalArgumentException("Hàng hóa không tồn tại.");
            duLieu.danhSachHangHoa.put(ma,
                    new HangHoa(ma, hangHoa.ten(), hangHoa.donVi(), hangHoa.ton(), hangHoa.toiThieu()));
        }
    }
}
