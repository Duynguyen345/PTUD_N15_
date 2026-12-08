package bus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import connectDB.ConnectDB;
import dao.BoDem_DAO;
import dao.CaThuNgan_DAO;
import dao.HoaDon_DAO;
import entity.CaThuNgan;
import entity.ChucVu;
import entity.HoaDon;
import entity.SessionContext;
import util.QuyenUtil;

/**
 * Quản lý ca thu ngân (mẫu POS): Mở ca → thu trong ca → CHỐT CA (snapshot + xác nhận)
 * → nhân viên sau Nhận ca. Quy trình bắt buộc để bàn giao tiền đúng nghiệp vụ.
 */
public class CaThuNgan_BUS {

    /**
     * Ca đang mở của quầy (null nếu chưa mở — thu ngân sau phải Nhận ca).
     * @param session phiên đăng nhập của nhân viên
     * @return ca thu ngân
     */
    public static CaThuNgan layCaDangMo(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        return CaThuNgan_DAO.layCaDangMo();
    }

    /**
     * NHẬN CA: mở ca mới (chỉ khi chưa có ca nào đang mở).
     * @param session phiên đăng nhập của nhân viên
     * @return ca thu ngân
     */
    public static CaThuNgan moCa(SessionContext session) {
        SoThu_BUS.nhanCa(session);
        return CaThuNgan_DAO.layCaDangMo();
    }

    /**
     * @param session phiên đăng nhập của nhân viên
     * @param ca ca thu ngân cần xử lý
     * @return doanh thu trong ca
     */
    public static BigDecimal doanhThuTrongCa(SessionContext session, CaThuNgan ca) {
        QuyenUtil.kiemTraQuyen(session,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return new BigDecimal(dao.Sql.read("SELECT COALESCE(SUM(soTien),0) FROM DotThanhToan WHERE maCa=? AND maNhanVien=?",
                ca.getMaCa(),ca.getMaNhanVien()).rows().getFirst().getFirst());
    }

    /**
     * @param session phiên đăng nhập của nhân viên
     * @param ca ca thu ngân cần xử lý
     * @return phí thu hộ trong ca
     */
    public static BigDecimal phiThuHoTrongCa(SessionContext session, CaThuNgan ca) {
        QuyenUtil.kiemTraQuyen(session,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return BigDecimal.ZERO;
    }

    /**
     * Đối chiếu các khoản thu và ghi nhận kết thúc ca thu ngân.
     * @param session phiên đăng nhập của nhân viên
     * @param ca ca thu ngân cần xử lý
     * @return ca thu ngân
     */
    public static CaThuNgan chotCa(SessionContext session, CaThuNgan ca) {
        throw new IllegalArgumentException("Chọn người nhận bàn giao trên màn hình Chốt ca.");
    }

    /**
     * Lịch sử ca đã chốt (màn Chốt ca).
     * @param session phiên đăng nhập của nhân viên
     * @param gioiHan số kết quả tối đa
     * @return danh sách ca thu ngân
     */
    public static List<CaThuNgan> lichSuCa(SessionContext session, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        return CaThuNgan_DAO.layLichSu(gioiHan);
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private CaThuNgan_BUS() { }
}
