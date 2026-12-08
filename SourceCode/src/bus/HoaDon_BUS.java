package bus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import connectDB.ConnectDB;
import dao.BoDem_DAO;
import dao.BenhNhan_DAO;
import dao.ChiDinhDichVu_DAO;
import dao.ChiTietHoaDon_DAO;
import dao.DichVu_DAO;
import dao.HoaDon_DAO;
import dao.PhieuKham_DAO;
import entity.BenhNhan;
import entity.NhanVien;
import entity.ChiDinhDichVu;
import entity.ChiTietHoaDon;
import entity.ChucVu;
import entity.DichVu;
import entity.HoaDon;
import entity.PhieuKham;
import entity.SessionContext;
import entity.TrangThaiPhieuKham;
import util.MaThongBao;
import util.QuyenUtil;
import util.ValidateUtil;

/** Lập hóa đơn phí khám và thanh toán dịch vụ cho từng lượt khám. */
public class HoaDon_BUS {

    /** Mã dịch vụ phí khám. */
    public static final String MA_DICH_VU_PHI_KHAM = "DV0001";

    /**
     * API nhận mã dành cho nơi chưa có đối tượng bệnh nhân.
     * @param session phiên đăng nhập của nhân viên
     * @param maBenhNhan mã bệnh nhân
     * @param hinhThucThanhToan hình thức thanh toán
     * @param tienKhachDua số tiền khách đã đưa
     * @return hóa đơn
     */
    public static HoaDon thuPhiKham(SessionContext session, String maBenhNhan, String hinhThucThanhToan,
            String tienKhachDua) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        String ma = ValidateUtil.khongRong(maBenhNhan, MaThongBao.VL05);
        BenhNhan benhNhan = BenhNhan_DAO.layBenhNhanTheoMa(ma);
        if (benhNhan == null) {
            throw new IllegalArgumentException(MaThongBao.TB05);
        }
        return thuPhiKham(session, benhNhan, hinhThucThanhToan, tienKhachDua);
    }

    /**
     * Thu phí bằng đối tượng đã chọn; trả hóa đơn đủ thông tin để xem/in ngay.
     * @param session phiên đăng nhập của nhân viên
     * @param benhNhan bệnh nhân nộp phí khám
     * @param hinhThucThanhToan hình thức thanh toán
     * @param tienKhachDua số tiền khách đã đưa
     * @return hóa đơn
     */
    public static HoaDon thuPhiKham(SessionContext session, BenhNhan benhNhan, String hinhThucThanhToan,
            String tienKhachDua) {
        throw new IllegalStateException("Chỉ thu sau khi nha sĩ hoàn tất khám.");

    }

    /**
     * Lấy hóa đơn phí chưa dùng.
     * @param session phiên đăng nhập của nhân viên
     * @param maBenhNhan mã bệnh nhân
     * @return hóa đơn
     */
    public static HoaDon layHoaDonPhiChuaDung(SessionContext session, String maBenhNhan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        return HoaDon_DAO.layHoaDonPhiChuaDungTheoBN(maBenhNhan);
    }

    /**
     * Lấy chỉ định chờ thanh toán.
     * @param session phiên đăng nhập của nhân viên
     * @param maPhieuKham mã phiếu khám
     * @return danh sách chỉ định dịch vụ
     */
    public static List<ChiDinhDichVu> layChiDinhChoThanhToan(SessionContext session, String maPhieuKham) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        return ChiDinhDichVu_DAO.layTheoPhieu(maPhieuKham).stream()
                .filter(cd -> cd.getDonGia() != null && cd.getDonGia().signum() > 0)
                .toList();
    }

    /**
     * Lấy chi tiết hóa đơn.
     * @param session phiên đăng nhập của nhân viên
     * @param maHoaDon mã hóa đơn
     * @return danh sách chi tiết hóa đơn
     */
    public static List<ChiTietHoaDon> layChiTietHoaDon(SessionContext session, String maHoaDon) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        HoaDon hd = HoaDon_DAO.layHoaDonTheoMa(maHoaDon);
        if (hd == null || !hd.isDaThanhToan()) {
            throw new IllegalArgumentException(MaThongBao.TB17);
        }
        return hd.getChiTiets();
    }

    /**
     * LT-06 — Thanh toan dich vu cuoi luot: hoa don gom tat ca dich vu da chi dinh cua phieu HOAN_TAT.
     * @param session phiên đăng nhập của nhân viên
     * @param maPhieuKham mã phiếu khám
     * @param hinhThucThanhToan hình thức thanh toán
     * @param tienKhachDua số tiền khách đưa để thanh toán dịch vụ
     * @return hóa đơn
     */
    public static HoaDon thanhToanDichVu(SessionContext session, String maPhieuKham,
            String hinhThucThanhToan, String tienKhachDua) {
        throw new IllegalStateException("Ghi đợt thu trên hóa đơn đã phát hành.");

    }

    /**
     * Xác định nhân viên đứng tên thu tiền từ phiên đăng nhập.
     * @param session phiên đăng nhập của nhân viên
     * @return nhân viên
     */
    private static NhanVien nhanVienThu(SessionContext session) {
        NhanVien nhanVien = new NhanVien(session.getMaNhanVien());
        nhanVien.setHoTen(session.getHoTen());
        return nhanVien;
    }

    /**
     * Hoàn tác các thay đổi chưa xác nhận trên kết nối.
     * @param con kết nối JDBC đang dùng
     */
    private static void rollback(Connection con) {
        try {
            con.rollback();
            con.setAutoCommit(true);
        } catch (SQLException ignored) {
        }
    }

    /**
     * Cấp mã cho hóa đơn chuẩn bị lập.
     * @param con kết nối JDBC đang dùng
     * @return mã hóa đơn mới
     */
    private static String maHoaDonMoi(Connection con) throws SQLException {
        String maHD;
        do {
            maHD = BoDem_DAO.layMaMoi(con, "HD", LocalDateTime.now().toLocalDate());
        } while (HoaDon_DAO.tonTaiMa(con, maHD));
        return maHD;
    }

    /**
     * (Chốt ca thu ngân) Bảng kê hóa đơn đã thu trong ngày — lễ tân kiêm thu ngân kiểm kê.
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách hóa đơn
     */
    public static java.util.List<HoaDon> layHoaDonDaThuHomNay(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        return HoaDon_DAO.layHoaDonDaThuHomNay(java.time.LocalDate.now());
    }

    /**
     * Lấy hóa đơn trong ca.
     * @param session phiên đăng nhập của nhân viên
     * @param ca ca thu ngân
     * @return danh sách hóa đơn
     */
    public static java.util.List<HoaDon> layHoaDonTrongCa(SessionContext session,
            entity.CaThuNgan ca) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        if (ca == null || ca.getThoiGianMo() == null)
            return java.util.List.of();
        return HoaDon_DAO.layHoaDonTrongKhoang(ca.getThoiGianMo(),
                ca.getThoiGianChot() == null ? LocalDateTime.now() : ca.getThoiGianChot());
    }

    /**
     * (Chốt ca — đúng nghiệp vụ thu ngân) DOANH THU CA = tiền thu ở DỊCH VỤ cuối lượt
     * (hóa đơn gắn phiếu khám). Phí khám đầu vào là tiền thu hộ, KHÔNG tính vào doanh thu ca.
     * @param session phiên đăng nhập của nhân viên
     * @return doanh thu ca hôm nay
     */
    public static java.math.BigDecimal doanhThuCaHomNay(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        java.math.BigDecimal ca = java.math.BigDecimal.ZERO;
        for (HoaDon hd : layHoaDonDaThuHomNay(session)) {
            if (hd.getMaPhieuKham() != null && hd.getTongTien() != null) {
                ca = ca.add(hd.getTongTien());
            }
        }
        return ca;
    }

    /**
     * (Chốt ca) Phí khám đầu vào đã thu hộ trong ngày — liệt kê, không tính vào doanh thu ca.
     * @param session phiên đăng nhập của nhân viên
     * @return phí thu hộ hôm nay
     */
    public static java.math.BigDecimal phiThuHoHomNay(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        java.math.BigDecimal ho = java.math.BigDecimal.ZERO;
        for (HoaDon hd : layHoaDonDaThuHomNay(session)) {
            if (hd.getMaPhieuKham() == null && hd.getTongTien() != null) {
                ho = ho.add(hd.getTongTien());
            }
        }
        return ho;
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private HoaDon_BUS() {
    }
}
