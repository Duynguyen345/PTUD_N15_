package gui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import bus.TaiKhoanBUS;
import entity.*;

/** Chọn nhân viên để cấp tài khoản và quản lý trạng thái đăng nhập. */
public final class GD_TaiKhoan extends ManHinhCoSo {
    /** Xử lý nghiệp vụ tài khoản. */
    private final TaiKhoanBUS nghiepVu;
    /** Bảng tài khoản đăng nhập của nhân viên. */
    private final BangDuLieu<TaiKhoan> bang;
    /** Hộp chọn nhân viên. */
    private final JComboBox<NhanVien> nhanVien = new JComboBox<>();
    /** Ô nhập mã tài khoản. */
    private final JTextField maTaiKhoan = new JTextField("Hệ thống tự cấp khi tạo");
    /** Thông tin xác thực của tài khoản. */
    private final JPasswordField matKhau = new JPasswordField();
    /** Ô nhập từ khóa để lọc bảng. */
    private final JTextField oTimKiem = new JTextField(20);
    /** Ô tìm nhân viên khi cấp tài khoản. */
    private final JTextField oTimNhanVien = new JTextField();

    /**
     * Khởi tạo màn hình tài khoản.
     * @param nghiepVu đối tượng xử lý nghiệp vụ của màn hình
     * @param boXuLy đối tượng điều phối tác vụ giao diện
     */
    public GD_TaiKhoan(TaiKhoanBUS nghiepVu, BoXuLyTacVuGiaoDien boXuLy) {
        super("Tài khoản", "Mỗi nhân viên có một tài khoản. Quyền truy cập lấy từ chức vụ.",
                boXuLy);
        this.nghiepVu = nghiepVu;
        maTaiKhoan.setEditable(false);
        bang = new BangDuLieu<>(new String[] { "Mã tài khoản", "Mã nhân viên", "Trạng thái" },
                t -> new Object[] { t.getMaTaiKhoan(), t.getMaNhanVien(), t.getTrangThai() });
        bang.khiChonDong(t -> maTaiKhoan.setText(t.getMaTaiKhoan()));
        bang.ganTimKiem(oTimKiem);
        JPanel thanhCongCu = taoThanhThaoTac(taoNut("Tìm kiếm", this::timKiem),
                taoNut("Xóa tìm kiếm", this::lamMoi), taoNut("Khóa / Mở tài khoản", this::doiTrangThai));
        thanhCongCu.add(new JLabel("Mã TK/NV:"));
        thanhCongCu.add(oTimKiem);
        oTimKiem.addActionListener(suKien -> timKiem());
        noiDung.add(thanhCongCu, BorderLayout.NORTH);
        noiDung.add(bang, BorderLayout.CENTER);
        JPanel vungPhai = new JPanel(new BorderLayout(0, 16));
        vungPhai.add(
                taoBieuMau(new String[] { "Tìm mã/tên NV", "", "Nhân viên", "Mã tự sinh", "Mật khẩu mới" },
                        oTimNhanVien, taoNut("Tìm nhân viên", this::timNhanVien), nhanVien, maTaiKhoan,
                        matKhau),
                BorderLayout.NORTH);
        vungPhai.add(taoThanhThaoTac(taoNut("Tạo tài khoản", this::taoTaiKhoan)), BorderLayout.SOUTH);
        noiDung.add(vungPhai, BorderLayout.EAST);
        oTimNhanVien.addActionListener(suKien -> timNhanVien());
        oTimNhanVien.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            /** Xóa lựa chọn. */
            private void xoaLuaChon() {
                nhanVien.removeAllItems();
            }

            /**
             * Cập nhật trạng thái sau khi thêm ký tự vào ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                xoaLuaChon();
            }

            /**
             * Cập nhật trạng thái sau khi xóa ký tự khỏi ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                xoaLuaChon();
            }

            /**
             * Xử lý thay đổi thuộc tính của văn bản trong ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                xoaLuaChon();
            }
        });
    }

    /** Lọc tài khoản. */
    private void timKiem() {
        bang.capNhatDuLieu(List.of());
        if (oTimKiem.getText().isBlank()) {
            trangThai.setText("Nhập mã tài khoản hoặc mã nhân viên trước khi tìm kiếm.");
            return;
        }
        boXuLy.thucHien(this, nghiepVu::danhSachTaiKhoan, cacDong -> {
            bang.capNhatDuLieu(cacDong);
            trangThai.setText(bang.soDongHienThi() + " kết quả tìm kiếm.");
        });
    }

    /** Tìm nhân viên. */
    private void timNhanVien() {
        nhanVien.removeAllItems();
        String tuKhoa = oTimNhanVien.getText().trim().toLowerCase(java.util.Locale.ROOT);
        if (tuKhoa.isEmpty()) {
            trangThai.setText("Nhập mã hoặc tên nhân viên cần tạo tài khoản.");
            return;
        }
        boXuLy.thucHien(this, () -> nghiepVu.timNhanVienChuaCoTaiKhoan(tuKhoa), cacNhanVien -> {
            cacNhanVien.forEach(nhanVien::addItem);
            trangThai.setText(
                    nhanVien.getItemCount() + " nhân viên phù hợp, đang làm việc và chưa có tài khoản.");
        });
    }

    /** Tạo tài khoản. */
    private void taoTaiKhoan() {
        NhanVien layDongDangChon = (NhanVien) nhanVien.getSelectedItem();
        if (layDongDangChon == null)
            throw new IllegalArgumentException("Không có nhân viên đang làm việc chưa có tài khoản.");
        char[] matKhauNhap = matKhau.getPassword();
        matKhau.setText("");
        boXuLy.thucHien(this, () -> nghiepVu.taoTaiKhoan(layDongDangChon.getMaNhanVien(), matKhauNhap),
                ma -> {
                    maTaiKhoan.setText(ma);
                    JOptionPane.showMessageDialog(this,
                            "Đã tạo tài khoản: " + ma + "\nDùng mã này và mật khẩu để đăng nhập.",
                            "Mã tài khoản được cấp", JOptionPane.INFORMATION_MESSAGE);
                    lamMoi();
                });
    }

    /** Cập nhật trạng thái của bản ghi được chọn. */
    private void doiTrangThai() {
        TaiKhoan layDongDangChon = bang.layDongDangChon();
        if (!xacNhan("Đổi trạng thái tài khoản " + layDongDangChon.getMaTaiKhoan() + "?"))
            return;
        boXuLy.thucHien(this, () -> {
            nghiepVu.doiTrangThaiTaiKhoan(layDongDangChon);
            return true;
        }, ok -> {
            lamMoi();
            trangThai.setText("Đã cập nhật trạng thái. Nhập từ khóa để tìm lại.");
        });
    }

    /** Cập nhật màn hình tài khoản theo dữ liệu hiện tại. */
    @Override
    public void lamMoi() {
        oTimKiem.setText("");
        oTimNhanVien.setText("");
        bang.capNhatDuLieu(List.of());
        nhanVien.removeAllItems();
        maTaiKhoan.setText("Hệ thống tự cấp khi tạo");
        matKhau.setText("");
        trangThai.setText("Chưa tìm kiếm. Nhập mã rồi bấm Tìm kiếm hoặc Enter.");
    }
}
