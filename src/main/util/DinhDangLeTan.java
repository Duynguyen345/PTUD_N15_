package util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Định dạng số tiền và thời gian dùng trên chứng từ tại quầy. */
public final class DinhDangLeTan {
    /** Dùng lớp qua các thành viên tĩnh. */
    private DinhDangLeTan() { }
    /**
     * Định dạng số tiền để hiển thị tại quầy.
     * @param so giá trị số
     * @return số tiền đã định dạng
     */
    public static String tien(BigDecimal so) {
        return NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(so) + " ₫";
    }
    /**
     * Định dạng thời gian để hiển thị tại quầy.
     * @param luc lúc
     * @return giờ đã định dạng
     */
    public static String gio(LocalDateTime luc) {
        return luc == null ? "" : luc.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
}
