package gui;

import java.awt.*;
import javax.swing.*;
import bus.*;
import entity.HangHoa;

/** Hiển thị các chỉ số hoạt động của phòng khám trên màn hình chính. */
public final class GD_TongQuan extends ManHinhCoSo {
    /** Xử lý nghiệp vụ nhân viên. */
    private final NhanVienBUS nhanVienBUS;
    /** Xử lý nghiệp vụ dịch vụ. */
    private final DichVuBUS dichVuBUS;
    /** Xử lý nghiệp vụ hàng hóa. */
    private final HangHoaBUS hangHoaBUS;
    /** Danh sách nhân viên. */
    private final JLabel danhSachNhanVien = new JLabel("—");
    /** Danh sách dịch vụ. */
    private final JLabel danhSachDichVu = new JLabel("—");
    /** Danh sách hàng hóa. */
    private final JLabel danhSachHangHoa = new JLabel("—");

    /**
     * Khởi tạo màn hình tổng quan.
     * @param nhanVienBUS nhân viên xử lý nghiệp vụ
     * @param dichVuBUS thành phần quản lý dịch vụ
     * @param hangHoaBUS hàng hóa xử lý nghiệp vụ
     * @param boXuLy đối tượng điều phối tác vụ giao diện
     */
    public GD_TongQuan(NhanVienBUS nhanVienBUS, DichVuBUS dichVuBUS, HangHoaBUS hangHoaBUS, BoXuLyTacVuGiaoDien boXuLy) {
        super("Tổng quan quản lý", "", boXuLy);
        this.nhanVienBUS = nhanVienBUS;
        this.dichVuBUS = dichVuBUS;
        this.hangHoaBUS = hangHoaBUS;
        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 0));
        cards.add(taoTheThongKe("NHÂN VIÊN", danhSachNhanVien));
        cards.add(taoTheThongKe("DỊCH VỤ", danhSachDichVu));
        cards.add(taoTheThongKe("HÀNG CẦN BỔ SUNG", danhSachHangHoa));
        noiDung.add(cards, BorderLayout.NORTH);
        noiDung.add(taoThanhThaoTac(taoNut("Cập nhật số liệu", this::lamMoi)), BorderLayout.SOUTH);
    }

    /**
     * Tạo thẻ hiển thị một chỉ số tổng quan.
     * @param tieuDe tiêu đề
     * @param giaTri giá trị của trường
     * @return khung giao diện
     */
    private JPanel taoTheThongKe(String tieuDe, JLabel giaTri) {
        JPanel taoTheThongKe = new JPanel(new BorderLayout(0, 12));
        taoTheThongKe.setBorder(
                BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(220, 226, 232)),
                        BorderFactory.createEmptyBorder(22, 22, 22, 22)));
        taoTheThongKe.setBackground(Color.WHITE);
        taoTheThongKe.add(new JLabel(tieuDe), BorderLayout.NORTH);
        giaTri.setFont(new Font("Segoe UI", Font.BOLD, 38));
        giaTri.setForeground(new Color(13, 132, 124));
        taoTheThongKe.add(giaTri, BorderLayout.CENTER);
        return taoTheThongKe;
    }

    /** Cập nhật màn hình tổng quan theo dữ liệu hiện tại. */
    @Override
    public void lamMoi() {
        boXuLy.thucHien(this,
                () -> new long[] { nhanVienBUS.layDanhSachNhanVien().size(), dichVuBUS.danhSachDichVu().size(),
                        hangHoaBUS.danhSachHangHoa().stream().filter(HangHoa::canBoSung).count() },
                cacSoLuong -> {
                    danhSachNhanVien.setText(Long.toString(cacSoLuong[0]));
                    danhSachDichVu.setText(Long.toString(cacSoLuong[1]));
                    danhSachHangHoa.setText(Long.toString(cacSoLuong[2]));
                    trangThai.setText("Số liệu đã cập nhật.");
                });
    }
}
