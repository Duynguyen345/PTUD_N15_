package dao;

import java.time.LocalDate;
import java.util.*;
import entity.*;

/** Cung cấp dữ liệu tài khoản d trong bộ nhớ cho kiểm thử. */
public final class TaiKhoanDuLieuMauDAO extends TaiKhoanDAO {
    /** Các bản ghi của bộ dữ liệu đang dùng. */
    private final DuLieuMauDungChung duLieu;

    /**
     * Khởi tạo kho dữ liệu mẫu cho nghiệp vụ tài khoản.
     * @param duLieu nội dung cần đọc hoặc ghi
     */
    TaiKhoanDuLieuMauDAO(DuLieuMauDungChung duLieu) {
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

    /** @return danh sách tài khoản */
    @Override
    public List<TaiKhoan> danhSachTaiKhoan() {
        synchronized (duLieu) {
            return duLieu.danhSachTaiKhoan.values().stream().map(duLieu::saoChep).toList();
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

    /**
     * Tạo tài khoản.
     * @param maNhanVien mã nhân viên
     * @param matKhauDaBam mật khẩu đã băm
     * @return mã tài khoản vừa cấp
     */
    @Override
    public String taoTaiKhoan(String maNhanVien, String matKhauDaBam) {
        synchronized (duLieu) {
            if (duLieu.danhSachTaiKhoan.values().stream().anyMatch(t -> t.getMaNhanVien().equals(maNhanVien)))
                throw new IllegalArgumentException("Nhân viên đã có tài khoản.");
            if (!duLieu.danhSachNhanVien.containsKey(maNhanVien) || !duLieu.danhSachNhanVien.get(maNhanVien).isConLamViec())
                throw new IllegalArgumentException("Nhân viên không còn làm việc.");
            String ma = duLieu.taoMaTaiKhoan(LocalDate.now());
            duLieu.danhSachTaiKhoan.put(ma, new TaiKhoan(ma, matKhauDaBam, TrangThaiTaiKhoan.HOAT_DONG, maNhanVien));
            return ma;
        }
    }

    /**
     * Cập nhật trạng thái tài khoản.
     * @param maTaiKhoan mã tài khoản
     * @param trangThai trạng thái nghiệp vụ
     */
    @Override
    public void capNhatTrangThaiTaiKhoan(String maTaiKhoan, TrangThaiTaiKhoan trangThai) {
        synchronized (duLieu) {
            TaiKhoan taiKhoan = duLieu.danhSachTaiKhoan.get(maTaiKhoan);
            if (taiKhoan == null)
                throw new IllegalArgumentException("Tài khoản không tồn tại.");
            taiKhoan.setTrangThai(trangThai);
        }
    }
}
