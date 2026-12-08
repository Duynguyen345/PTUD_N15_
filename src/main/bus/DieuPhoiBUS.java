package bus;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import dao.DieuPhoiDAO;
import entity.*;

/** Điều phối hàng chờ; GUI không được truy cập trực tiếp DAO. */
public final class DieuPhoiBUS {
    /** Kho dữ liệu điều phối. */
    private final DieuPhoiDAO dieuPhoiDAO;
    /** Đối tượng quản lý phiên và kiểm tra quyền truy cập. */
    private final QuanLyPhienDangNhap quanLyPhien;
    /** Nguồn thời gian dùng trong nghiệp vụ. */
    private final Clock dongHo;

    /**
     * Nhận repository và phiên qua constructor để có thể thay thế khi kiểm thử.
     * @param dieuPhoiDAO kho dữ liệu hàng chờ
     * @param quanLyPhien bộ quản lý phiên và quyền của nhân viên
     * @param dongHo đồng hồ
     */
    public DieuPhoiBUS(DieuPhoiDAO dieuPhoiDAO, QuanLyPhienDangNhap quanLyPhien, Clock dongHo) {
        this.dieuPhoiDAO = dieuPhoiDAO;
        this.quanLyPhien = quanLyPhien;
        this.dongHo = dongHo;
    }

    /**
     * Tra danh sách phòng và tình trạng nhận bệnh.
     * @return danh sách phòng khám
     */
    public List<PhongKham> layDanhSachPhong() {
        quanLyPhien.kiemTraQuyen(Quyen.XEM_HANG_CHO);
        return dieuPhoiDAO.layDanhSachPhong();
    }

    /**
     * Chỉ thao tác hàng chờ trong ngày hiện tại.
     * @param maPhong mã phòng
     * @return danh sách lượt trong hàng chờ
     */
    public List<LuotChoKham> layHangCho(String maPhong) {
        quanLyPhien.kiemTraQuyen(Quyen.XEM_HANG_CHO);
        return dieuPhoiDAO.layHangCho(kiemTraMa(maPhong), LocalDate.now(dongHo));
    }

    /**
     * Gọi bệnh nhân tiếp theo đã trả phí, theo FIFO trong phòng.
     * @param maPhong mã phòng
     * @return lượt khám được gọi
     */
    public LuotChoKham goiTiepTheo(String maPhong) {
        quanLyPhien.kiemTraQuyen(Quyen.DIEU_PHOI_HANG_CHO);
        return dieuPhoiDAO.goiTiepTheo(kiemTraMa(maPhong), LocalDate.now(dongHo), LocalDateTime.now(dongHo));
    }

    /**
     * Gọi lại đúng lượt đang gọi, không tạo số thứ tự mới.
     * @param maPhieuKham mã phiếu khám
     * @param maPhong mã phòng
     * @return lượt trong hàng chờ
     */
    public LuotChoKham goiLai(String maPhieuKham, String maPhong) {
        return chuyenTrangThai(maPhieuKham, maPhong, TrangThaiHangCho.DANG_GOI);
    }

    /**
     * Xác nhận bệnh nhân đã đến phòng; không thể xác nhận lượt chưa được gọi.
     * @param maPhieuKham mã phiếu khám
     * @param maPhong mã phòng
     * @return lượt trong hàng chờ
     */
    public LuotChoKham xacNhanVaoKham(String maPhieuKham, String maPhong) {
        return chuyenTrangThai(maPhieuKham, maPhong, TrangThaiHangCho.DANG_KHAM);
    }

    /**
     * Đánh dấu vắng để giải phóng lượt đang gọi và tiếp tục hàng chờ.
     * @param maPhieuKham mã phiếu khám
     * @param maPhong mã phòng
     * @return lượt trong hàng chờ
     */
    public LuotChoKham danhDauVang(String maPhieuKham, String maPhong) {
        return chuyenTrangThai(maPhieuKham, maPhong, TrangThaiHangCho.VANG_MAT);
    }

    /**
     * Chuyển trạng thái.
     * @param maPhieuKham mã phiếu khám
     * @param maPhong mã phòng
     * @param dich trường nhận nội dung được chọn
     * @return lượt khám sau khi chuyển trạng thái
     */
    private LuotChoKham chuyenTrangThai(String maPhieuKham, String maPhong, TrangThaiHangCho dich) {
        quanLyPhien.kiemTraQuyen(Quyen.DIEU_PHOI_HANG_CHO);
        return dieuPhoiDAO.chuyenTrangThai(kiemTraMa(maPhieuKham), kiemTraMa(maPhong),
                LocalDate.now(dongHo), dich, LocalDateTime.now(dongHo));
    }

    /**
     * Bác sĩ chỉ đổi phòng mình phụ trách; phụ tá/quản lý điều phối các phòng.
     * @param maPhong mã phòng
     * @param nhanBenh nhận bệnh
     */
    public void datNhanBenh(String maPhong, boolean nhanBenh) {
        quanLyPhien.kiemTraQuyen(Quyen.BAT_TAT_PHONG);
        String ma = kiemTraMa(maPhong);
        PhongKham phong = dieuPhoiDAO.layDanhSachPhong().stream().filter(p -> p.maPhong().equals(ma))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phòng khám."));
        PhienDangNhap phien = quanLyPhien.phienHienTai();
        if (phien == null) throw new SecurityException("Phiên đã kết thúc. Vui lòng đăng nhập lại.");
        if (phien.getChucVu() == ChucVu.BAC_SI && !phien.getMaNhanVien().equals(phong.maBacSi()))
            throw new SecurityException("Bác sĩ chỉ được bật/tắt phòng mình phụ trách.");
        dieuPhoiDAO.datNhanBenh(ma, nhanBenh, LocalDate.now(dongHo));
    }

    /**
     * Kiểm tra mã định danh bắt buộc và loại bỏ khoảng trắng thừa.
     * @param ma mã định danh cần xử lý
     * @return mã định danh hợp lệ sau khi bỏ khoảng trắng
     */
    private String kiemTraMa(String ma) {
        if (ma == null || ma.isBlank()) throw new IllegalArgumentException("Vui lòng chọn phòng hoặc lượt khám.");
        return ma.trim();
    }
}
