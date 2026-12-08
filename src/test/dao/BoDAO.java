package dao;

import connect.NguonKetNoi;
import util.BoBamMatKhau;

/**
 * Chỉ khởi tạo các DAO theo luồng, không thực hiện truy vấn hay nghiệp vụ.
 * @param dangNhap đăng nhập
 * @param nhanVien nhân viên
 * @param taiKhoan tài khoản
 * @param dichVu dịch vụ
 * @param hangHoa hàng hóa
 * @param baoCao báo cáo
 */
public record BoDAO(DangNhapDAO dangNhap, NhanVienDAO nhanVien, TaiKhoanDAO taiKhoan, DichVuDAO dichVu, HangHoaDAO hangHoa, BaoCaoDAO baoCao) {
    /**
     * Tạo bộ kho dữ liệu sử dụng kết nối JDBC được cấp.
     * @param nguonKetNoi nguồn cấp kết nối JDBC
     * @return bộ kho dữ liệu
     */
    public static BoDAO jdbc(NguonKetNoi nguonKetNoi) {
        return new BoDAO(new DangNhapDAO(nguonKetNoi), new NhanVienDAO(nguonKetNoi), new TaiKhoanDAO(nguonKetNoi),
                new DichVuDAO(nguonKetNoi), new HangHoaDAO(nguonKetNoi), new BaoCaoDAO(nguonKetNoi));
    }

    /**
     * Tạo bộ kho trong bộ nhớ dùng dữ liệu kiểm thử.
     * @param boBamMatKhau bộ băm mật khẩu
     * @return bộ kho dữ liệu
     */
    public static BoDAO duLieuMau(BoBamMatKhau boBamMatKhau) {
        DuLieuMauDungChung duLieu = new DuLieuMauDungChung(boBamMatKhau);
        return new BoDAO(new DangNhapDuLieuMauDAO(duLieu), new NhanVienDuLieuMauDAO(duLieu), new TaiKhoanDuLieuMauDAO(duLieu),
                new DichVuDuLieuMauDAO(duLieu), new HangHoaDuLieuMauDAO(duLieu), new BaoCaoDuLieuMauDAO(duLieu));
    }
}
