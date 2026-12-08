package bus;

import java.time.LocalDate;
import java.util.ArrayList;
import dao.PhieuKham_DAO;
import dao.PhongKham_DAO;
import entity.ChucVu;
import entity.PhongKham;
import entity.Quyen;
import entity.SessionContext;
import entity.TrangThaiPhieuKham;
import util.MaThongBao;
import util.QuyenUtil;

/** Tra cứu phòng khám và cập nhật trạng thái nhận bệnh. */
public class PhongKham_BUS {

    /**
     * Giữ nguyên: lễ tân dùng để chọn phòng khi lập phiếu.
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách phòng khám
     */
    public static ArrayList<PhongKham> danhSachPhongDangNhanBenh(SessionContext session) {
        return PhongKham_DAO.layPhongDangNhanBenh();
    }

    /**
     * Lấy danh sách tất cả phòng.
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách phòng khám
     */
    public static ArrayList<PhongKham> danhSachTatCaPhong(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, Quyen.XEM_DANH_SACH_PHONG);
        return PhongKham_DAO.getAllPhongKham();
    }

    /**
     * Cập nhật trạng thái nhận bệnh của phòng khám.
     * @param session phiên đăng nhập của nhân viên
     * @param maPhong mã phòng
     * @param dangNhanBenh trạng thái nhận bệnh
     */
    public static void capNhatNhanBenh(SessionContext session, String maPhong, boolean dangNhanBenh) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        PhongKham_DAO.capNhatNhanBenh(maPhong, dangNhanBenh);
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private PhongKham_BUS() { }
}
