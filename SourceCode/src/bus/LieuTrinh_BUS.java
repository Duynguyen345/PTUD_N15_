package bus;

import dao.Sql;
import entity.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Tra mẫu liệu trình theo buổi và xác định giá dịch vụ theo vị trí răng. */
public final class LieuTrinh_BUS {
    /** Dùng lớp qua các thành viên tĩnh. */
    private LieuTrinh_BUS() {}
    /**
     * Một buổi trong mẫu liệu trình, gồm nội dung và tỷ lệ chi phí.
     * @param so số thứ tự của buổi trong liệu trình
     * @param noiDung nội dung điều trị của buổi
     * @param tyLe phần trăm chi phí gói dành cho buổi này
     */
    public record Buoi(int so, String noiDung, int tyLe) {
        /**
         * Tính phần chi phí của buổi theo tỷ lệ phần trăm của giá gói.
         * @param giaGoi giá của cả liệu trình
         * @return số tiền
         */
        public BigDecimal chiPhi(BigDecimal giaGoi) {
            return giaGoi.multiply(BigDecimal.valueOf(tyLe)).movePointLeft(2).setScale(2,RoundingMode.HALF_UP);
        }
    }
    /**
     * Liệt kê mã dịch vụ có mẫu phân bổ theo buổi.
     * @return tập mã dịch vụ có định nghĩa mẫu liệu trình
     */
    public static java.util.Set<String> maCoMau() {
        return Sql.read("SELECT DISTINCT maDichVu FROM BuoiLieuTrinh").rows().stream()
                .map(List::getFirst).collect(java.util.stream.Collectors.toSet());
    }
    /**
     * Đọc các buổi theo thứ tự và kiểm tra tỷ lệ chi phí của mẫu.
     * @param dichVu mã dịch vụ
     * @return danh sách buổi
     */
    public static List<Buoi> cacBuoi(String dichVu) {
        return Sql.transaction(c -> cacBuoi(c,dichVu));
    }
    /**
     * Đọc các buổi theo thứ tự và kiểm tra tỷ lệ chi phí của mẫu.
     * @param c kết nối JDBC đang dùng
     * @param dichVu mã dịch vụ
     * @return danh sách buổi
     */
    static List<Buoi> cacBuoi(Connection c,String dichVu) throws SQLException {
        var list=Sql.query(c,"SELECT buoi,noiDung,tyLe FROM BuoiLieuTrinh WHERE maDichVu=? ORDER BY buoi",dichVu)
            .rows().stream().map(r -> new Buoi(Integer.parseInt(r.get(0)),r.get(1),Integer.parseInt(r.get(2)))).toList();
        if (!list.isEmpty() && (list.getLast().so()!=list.size() || list.stream().mapToInt(Buoi::tyLe).sum()!=100))
            throw new IllegalStateException("Mẫu liệu trình thiếu buổi hoặc tỷ lệ chi phí chưa đủ 100%.");
        return list;
    }
    /**
     * Ưu tiên giá theo vị trí răng, sau đó theo nhóm răng rồi đến giá niêm yết.
     * @param pk phiếu khám
     * @param dv dịch vụ
     * @param rang mã răng hoặc vị trí điều trị
     * @return đơn giá
     */
    public static BigDecimal donGia(PhieuKham pk,DichVu dv,String rang) {
        return Sql.transaction(c -> donGia(c,pk,dv,rang));
    }
    /**
     * Ưu tiên giá theo vị trí răng, sau đó theo nhóm răng rồi đến giá niêm yết.
     * @param c kết nối JDBC đang dùng
     * @param pk phiếu khám
     * @param dv dịch vụ
     * @param rang mã răng hoặc vị trí điều trị
     * @return đơn giá
     */
    static BigDecimal donGia(Connection c,PhieuKham pk,DichVu dv,String rang) throws SQLException {
        BigDecimal niemYet=KhamBenh_BUS.donGiaTrongLuot(pk,dv);
        if (niemYet.signum()==0) return niemYet;
        String viTri=rang.isEmpty()?"TOAN_HAM":rang;
        // Dùng nhóm răng làm mức giá dự phòng khi chưa khai giá riêng cho vị trí.
        String nhom=rang.isEmpty()?"TOAN_HAM":switch(rang.charAt(1)) {
            case '1','2' -> "CUA";
            case '3' -> "NANH";
            case '4','5' -> rang.charAt(0)<'5'?"HAM_NHO":"HAM_LON";
            default -> "HAM_LON";
        };
        String gia=Sql.one(c,"SELECT TOP 1 gia FROM GiaDichVuViTri WHERE maDichVu=? AND viTri IN (?,?) ORDER BY CASE WHEN viTri=? THEN 0 ELSE 1 END",
                dv.getMaDichVu(),viTri,nhom,viTri);
        return gia==null?niemYet:new BigDecimal(gia);
    }
}
