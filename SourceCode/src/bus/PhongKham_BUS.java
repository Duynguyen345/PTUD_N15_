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

public class PhongKham_BUS {

    /** Giữ nguyên: lễ tân dùng để chọn phòng khi lập phiếu. */
    public static ArrayList<PhongKham> danhSachPhongDangNhanBenh(SessionContext session) {
        return PhongKham_DAO.layPhongDangNhanBenh();
    }

    public static ArrayList<PhongKham> danhSachTatCaPhong(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, Quyen.XEM_DANH_SACH_PHONG);
        return PhongKham_DAO.getAllPhongKham();
    }

    public static void capNhatNhanBenh(SessionContext session, String maPhong, boolean dangNhanBenh) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        PhongKham_DAO.capNhatNhanBenh(maPhong, dangNhanBenh);
    }

    private PhongKham_BUS() { }
}
