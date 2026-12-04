package entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Một thủ thuật trên một răng, hoặc một thủ thuật toàn hàm. */
public class DieuTriRang {
    public enum TrangThai {
        CHO("Chờ điều trị"), DANG("Đang điều trị"), XONG("Hoàn thành"), HUY("Đã hủy");
        private final String ten;
        TrangThai(String ten) { this.ten = ten; }
        @Override public String toString() { return ten; }
    }
    public record TienTrinh(String id, LocalDate ngay, String bacSi, String nguoiGhi,
            String ghiChu, TrangThai trangThai) {}
    private final String rang;
    private String maKeHoach = java.util.UUID.randomUUID().toString();
    private BigDecimal gia;
    private String tinhTrang = "";
    private TrangThai trangThai = TrangThai.CHO;
    private final List<TienTrinh> tienTrinh = new ArrayList<>();

    public DieuTriRang(String rang, BigDecimal gia) { this.rang = rang; this.gia = gia; }
    public String getRang() { return rang; }
    public String getMaKeHoach() { return maKeHoach; }
    public void setMaKeHoach(String maKeHoach) { this.maKeHoach = maKeHoach; }
    public BigDecimal getGia() { return gia; }
    public void setGia(BigDecimal gia) { this.gia = gia; }
    public String getTinhTrang() { return tinhTrang; }
    public void setTinhTrang(String tinhTrang) { this.tinhTrang = tinhTrang; }
    public TrangThai getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThai trangThai) { this.trangThai = trangThai; }
    public List<TienTrinh> getTienTrinh() { return tienTrinh; }
    public DieuTriRang saoChep() {
        var d = new DieuTriRang(rang, gia);
        d.maKeHoach = maKeHoach;
        d.tinhTrang = tinhTrang;
        d.trangThai = trangThai;
        d.tienTrinh.addAll(tienTrinh);
        return d;
    }
}
