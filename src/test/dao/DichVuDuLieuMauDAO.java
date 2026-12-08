package dao;

import java.time.LocalDate;
import java.util.*;
import entity.*;

/** Cung cấp dữ liệu dịch vụ d trong bộ nhớ cho kiểm thử. */
public final class DichVuDuLieuMauDAO extends DichVuDAO {
    /** Các bản ghi của bộ dữ liệu đang dùng. */
    private final DuLieuMauDungChung duLieu;

    /**
     * Khởi tạo kho dữ liệu mẫu cho nghiệp vụ dịch vụ.
     * @param duLieu nội dung cần đọc hoặc ghi
     */
    DichVuDuLieuMauDAO(DuLieuMauDungChung duLieu) {
        super(() -> { throw new java.sql.SQLException("DEMO không sử dụng JDBC."); });
        this.duLieu = duLieu;
    }

    /** @return danh sách dịch vụ */
    @Override
    public List<DichVu> danhSachDichVu() {
        synchronized (duLieu) {
            return duLieu.danhSachDichVu.values().stream().map(duLieu::saoChep).toList();
        }
    }

    /**
     * Lưu dịch vụ.
     * @param dichVu dịch vụ
     * @param themMoi tạo bản ghi mới khi đúng
     */
    @Override
    public void luuDichVu(DichVu dichVu, boolean themMoi) {
        synchronized (duLieu) {
            if (duLieu.danhSachDichVu.values().stream()
                    .anyMatch(d -> d.getTenDichVu().equalsIgnoreCase(dichVu.getTenDichVu())
                            && (themMoi || !d.getMaDichVu().equals(dichVu.getMaDichVu()))))
                throw new IllegalArgumentException("Tên dịch vụ đã tồn tại.");
            DichVu giaTri = duLieu.saoChep(dichVu);
            if (themMoi)
                giaTri.setMaDichVu("DV" + String.format("%04d", ++duLieu.boDemDichVu));
            else if (!duLieu.danhSachDichVu.containsKey(giaTri.getMaDichVu()))
                throw new IllegalArgumentException("Dịch vụ không tồn tại.");
            duLieu.danhSachDichVu.put(giaTri.getMaDichVu(), giaTri);
        }
    }
}
