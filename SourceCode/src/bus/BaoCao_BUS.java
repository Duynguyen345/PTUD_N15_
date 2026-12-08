package bus;

import java.time.LocalDate;
import java.util.ArrayList;
import dao.BaoCao_DAO;
import entity.ChucVu;
import entity.SessionContext;
import util.QuyenUtil;
import util.ValidateUtil;

/** Tổng hợp lượt khám và tần suất dịch vụ theo bộ lọc báo cáo. */
public class BaoCao_BUS {

    /**
     * Lập báo cáo lượt khám từng ngày trong kỳ.
     * @param session phiên đăng nhập của nhân viên
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     * @return mỗi dòng gồm ngày khám, tổng số lượt, số lượt hoàn tất và số lượt chưa hoàn tất
     */
    public static ArrayList<Object[]> thongKeLuotKham(SessionContext session, LocalDate tuNgay, LocalDate denNgay) {
        return thongKeLuotKham(session, tuNgay, denNgay, null, null, null);
    }

    /**
     * Tổng hợp số lượt khám theo điều kiện báo cáo.
     * @param session phiên đăng nhập của nhân viên
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     * @param maBacSi mã bác sĩ
     * @param maPhong mã phòng
     * @param trangThai trạng thái phiếu khám dùng để lọc
     * @return mỗi dòng gồm ngày khám, tổng số lượt, số lượt hoàn tất và số lượt chưa hoàn tất
     */
    public static ArrayList<Object[]> thongKeLuotKham(SessionContext session, LocalDate tuNgay, LocalDate denNgay,
                                                      String maBacSi, String maPhong, String trangThai) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        kiemTraKhoang(tuNgay, denNgay);
        return BaoCao_DAO.thongKeLuotKham(tuNgay, denNgay, maBacSi, maPhong, trangThai);
    }

    /**
     * Thống kê tần suất chỉ định dịch vụ trong kỳ.
     * @param session phiên đăng nhập của nhân viên
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     * @return mỗi dòng gồm tên dịch vụ, tổng số lượng chỉ định và số phiếu khám có dịch vụ đó
     */
    public static ArrayList<Object[]> thongKeTanSuatDichVu(SessionContext session, LocalDate tuNgay,
                                                           LocalDate denNgay) {
        return thongKeTanSuatDichVu(session, tuNgay, denNgay, null, null, null);
    }

    /**
     * Đếm số lần chỉ định dịch vụ theo điều kiện báo cáo.
     * @param session phiên đăng nhập của nhân viên
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     * @param maBacSi mã bác sĩ
     * @param maPhong mã phòng
     * @param trangThai trạng thái phiếu khám dùng để lọc
     * @return mỗi dòng gồm tên dịch vụ, tổng số lượng chỉ định và số phiếu khám có dịch vụ đó
     */
    public static ArrayList<Object[]> thongKeTanSuatDichVu(SessionContext session, LocalDate tuNgay,
                                                           LocalDate denNgay, String maBacSi, String maPhong,
                                                           String trangThai) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        kiemTraKhoang(tuNgay, denNgay);
        return BaoCao_DAO.thongKeTanSuatDichVu(tuNgay, denNgay, maBacSi, maPhong, trangThai);
    }

    /**
     * Lấy danh sách bác sĩ.
     * @param session phiên đăng nhập của nhân viên
     * @return mã nhân viên và họ tên của từng bác sĩ, sắp theo họ tên
     */
    public static java.util.List<String[]> danhSachBacSi(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return BaoCao_DAO.danhSachBacSi();
    }

    /**
     * Lấy danh sách phòng.
     * @param session phiên đăng nhập của nhân viên
     * @return mã và tên của từng phòng khám, sắp theo mã phòng
     */
    public static java.util.List<String[]> danhSachPhong(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return BaoCao_DAO.danhSachPhong();
    }

    /**
     * Kiểm tra thứ tự hai mốc và giới hạn chênh lệch tối đa 365 ngày.
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     */
    private static void kiemTraKhoang(LocalDate tuNgay, LocalDate denNgay) {
        ValidateUtil.khoangThoiGian(tuNgay, denNgay);
        if (java.time.temporal.ChronoUnit.DAYS.between(tuNgay, denNgay) > 365) {
            throw new IllegalArgumentException("Khoảng thời gian báo cáo tối đa 365 ngày.");
        }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private BaoCao_BUS() { }
}
