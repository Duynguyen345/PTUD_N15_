package gui;

import java.awt.*;
import javax.swing.*;
import bus.NhanVienBUS;
import entity.*;

/** Tra cứu, tạo và cập nhật hồ sơ nhân viên trên Swing. */
public final class GD_NhanVien extends ManHinhCoSo {
    /** Xử lý nghiệp vụ nhân viên. */
    private final NhanVienBUS nghiepVu;
    /** Bảng nhân viên của phòng khám. */
    private final BangDuLieu<NhanVien> bang;
    /** Mã định danh của mục. */
    private final JTextField ma = new JTextField();
    /** Ô nhập tên. */
    private final JTextField ten = new JTextField();
    /** Ô nhập số điện thoại. */
    private final JTextField soDienThoai = new JTextField();
    /** Ô nhập ngày sinh. */
    private final JTextField ngaySinh = new JTextField();
    /** Ô nhập cCCD. */
    private final JTextField cccd = new JTextField();
    /** Hộp chọn chức vụ. */
    private final JComboBox<ChucVu> chucVu = new JComboBox<>(ChucVu.values());
    /** Giới tính ghi trên hồ sơ. */
    private final JComboBox<String> gioiTinh = new JComboBox<>(new String[] { "Nam", "Nữ", "Chưa cung cấp" });
    /** Đang làm việc. */
    private final JCheckBox dangLamViec = new JCheckBox("Đang làm việc", true);
    /** Ô nhập từ khóa để lọc bảng. */
    private final JTextField oTimKiem = new JTextField(24);

    /**
     * Khởi tạo màn hình nhân viên.
     * @param nghiepVu đối tượng xử lý nghiệp vụ của màn hình
     * @param boXuLy đối tượng điều phối tác vụ giao diện
     */
    public GD_NhanVien(NhanVienBUS nghiepVu, BoXuLyTacVuGiaoDien boXuLy) {
        super("Nhân viên", "Quản lý hồ sơ, chức vụ và trạng thái làm việc", boXuLy);
        this.nghiepVu = nghiepVu;
        ma.setEditable(false);
        bang = new BangDuLieu<>(
                new String[] { "Mã NV", "Họ tên", "Điện thoại", "Ngày sinh", "Chức vụ", "Làm việc" },
                n -> new Object[] { n.getMaNhanVien(), n.getHoTen(), n.getSoDienThoai(),
                        ngay(n.getNgaySinh()), n.getChucVu(), n.isConLamViec() ? "Đang làm" : "Đã nghỉ" });
        bang.ganTimKiem(oTimKiem,
                n -> new String[] { n.getMaNhanVien(), n.getHoTen(), n.getSoDienThoai(), n.getCccd() });
        oTimKiem.setToolTipText("Tìm theo mã nhân viên, họ tên, số điện thoại hoặc CCCD.");
        JPanel thanhCongCu = taoThanhThaoTac(taoNut("Tìm kiếm", this::timKiem),
                taoNut("Xóa tìm kiếm", this::lamMoi));
        thanhCongCu.add(new JLabel("Từ khóa:"));
        thanhCongCu.add(oTimKiem);
        oTimKiem.addActionListener(suKien -> timKiem());
        noiDung.add(thanhCongCu, BorderLayout.NORTH);
        noiDung.add(bang, BorderLayout.CENTER);
        JPanel vungPhai = new JPanel(new BorderLayout());
        vungPhai.add(taoBieuMau(
                new String[] { "Mã tự động", "Họ tên *", "Số điện thoại *", "Ngày sinh *", "Giới tính",
                        "CCCD", "Chức vụ", "Trạng thái" },
                ma, ten, soDienThoai, ngaySinh, gioiTinh, cccd, chucVu, dangLamViec), BorderLayout.NORTH);
        vungPhai.add(taoThanhThaoTac(taoNut("Thêm", () -> luu(true)), taoNut("Cập nhật", () -> luu(false)),
                taoNut("Xóa", this::xoa), taoNut("Làm mới", this::xoaBieuMau)), BorderLayout.SOUTH);
        noiDung.add(vungPhai, BorderLayout.EAST);
        bang.khiChonDong(n -> {
            ma.setText(n.getMaNhanVien());
            ten.setText(n.getHoTen());
            soDienThoai.setText(n.getSoDienThoai());
            ngaySinh.setText(ngay(n.getNgaySinh()));
            cccd.setText(n.getCccd());
            chucVu.setSelectedItem(n.getChucVu());
            gioiTinh.setSelectedIndex(n.getGioiTinh() == null ? 2 : n.getGioiTinh() ? 0 : 1);
            dangLamViec.setSelected(n.isConLamViec());
        });
        ngaySinh.setToolTipText("dd/MM/yyyy, nhân viên từ đủ 18 tuổi");
    }

    /**
     * Lưu nhân viên.
     * @param themMoi tạo bản ghi mới khi đúng
     */
    private void luu(boolean themMoi) {
        String khoa = themMoi ? null : bang.layDongDangChon().getMaNhanVien();
        NhanVien giaTri = new NhanVien(khoa, ten.getText(), soDienThoai.getText(), ngay(ngaySinh.getText()),
                gioiTinh.getSelectedIndex() == 2 ? null : gioiTinh.getSelectedIndex() == 0, cccd.getText(),
                (ChucVu) chucVu.getSelectedItem(), dangLamViec.isSelected());
        boXuLy.thucHien(this, () -> {
            nghiepVu.luuNhanVien(giaTri, themMoi);
            return true;
        }, ok -> {
            lamMoi();
            trangThai.setText("Đã lưu nhân viên. Nhập từ khóa để tìm lại.");
        });
    }

    /** Xóa nhân viên. */
    private void xoa() {
        NhanVien layDongDangChon = bang.layDongDangChon();
        if (!xacNhan("Xóa nhân viên " + layDongDangChon.getHoTen()
                + "? Nhân viên có dữ liệu liên quan sẽ không được xóa."))
            return;
        boXuLy.thucHien(this, () -> {
            nghiepVu.xoaNhanVien(layDongDangChon.getMaNhanVien());
            return true;
        }, ok -> {
            lamMoi();
            trangThai.setText("Đã xóa nhân viên. Nhập từ khóa để tìm lại.");
        });
    }

    /** Đặt lại các trường nhập trên biểu mẫu. */
    private void xoaBieuMau() {
        ma.setText("");
        ten.setText("");
        soDienThoai.setText("");
        ngaySinh.setText("");
        cccd.setText("");
        chucVu.setSelectedIndex(0);
        gioiTinh.setSelectedIndex(0);
        dangLamViec.setSelected(true);
        bang.boChonDong();
    }

    /** Lọc nhân viên. */
    private void timKiem() {
        bang.capNhatDuLieu(java.util.List.of());
        xoaBieuMau();
        if (oTimKiem.getText().isBlank()) {
            trangThai.setText("Nhập từ khóa trước khi tìm kiếm.");
            return;
        }
        boXuLy.thucHien(this, nghiepVu::layDanhSachNhanVien, cacDong -> {
            bang.capNhatDuLieu(cacDong);
            trangThai.setText(bang.soDongHienThi() + " kết quả. Chọn một dòng để cập nhật.");
        });
    }

    /** Cập nhật màn hình nhân viên theo dữ liệu hiện tại. */
    @Override
    public void lamMoi() {
        oTimKiem.setText("");
        bang.capNhatDuLieu(java.util.List.of());
        xoaBieuMau();
        trangThai.setText("Chưa tìm kiếm. Nhập từ khóa rồi bấm Tìm kiếm hoặc Enter.");
    }
}
