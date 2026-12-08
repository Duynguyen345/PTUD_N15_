package dao;

import java.util.*;
import entity.*;

/** Cung cấp dữ liệu đăng nhập d trong bộ nhớ cho kiểm thử. */
public final class DangNhapDuLieuMauDAO extends DangNhapDAO {
    /** Các bản ghi của bộ dữ liệu đang dùng. */
    private final DuLieuMauDungChung duLieu;

    /**
     * Khởi tạo kho dữ liệu mẫu cho nghiệp vụ đăng nhập.
     * @param duLieu nội dung cần đọc hoặc ghi
     */
    DangNhapDuLieuMauDAO(DuLieuMauDungChung duLieu) {
        super(() -> { throw new java.sql.SQLException("DEMO không sử dụng JDBC."); });
        this.duLieu = duLieu;
    }

    /** Kiểm tra kết nối. */
    @Override
    public void kiemTraKetNoi() {
        synchronized (duLieu) {
        }
    }

    /**
     * @param maNhanVien mã nhân viên
     * @return nhân viên
     */
    @Override
    public NhanVien timNhanVien(String maNhanVien) {
        synchronized (duLieu) {
            NhanVien nhanVien = duLieu.danhSachNhanVien.get(maNhanVien);
            return nhanVien == null ? null : duLieu.saoChep(nhanVien);
        }
    }

    /**
     * @param maTaiKhoan mã tài khoản
     * @return tài khoản
     */
    @Override
    public TaiKhoan timTaiKhoan(String maTaiKhoan) {
        synchronized (duLieu) {
            return duLieu.danhSachTaiKhoan.values().stream().filter(t -> t.getMaTaiKhoan().equalsIgnoreCase(maTaiKhoan))
                    .findFirst().map(duLieu::saoChep).orElse(null);
        }
    }
}
