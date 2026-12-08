package util;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Kiểm tra và chuẩn hóa dữ liệu nhập trước khi chuyển sang tầng lưu trữ. */
public final class ValidateUtil {
    /** Dùng lớp qua các thành viên tĩnh. */
    private ValidateUtil() { }

    /**
     * Loại khoảng trắng thừa và thay chuỗi null bằng chuỗi rỗng.
     * @param s giá trị nhập cần kiểm tra
     * @return chuỗi đã cắt khoảng trắng, rỗng nếu đầu vào null
     */
    private static String trim(String s) { return s == null ? "" : s.trim(); }

    /**
     * Kiểm tra trường bắt buộc rồi lấy nội dung đã bỏ khoảng trắng hai đầu.
     * @param giaTri giá trị của trường
     * @param message nội dung thông báo
     * @return nội dung đã bỏ khoảng trắng ở hai đầu
     */
    public static String khongRong(String giaTri, String message) {
        if (trim(giaTri).isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return trim(giaTri);
    }

    /**
     * Kiểm tra số điện thoại có mười chữ số và bắt đầu bằng số không.
     * @param sdt số điện thoại
     * @return số điện thoại hợp lệ gồm mười chữ số
     */
    public static String sdt(String sdt) {
        String v = khongRong(sdt, MaThongBao.VL02);
        if (!v.matches("^0\\d{9}$")) {
            throw new IllegalArgumentException(MaThongBao.VL02);
        }
        return v;
    }

    /**
     * Kiểm tra số căn cước khi người dùng nhập thông tin định danh.
     * @param cccd số căn cước công dân
     * @return số căn cước hợp lệ hoặc null nếu bỏ trống
     */
    public static String cccd(String cccd) {
        String v = trim(cccd);
        if (v.isEmpty()) return null;               // CCCD là trường tùy chọn.
        if (!v.matches("^\\d{12}$")) {
            throw new IllegalArgumentException(MaThongBao.VL03);
        }
        return v;
    }

    /**
     * Kiểm tra ngày sinh hợp lệ theo ngày hiện tại.
     * @param d ngày cần xử lý
     * @return ngày
     */
    public static LocalDate ngaySinh(LocalDate d) {
        if (d == null) {
            throw new IllegalArgumentException(MaThongBao.VL04);
        }
        if (d.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(MaThongBao.VL04);
        }
        return d;
    }

    /**
     * Kiểm tra nhân viên đủ 18 tuổi tính theo ngày sinh.
     * @param ngaySinh ngày sinh
     * @return ngày
     */
    public static LocalDate nhanVienDu18Tuoi(LocalDate ngaySinh) {
        ngaySinh(ngaySinh);
        if (ngaySinh.isAfter(LocalDate.now().minusYears(18))) {
            throw new IllegalArgumentException(MaThongBao.VL14);
        }
        return ngaySinh;
    }

    /**
     * Kiểm tra và đọc đơn giá từ chuỗi người dùng nhập.
     * @param so giá trị nhập cần kiểm tra
     * @return đơn giá
     */
    public static BigDecimal donGia(String so) {
        BigDecimal v;
        try {
            v = new BigDecimal(trim(so));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(MaThongBao.VL06);
        }
        if (v.signum() <= 0) {
            throw new IllegalArgumentException(MaThongBao.VL06);
        }
        return v;
    }

    /**
     * Đọc số lượng nguyên dương từ dữ liệu nhập.
     * @param so giá trị nhập cần kiểm tra
     * @return số lượng sau khi kiểm tra
     */
    public static int soLuong(String so) {
        int v;
        try {
            v = Integer.parseInt(trim(so));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(MaThongBao.VL12);
        }
        if (v < 1) {
            throw new IllegalArgumentException(MaThongBao.VL12);
        }
        return v;
    }

    /**
     * Đối chiếu hai mốc ngày trong khoảng cần tra cứu.
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     */
    public static void khoangThoiGian(LocalDate tuNgay, LocalDate denNgay) {
        if (tuNgay == null || denNgay == null || tuNgay.isAfter(denNgay)) {
            throw new IllegalArgumentException(MaThongBao.VL10);
        }
    }
}
