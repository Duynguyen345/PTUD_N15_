package bus;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import connectDB.ConnectDB;
import dao.BoDem_DAO;
import dao.HoSoBenhAn_DAO;
import entity.HoSoBenhAn;
import entity.SessionContext;

/** Tra cứu và khởi tạo hồ sơ bệnh án theo bệnh nhân. */
public class HoSoBenhAn_BUS {

    /**
     * Tra hồ sơ bệnh án hiện có theo mã bệnh nhân.
     * @param session phiên đăng nhập của nhân viên
     * @param maBenhNhan mã bệnh nhân
     * @return hồ sơ bệnh án
     */
    public static HoSoBenhAn layTheoBenhNhan(SessionContext session, String maBenhNhan) {
        util.QuyenUtil.kiemTraQuyen(session, entity.ChucVu.BAC_SI);
        KhamBenh_BUS.kiemTraBenhNhan(session,maBenhNhan);
        return HoSoBenhAn_DAO.layTheoBenhNhan(maBenhNhan);
    }

    /**
     * Trả mã hồ sơ hiện có hoặc tạo hồ sơ HSyyMMddNNNN cho bệnh nhân trong cùng giao dịch.
     * @param con kết nối JDBC đang dùng
     * @param maBenhNhan mã bệnh nhân
     * @param tienSuBenhLy tiền sử bệnh lý
     * @return mã hồ sơ bệnh án của bệnh nhân
     */
    public static String taoHoSoNeuChuaCo(Connection con, String maBenhNhan, String tienSuBenhLy) throws SQLException {
        HoSoBenhAn hs = HoSoBenhAn_DAO.layTheoBenhNhan(con, maBenhNhan);
        if (hs != null) {
            return hs.getMaHoSo();
        }
        String maHS;
        do {
            maHS = BoDem_DAO.layMaMoi(con, "HS", LocalDate.now());
        } while (HoSoBenhAn_DAO.tonTaiMa(con, maHS));
        HoSoBenhAn moi = new HoSoBenhAn(maHS, tienSuBenhLy == null || tienSuBenhLy.isBlank() ? null : tienSuBenhLy,
                null, maBenhNhan);
        HoSoBenhAn_DAO.themHoSo(con, moi);
        return maHS;
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private HoSoBenhAn_BUS() {
    }
}
