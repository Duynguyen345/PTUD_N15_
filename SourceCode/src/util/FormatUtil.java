package util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Định dạng ngày giờ và tiền để hiển thị thống nhất. */
public final class FormatUtil {
    /** Mẫu ngày dd/MM/yyyy dùng trên giao diện. */
    private static final DateTimeFormatter F_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Mẫu ngày và giờ dùng trên giao diện. */
    private static final DateTimeFormatter F_NGAYGIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    /** Định dạng số tiền theo quy ước Việt Nam. */
    private static final NumberFormat F_TIEN = NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    /** Dùng lớp qua các thành viên tĩnh. */
    private FormatUtil() { }

    /**
     * Định dạng ngày theo mẫu hiển thị của ứng dụng.
     * @param d ngày cần xử lý
     * @return ngày theo định dạng hiển thị
     */
    public static String ngay(LocalDate d) {
        return d == null ? "" : d.format(F_NGAY);
    }

    /**
     * Định dạng ngày và giờ để hiển thị.
     * @param t ngày giờ
     * @return chuỗi ngày giờ theo mẫu hiển thị
     */
    public static String ngayGio(LocalDateTime t) {
        return t == null ? "" : t.format(F_NGAYGIO);
    }

    /**
     * Định dạng số tiền để hiển thị tại quầy.
     * @param so giá trị số
     * @return số tiền đã định dạng
     */
    public static String tien(BigDecimal so) {
        return so == null ? "" : F_TIEN.format(so) + " ₫";
    }
}
