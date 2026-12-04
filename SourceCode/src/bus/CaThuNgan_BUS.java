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

    /** Ca đang mở của quầy (null nếu chưa mở — thu ngân sau phải Nhận ca). */
    public static CaThuNgan layCaDangMo(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        return CaThuNgan_DAO.layCaDangMo();
    }

    /** NHẬN CA: mở ca mới (chỉ khi chưa có ca nào đang mở). */
    public static CaThuNgan moCa(SessionContext session) {
        SoThu_BUS.nhanCa(session);
        return CaThuNgan_DAO.layCaDangMo();
    }

    public static BigDecimal doanhThuTrongCa(SessionContext session, CaThuNgan ca) {
        QuyenUtil.kiemTraQuyen(session,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return new BigDecimal(dao.Sql.read("SELECT COALESCE(SUM(soTien),0) FROM DotThanhToan WHERE maCa=? AND maNhanVien=?",
                ca.getMaCa(),ca.getMaNhanVien()).rows().getFirst().getFirst());
    }

    public static BigDecimal phiThuHoTrongCa(SessionContext session, CaThuNgan ca) {
        QuyenUtil.kiemTraQuyen(session,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return BigDecimal.ZERO;
    }

    public static CaThuNgan chotCa(SessionContext session, CaThuNgan ca) {
        throw new IllegalArgumentException("Chọn người nhận bàn giao trên màn hình Chốt ca.");
    }

    /** Lịch sử ca đã chốt (màn Chốt ca). */
    public static List<CaThuNgan> lichSuCa(SessionContext session, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        return CaThuNgan_DAO.layLichSu(gioiHan);
    }

    private CaThuNgan_BUS() { }
}
