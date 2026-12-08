package dao;

import java.time.LocalDate;
import java.util.*;
import entity.*;

/** Cung cấp dữ liệu nhân viên d trong bộ nhớ cho kiểm thử. */
public final class NhanVienDuLieuMauDAO extends NhanVienDAO {
    /** Các bản ghi của bộ dữ liệu đang dùng. */
    private final DuLieuMauDungChung duLieu;

    /**
     * Khởi tạo kho dữ liệu mẫu cho nghiệp vụ nhân viên.
     * @param duLieu nội dung cần đọc hoặc ghi
     */
    NhanVienDuLieuMauDAO(DuLieuMauDungChung duLieu) {
        super(() -> { throw new java.sql.SQLException("DEMO không sử dụng JDBC."); });
        this.duLieu = duLieu;
    }

    /** @return danh sách nhân viên */
    @Override
    public List<NhanVien> danhSachNhanVien() {
        synchronized (duLieu) {
            return duLieu.danhSachNhanVien.values().stream().map(duLieu::saoChep).toList();
        }
    }

    /**
     * Lưu nhân viên.
     * @param nhanVien nhân viên
     * @param themMoi tạo bản ghi mới khi đúng
     */
    @Override
    public void luuNhanVien(NhanVien nhanVien, boolean themMoi) {
        synchronized (duLieu) {
            NhanVien giaTri = duLieu.saoChep(nhanVien);
            if (themMoi)
                giaTri.setMaNhanVien(duLieu.taoMaTheoNgay("NV", LocalDate.now(), duLieu.danhSachNhanVien::containsKey));
            else if (!duLieu.danhSachNhanVien.containsKey(giaTri.getMaNhanVien()))
                throw new IllegalArgumentException("Nhân viên không tồn tại.");
            duLieu.danhSachNhanVien.put(giaTri.getMaNhanVien(), giaTri);
        }
    }

    /**
     * Xóa nhân viên.
     * @param ma mã định danh cần tra cứu
     */
    @Override
    public void xoaNhanVien(String ma) {
        synchronized (duLieu) {
            if (duLieu.danhSachTaiKhoan.values().stream().anyMatch(t -> t.getMaNhanVien().equals(ma))
                    || duLieu.nhanVienDaThamChieu.contains(ma))
                throw new IllegalArgumentException("Nhân viên đang có tài khoản hoặc phiếu khám, không thể xóa.");
            if (duLieu.danhSachNhanVien.remove(ma) == null)
                throw new IllegalArgumentException("Nhân viên không tồn tại.");
        }
    }
}
