package bus;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import dao.TaiKhoanDAO;
import entity.*;
import util.BoBamMatKhau;

/** Cấp mã tài khoản cho nhân viên và quản lý trạng thái đăng nhập. */
public final class TaiKhoanBUS {
    /** Kho dữ liệu tài khoản. */
    private final TaiKhoanDAO taiKhoanDAO;
    /** Đối tượng quản lý phiên và kiểm tra quyền truy cập. */
    private final QuanLyPhienDangNhap quanLyPhien;
    /** Bộ băm mật khẩu. */
    private final BoBamMatKhau boBamMatKhau;

    /**
     * Gắn các thành phần cần cho nghiệp vụ tài khoản.
     * @param taiKhoanDAO kho dữ liệu tài khoản
     * @param quanLyPhien bộ quản lý phiên và quyền của nhân viên
     * @param boBamMatKhau bộ băm mật khẩu
     */
    public TaiKhoanBUS(TaiKhoanDAO taiKhoanDAO, QuanLyPhienDangNhap quanLyPhien, BoBamMatKhau boBamMatKhau) {
        this.taiKhoanDAO = taiKhoanDAO;
        this.quanLyPhien = quanLyPhien;
        this.boBamMatKhau = boBamMatKhau;
    }

    /**
     * Tìm nhân viên chưa có tài khoản.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách nhân viên
     */
    public List<NhanVien> timNhanVienChuaCoTaiKhoan(String tuKhoa) {
        quanLyPhien.kiemTraQuyenQuanLy();
        if (tuKhoa == null || tuKhoa.isBlank())
            return List.of();
        String tuCanTim = tuKhoa.trim().toLowerCase(Locale.ROOT);
        var daCoTaiKhoan = taiKhoanDAO.danhSachTaiKhoan().stream()
                .map(TaiKhoan::getMaNhanVien).collect(Collectors.toSet());
        return taiKhoanDAO.danhSachNhanVien().stream()
                .filter(NhanVien::isConLamViec)
                .filter(n -> !daCoTaiKhoan.contains(n.getMaNhanVien()))
                .filter(n -> n.getMaNhanVien().toLowerCase(Locale.ROOT).contains(tuCanTim)
                        || n.getHoTen().toLowerCase(Locale.ROOT).contains(tuCanTim))
                .toList();
    }

    /** @return danh sách tài khoản */
    public List<TaiKhoan> danhSachTaiKhoan() {
        quanLyPhien.kiemTraQuyenQuanLy();
        return taiKhoanDAO.danhSachTaiKhoan();
    }

    /**
     * Tạo tài khoản.
     * @param maNhanVien mã nhân viên
     * @param matKhau mật khẩu
     * @return mã tài khoản vừa cấp
     */
    public String taoTaiKhoan(String maNhanVien, char[] matKhau) {
        try {
            quanLyPhien.kiemTraQuyenQuanLy();
            if (matKhau == null || matKhau.length < 6 || matKhau.length > 128)
                throw new IllegalArgumentException("Mật khẩu cần từ 6 đến 128 ký tự.");
            if (taiKhoanDAO.danhSachNhanVien().stream()
                    .noneMatch(n -> n.getMaNhanVien().equals(maNhanVien) && n.isConLamViec()))
                throw new IllegalArgumentException("Chọn nhân viên đang làm việc.");
            return taiKhoanDAO.taoTaiKhoan(maNhanVien, boBamMatKhau.bamMatKhau(matKhau));
        } finally {
            if (matKhau != null)
                Arrays.fill(matKhau, '\0');
        }
    }

    /**
     * Đổi trạng thái tài khoản.
     * @param taiKhoan tài khoản
     */
    public void doiTrangThaiTaiKhoan(TaiKhoan taiKhoan) {
        quanLyPhien.kiemTraQuyenQuanLy();
        if (taiKhoan == null || taiKhoan.getMaTaiKhoan() == null)
            throw new IllegalArgumentException("Chọn tài khoản cần đổi trạng thái.");
        TaiKhoan moiNhat = taiKhoanDAO.timTaiKhoan(taiKhoan.getMaTaiKhoan());
        if (moiNhat == null)
            throw new IllegalArgumentException("Tài khoản không còn tồn tại.");
        if (moiNhat.getMaNhanVien().equals(quanLyPhien.phienHienTai().getMaNhanVien()))
            throw new IllegalArgumentException("Không thể khóa tài khoản đang sử dụng.");
        taiKhoanDAO.capNhatTrangThaiTaiKhoan(moiNhat.getMaTaiKhoan(),
                moiNhat.getTrangThai() == TrangThaiTaiKhoan.HOAT_DONG ? TrangThaiTaiKhoan.BI_KHOA
                        : TrangThaiTaiKhoan.HOAT_DONG);
    }
}
