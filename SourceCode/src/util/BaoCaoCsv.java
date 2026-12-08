package util;

import java.time.LocalDate;
import java.util.List;

/** Tạo nội dung CSV chuẩn UTF-8 BOM, phân cách ';', escape RFC 4180 và chống formula injection. */
public final class BaoCaoCsv {
    /** Dùng lớp qua các thành viên tĩnh. */
    private BaoCaoCsv() { }

    /**
     * Ghép thống kê lượt khám và dịch vụ thành nội dung CSV.
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param bacSi mã bác sĩ
     * @param phong mã phòng khám
     * @param trangThai trạng thái nghiệp vụ
     * @param luotKham lượt khám
     * @param tanSuat tần suất
     * @return nội dung báo cáo ở định dạng CSV
     */
    public static String taoNoiDung(LocalDate tu, LocalDate den, String bacSi, String phong, String trangThai,
                                    List<Object[]> luotKham, List<Object[]> tanSuat) {
        StringBuilder sb = new StringBuilder();
        sb.append('\ufeff');
        sb.append("BÁO CÁO LƯỢT KHÁM & TẦN SUẤT DỊCH VỤ\r\n");
        sb.append("Khoảng thời gian;").append(esc(FormatUtil.ngay(tu) + " - " + FormatUtil.ngay(den))).append("\r\n");
        sb.append("Bộ lọc;").append(esc("Bác sĩ: " + bacSi + " | Phòng: " + phong + " | Trạng thái: " + trangThai)).append("\r\n\r\n");

        sb.append("1. LƯỢT KHÁM THEO NGÀY\r\n");
        sb.append("Ngày;Tổng lượt khám;Hoàn tất;Đang / Chờ khám\r\n");
        int tongLuot = 0, tongHoanTat = 0, tongChuaXong = 0;
        for (Object[] row : luotKham) {
            int tong = ((Number) row[1]).intValue();
            int ht = row.length > 2 ? ((Number) row[2]).intValue() : tong;
            int chua = row.length > 3 ? ((Number) row[3]).intValue() : 0;
            tongLuot += tong;
            tongHoanTat += ht;
            tongChuaXong += chua;
            sb.append(esc(FormatUtil.ngay((LocalDate) row[0]))).append(';')
                    .append(tong).append(';').append(ht).append(';').append(chua).append("\r\n");
        }
        sb.append("Tổng cộng;").append(tongLuot).append(';').append(tongHoanTat).append(';').append(tongChuaXong).append("\r\n\r\n");

        sb.append("2. TẦN SUẤT DỊCH VỤ\r\n");
        sb.append("Dịch vụ;Tổng số lượng;Số phiếu;Tỷ lệ (%)\r\n");
        int tongSl = tanSuat.stream().mapToInt(r -> ((Number) r[1]).intValue()).sum();
        int tongPhieu = 0;
        for (Object[] row : tanSuat) {
            int sl = ((Number) row[1]).intValue();
            int phieu = row.length > 2 ? ((Number) row[2]).intValue() : sl;
            tongPhieu += phieu;
            String tyLe = tongSl == 0 ? "0.0%" : String.format(java.util.Locale.US, "%.1f%%", sl * 100.0 / tongSl);
            sb.append(esc(String.valueOf(row[0]))).append(';')
                    .append(sl).append(';').append(phieu).append(';').append(esc(tyLe)).append("\r\n");
        }
        sb.append("Tổng cộng;").append(tongSl).append(';').append(tongPhieu).append(";100.0%\r\n");
        return sb.toString();
    }

    /**
     * Bao và thoát ký tự đặc biệt của một ô CSV.
     * @param raw nội dung trước khi chuẩn hóa
     * @return nội dung một ô CSV sau khi thoát ký tự đặc biệt
     */
    public static String esc(String raw) {
        if (raw == null) return "";
        String s = raw;
        if (!s.isEmpty() && ("=+-@\t\r".indexOf(s.charAt(0)) >= 0)) {
            s = "'" + s;
        }
        if (s.contains(";") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
