package dao;

import java.time.LocalDate;
import java.util.*;
import entity.*;
import util.BoBamMatKhau;

/** Trạng thái dùng chung giữa các luồng trong một phiên DEMO. */
final class DuLieuMauDungChung {
    /** Danh sách nhân viên. */
    final Map<String, NhanVien> danhSachNhanVien = new LinkedHashMap<>();
    /** Danh sách tài khoản. */
    final Map<String, TaiKhoan> danhSachTaiKhoan = new LinkedHashMap<>();
    /** Danh sách dịch vụ. */
    final Map<String, DichVu> danhSachDichVu = new LinkedHashMap<>();
    /** Danh sách hàng hóa. */
    final Map<String, HangHoa> danhSachHangHoa = new LinkedHashMap<>();
    /** Nhân viên đã tham chiếu. */
    final Set<String> nhanVienDaThamChieu = new HashSet<>();
    /** Bộ đếm dịch vụ. */
    int boDemDichVu;
    /** Bộ đếm cấp mã riêng theo loại đối tượng. */
    final Map<String, Integer> cacBoDem = new HashMap<>();
    /** Danh sách lượt khám. */
    final List<BoDuLieuMau.LuotKhamMau> danhSachLuotKham;

    /**
     * Khởi tạo dữ liệu mẫu dùng chung.
     * @param boBamMatKhau bộ băm mật khẩu
     */
    DuLieuMauDungChung(BoBamMatKhau boBamMatKhau) {
        BoDuLieuMau boDuLieu = new BoDuLieuMau(LocalDate.now());
        String bamMatKhau = boBamMatKhau.bamMatKhau("123456".toCharArray());
        for (NhanVien nhanVien : boDuLieu.danhSachNhanVien()) {
            danhSachNhanVien.put(nhanVien.getMaNhanVien(), nhanVien);
            ghiNhanMaTheoNgay(nhanVien.getMaNhanVien());
        }
        for (BoDuLieuMau.TaiKhoanMau duLieuKhoiTao : boDuLieu.danhSachTaiKhoan()) {
            String maTaiKhoan = taoMaTaiKhoan(LocalDate.of(2026, 1, 1));
            danhSachTaiKhoan.put(maTaiKhoan, new TaiKhoan(maTaiKhoan, bamMatKhau, duLieuKhoiTao.trangThai(),
                    duLieuKhoiTao.maNhanVien()));
        }
        for (DichVu dichVu : boDuLieu.danhSachDichVu()) {
            danhSachDichVu.put(dichVu.getMaDichVu(), dichVu);
            boDemDichVu = Math.max(boDemDichVu, Integer.parseInt(dichVu.getMaDichVu().substring(2)));
        }
        for (HangHoa hangHoa : boDuLieu.danhSachHangHoa()) {
            danhSachHangHoa.put(hangHoa.ma(), hangHoa);
            ghiNhanMaTheoNgay(hangHoa.ma());
        }
        danhSachLuotKham = boDuLieu.danhSachLuotKham();
        danhSachLuotKham.forEach(luotKham -> nhanVienDaThamChieu.add(luotKham.maNhanVien()));
    }

    /**
     * Ghi nhận số đã cấp để bộ đếm trong bộ nhớ tiếp tục đúng ngày.
     * @param ma mã định danh cần xử lý
     */
    void ghiNhanMaTheoNgay(String ma) {
        cacBoDem.merge(ma.substring(0, 8), Integer.parseInt(ma.substring(8)), Math::max);
    }

    /**
     * Tạo mã theo ngày.
     * @param loai loại
     * @param ngay ngày cần xử lý
     * @param daTonTai đã tồn tại
     * @return mã tiếp theo trong ngày cho tiền tố được yêu cầu
     */
    String taoMaTheoNgay(String loai, LocalDate ngay, java.util.function.Predicate<String> daTonTai) {
        String tienTo = loai + ngay.format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd"));
        int soThuTu = cacBoDem.getOrDefault(tienTo, 0);
        String ma;
        do {
            if (++soThuTu > 9999)
                throw new IllegalArgumentException("Đã hết dải mã " + tienTo + ".");
            ma = tienTo + String.format("%04d", soThuTu);
        } while (daTonTai.test(ma));
        cacBoDem.put(tienTo, soThuTu);
        return ma;
    }

    /**
     * Tạo bản sao để thao tác sau đó độc lập với dữ liệu ban đầu.
     * @param n nhân viên
     * @return nhân viên
     */
    NhanVien saoChep(NhanVien n) {
        return new NhanVien(n.getMaNhanVien(), n.getHoTen(), n.getSoDienThoai(), n.getNgaySinh(),
                n.getGioiTinh(), n.getCccd(), n.getChucVu(), n.isConLamViec());
    }

    /**
     * Tạo bản sao để thao tác sau đó độc lập với dữ liệu ban đầu.
     * @param t tài khoản
     * @return tài khoản
     */
    TaiKhoan saoChep(TaiKhoan t) {
        return new TaiKhoan(t.getMaTaiKhoan(), t.getMatKhau(), t.getTrangThai(), t.getMaNhanVien());
    }

    /**
     * Tạo bản sao để thao tác sau đó độc lập với dữ liệu ban đầu.
     * @param d dịch vụ
     * @return dịch vụ
     */
    DichVu saoChep(DichVu d) {
        return new DichVu(d.getMaDichVu(), d.getTenDichVu(), d.getDonGiaNiemYet(), d.getTrangThai());
    }


    /**
     * Tạo mã tài khoản.
     * @param ngay ngày cần xử lý
     * @return mã tài khoản vừa được cấp
     */
    String taoMaTaiKhoan(LocalDate ngay) {
        return taoMaTheoNgay("TK", ngay, danhSachTaiKhoan::containsKey);
    }
}
