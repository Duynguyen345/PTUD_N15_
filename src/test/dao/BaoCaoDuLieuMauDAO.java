package dao;

import java.time.LocalDate;
import java.util.*;
import entity.*;
import entity.DuLieuBaoCao.DongThongKe;

/** Cung cấp dữ liệu báo cáo d trong bộ nhớ cho kiểm thử. */
public final class BaoCaoDuLieuMauDAO extends BaoCaoDAO {
    /** Các bản ghi của bộ dữ liệu đang dùng. */
    private final DuLieuMauDungChung duLieu;

    /**
     * Khởi tạo kho dữ liệu mẫu cho nghiệp vụ báo cáo.
     * @param duLieu nội dung cần đọc hoặc ghi
     */
    BaoCaoDuLieuMauDAO(DuLieuMauDungChung duLieu) {
        super(() -> { throw new java.sql.SQLException("DEMO không sử dụng JDBC."); });
        this.duLieu = duLieu;
    }

    /**
     * Tổng hợp các dòng thống kê lượt khám và dịch vụ trong kỳ.
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     * @return dữ liệu báo cáo
     */
    @Override
    public DuLieuBaoCao lapBaoCao(LocalDate tuNgay, LocalDate denNgay) {
        synchronized (duLieu) {
            Map<LocalDate, Long> soLuotKhamTheoNgay = new TreeMap<>();
            Map<String, Long> soLanChiDinh = new HashMap<>();
            for (BoDuLieuMau.LuotKhamMau luotKham : duLieu.danhSachLuotKham) {
                if (luotKham.ngay().isBefore(tuNgay) || luotKham.ngay().isAfter(denNgay))
                    continue;
                soLuotKhamTheoNgay.merge(luotKham.ngay(), 1L, Long::sum);
                for (String ma : luotKham.danhSachMaDichVu())
                    soLanChiDinh.merge(ma, 1L, Long::sum);
            }
            List<DongThongKe> thongKeTheoNgay = soLuotKhamTheoNgay.entrySet().stream()
                    .map(muc -> new DongThongKe(muc.getKey().toString(), muc.getValue())).toList();
            List<DongThongKe> tanSuat = soLanChiDinh.entrySet().stream()
                    .map(muc -> new DongThongKe(duLieu.danhSachDichVu.get(muc.getKey()).getTenDichVu(), muc.getValue()))
                    .sorted(Comparator.comparingLong(DongThongKe::soLuong).reversed()
                            .thenComparing(DongThongKe::nhan))
                    .toList();
            return new DuLieuBaoCao(tuNgay, denNgay, thongKeTheoNgay, tanSuat);
        }
    }
}
