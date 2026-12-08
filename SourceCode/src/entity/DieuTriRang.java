package entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Một thủ thuật trên một răng, hoặc một thủ thuật toàn hàm. */
public class DieuTriRang {
    /** Các trạng thái của điều trị theo răng. */
    public enum TrangThai {
        CHO("Chờ điều trị"), DANG("Đang điều trị"), XONG("Hoàn thành"), HUY("Đã hủy");
        /** Tên hiển thị của trạng thái điều trị. */
        private final String ten;
        /**
         * Gán tên hiển thị cho trạng thái.
         * @param ten tên hiển thị
         */
        TrangThai(String ten) { this.ten = ten; }
        /**
         * Tạo chuỗi hiển thị cho trạng thái.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        @Override public String toString() { return ten; }
    }
    /**
     * Thông tin một lần ghi tiến độ điều trị.
     * @param id mã định danh cần tra cứu
     * @param ngay ngày cần xử lý
     * @param bacSi mã bác sĩ
     * @param nguoiGhi người ghi
     * @param ghiChu ghi chú liên quan
     * @param trangThai trạng thái nghiệp vụ
     */
    public record TienTrinh(String id, LocalDate ngay, String bacSi, String nguoiGhi,
            String ghiChu, TrangThai trangThai) {}
    /** Vị trí áp dụng thủ thuật. */
    private final String rang;
    /** Mã liên kết với kế hoạch điều trị. */
    private String maKeHoach = java.util.UUID.randomUUID().toString();
    /** Buổi liệu trình. */
    private int buoiLieuTrinh;
    /** @return buổi liệu trình */
    public int getBuoiLieuTrinh() { return buoiLieuTrinh; }
    /** @param buoi buổi liệu trình cần gán */
    public void setBuoiLieuTrinh(int buoi) { buoiLieuTrinh=buoi; }
    /** Đơn giá thủ thuật tại vị trí điều trị. */
    private BigDecimal gia;
    /** Tình trạng. */
    private String tinhTrang = "";
    /** Trạng thái của điều trị theo răng. */
    private TrangThai trangThai = TrangThai.CHO;
    /** Các lần ghi nhận tiến độ tại vị trí điều trị. */
    private final List<TienTrinh> tienTrinh = new ArrayList<>();

    /**
     * Khởi tạo điều trị theo răng.
     * @param rang mã răng hoặc vị trí điều trị
     * @param gia giá
     */
    public DieuTriRang(String rang, BigDecimal gia) { this.rang = rang; this.gia = gia; }
    /** @return răng */
    public String getRang() { return rang; }
    /** @return mã kế hoạch */
    public String getMaKeHoach() { return maKeHoach; }
    /** @param maKeHoach mã kế hoạch cần gán */
    public void setMaKeHoach(String maKeHoach) { this.maKeHoach = maKeHoach; }
    /** @return giá */
    public BigDecimal getGia() { return gia; }
    /** @param gia giá cần gán */
    public void setGia(BigDecimal gia) { this.gia = gia; }
    /** @return tình trạng */
    public String getTinhTrang() { return tinhTrang; }
    /** @param tinhTrang tình trạng cần gán */
    public void setTinhTrang(String tinhTrang) { this.tinhTrang = tinhTrang; }
    /** @return trạng thái */
    public TrangThai getTrangThai() { return trangThai; }
    /** @param trangThai trạng thái cần gán */
    public void setTrangThai(TrangThai trangThai) { this.trangThai = trangThai; }
    /** @return tiến trình */
    public List<TienTrinh> getTienTrinh() { return tienTrinh; }
    /**
     * Tạo bản sao để thao tác sau đó độc lập với dữ liệu ban đầu.
     * @return điều trị theo răng
     */
    public DieuTriRang saoChep() {
        return saoChepChoRang(rang);
    }
    /**
     * Tạo bản sao dữ liệu điều trị cho vị trí răng được chọn.
     * @param viTri mã vị trí răng nhận bản sao
     * @return điều trị theo răng
     */
    public DieuTriRang saoChepChoRang(String viTri) {
        var d = new DieuTriRang(viTri, gia);
        d.maKeHoach = maKeHoach;
        d.buoiLieuTrinh = buoiLieuTrinh;
        d.tinhTrang = tinhTrang;
        d.trangThai = trangThai;
        d.tienTrinh.addAll(tienTrinh);
        return d;
    }
}
