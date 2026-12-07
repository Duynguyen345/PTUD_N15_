package bus;

import java.time.LocalDate;
import java.util.ArrayList;
import dao.BaoCao_DAO;
import entity.ChucVu;
import entity.SessionContext;
import util.QuyenUtil;
import util.ValidateUtil;

public class BaoCao_BUS {

    /** UC008 - thong ke luot kham theo ngay (SQL GROUP BY). */
    public static ArrayList<Object[]> thongKeLuotKham(SessionContext session, LocalDate tuNgay, LocalDate denNgay) {
        return thongKeLuotKham(session, tuNgay, denNgay, null, null, null);
    }

    public static ArrayList<Object[]> thongKeLuotKham(SessionContext session, LocalDate tuNgay, LocalDate denNgay,
                                                      String maBacSi, String maPhong, String trangThai) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        kiemTraKhoang(tuNgay, denNgay);
        return BaoCao_DAO.thongKeLuotKham(tuNgay, denNgay, maBacSi, maPhong, trangThai);
    }

    /** UC008 - tan suat dich vu duoc chi dinh. */
    public static ArrayList<Object[]> thongKeTanSuatDichVu(SessionContext session, LocalDate tuNgay,
                                                           LocalDate denNgay) {
        return thongKeTanSuatDichVu(session, tuNgay, denNgay, null, null, null);
    }

    public static ArrayList<Object[]> thongKeTanSuatDichVu(SessionContext session, LocalDate tuNgay,
                                                           LocalDate denNgay, String maBacSi, String maPhong,
                                                           String trangThai) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        kiemTraKhoang(tuNgay, denNgay);
        return BaoCao_DAO.thongKeTanSuatDichVu(tuNgay, denNgay, maBacSi, maPhong, trangThai);
    }

    public static java.util.List<String[]> danhSachBacSi(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return BaoCao_DAO.danhSachBacSi();
    }

    public static java.util.List<String[]> danhSachPhong(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return BaoCao_DAO.danhSachPhong();
    }

    private static void kiemTraKhoang(LocalDate tuNgay, LocalDate denNgay) {
        ValidateUtil.khoangThoiGian(tuNgay, denNgay);
        if (java.time.temporal.ChronoUnit.DAYS.between(tuNgay, denNgay) > 365) {
            throw new IllegalArgumentException("Khoảng thời gian báo cáo tối đa 365 ngày.");
        }
    }

    private BaoCao_BUS() { }
}
