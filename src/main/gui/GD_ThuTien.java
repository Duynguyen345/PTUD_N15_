package gui;

import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import bus.LeTanBUS;
import entity.*;
import util.DinhDangLeTan;

/**
 * Thu tiền (lễ tân kiêm thu ngân) — gộp 2 tab đúng như màn gốc:
 * Tab 1: 1 · Phí khám (đầu lượt)
 * Tab 2: 2 · Dịch vụ cuối lượt (chốt lượt)
 */
public final class GD_ThuTien extends ManHinhCoSo {
    /** Xử lý nghiệp vụ lễ tân. */
    private final LeTanBUS nghiepVu;
    /** Thao tác chuyển bệnh nhân đã thu phí sang lập phiếu. */
    private final Consumer<BenhNhan> khiChuyenLapPhieu;
    /** Các thẻ nội dung của màn hình. */
    private final JTabbedPane tabs = new JTabbedPane();

    // ===== TAB 1: Phí khám (đầu lượt) =====
    /** Ô nhập tìm bệnh nhân. */
    private final JTextField txtTimBN = new JTextField(32);
    /** Nhãn thông tin bệnh nhân. */
    private final JLabel lbThongTinBN = new JLabel("(chưa chọn)");
    /** Nhãn mức phí. */
    private final JLabel lbMucPhi = new JLabel("(chọn bệnh nhân để xem phí)");
    /** Hộp chọn hình thức phí. */
    private final JComboBox<String> cbbHinhThucPhi = new JComboBox<>(new String[] { "TIEN_MAT", "CHUYEN_KHOAN" });
    /** Ô nhập tiền khách đưa. */
    private final JTextField txtTienKhachDua = new JTextField(28);
    /** Nhãn tiền thừa phí. */
    private final JLabel lbTienThuaPhi = new JLabel(" ");
    /** Nút thu phí. */
    private final JButton btnThuPhi;
    /** Nút xem hóa đơn. */
    private final JButton btnXemHoaDon;
    /** Nút lập phiếu ngày. */
    private final JButton btnLapPhieuNgay;
    /** Nhãn hóa đơn phí. */
    private final JLabel lbHoaDonPhi = new JLabel(" ");
    /** Bệnh nhân. */
    private BenhNhan benhNhan;
    /** Đơn giá phí khám. */
    private BigDecimal donGiaPhiKham;
    /** Hóa đơn phí đã thu. */
    private HoaDonLeTan hoaDonPhiDaThu;

    // ===== TAB 2: Dịch vụ cuối lượt (chốt lượt) =====
    /** Mô hình phiếu. */
    private final DefaultTableModel modelPhieu = new DefaultTableModel(
            new Object[] { "Mã phiếu", "Bệnh nhân", "Ngày khám" }, 0) {
        /**
         * Giữ bảng ở chế độ chỉ đọc.
         * @param r chỉ số dòng
         * @param c chỉ số cột
         * @return false vì bảng chỉ dùng để xem
         */
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    /** Bảng phiếu. */
    private final JTable tablePhieu = new JTable(modelPhieu);
    /** Danh sách phiếu chờ. */
    private List<PhieuLeTan> dsPhieuCho = List.of();
    /** Mô hình dịch vụ. */
    private final DefaultTableModel modelDv = new DefaultTableModel(
            new Object[] { "Dịch vụ", "Đơn giá" }, 0) {
        /**
         * Giữ bảng ở chế độ chỉ đọc.
         * @param r chỉ số dòng
         * @param c chỉ số cột
         * @return false vì bảng chỉ dùng để xem
         */
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    /** Bảng dịch vụ. */
    private final JTable tableDv = new JTable(modelDv);
    /** Nhãn thông tin. */
    private final JLabel lbThongTin = new JLabel("(chưa chọn lượt khám)");
    /** Nhãn tổng. */
    private final JLabel lbTong = new JLabel("0 ₫");
    /** Hộp chọn hình thức dịch vụ. */
    private final JComboBox<String> cbbHinhThucDv = new JComboBox<>(new String[] { "TIEN_MAT", "CHUYEN_KHOAN" });
    /** Ô nhập tiền đưa dịch vụ. */
    private final JTextField txtTienDuaDv = new JTextField(20);
    /** Nhãn tiền thừa dịch vụ. */
    private final JLabel lbTienThuaDv = new JLabel(" ");
    /** Phiếu chọn. */
    private PhieuLeTan phieuChon;
    /** Tổng dịch vụ. */
    private BigDecimal tongDichVu = BigDecimal.ZERO;

    /**
     * Khởi tạo màn hình thu tiền.
     * @param nghiepVu đối tượng xử lý nghiệp vụ của màn hình
     * @param boXuLy đối tượng điều phối tác vụ giao diện
     */
    public GD_ThuTien(LeTanBUS nghiepVu, BoXuLyTacVuGiaoDien boXuLy) {
        this(nghiepVu, boXuLy, null, null);
    }

    /**
     * Khởi tạo màn hình thu tiền.
     * @param nghiepVu đối tượng xử lý nghiệp vụ của màn hình
     * @param boXuLy đối tượng điều phối tác vụ giao diện
     * @param bnBanDau bệnh nhân bản đầu
     * @param khiChuyenLapPhieu khi chuyển lập phiếu
     */
    public GD_ThuTien(LeTanBUS nghiepVu, BoXuLyTacVuGiaoDien boXuLy, BenhNhan bnBanDau,
            Consumer<BenhNhan> khiChuyenLapPhieu) {
        super("Thu tiền (lễ tân kiêm thu ngân)", "", boXuLy);
        this.nghiepVu = nghiepVu;
        this.khiChuyenLapPhieu = khiChuyenLapPhieu;
        this.benhNhan = bnBanDau;

        // ---------- TAB 1 ----------
        JPanel tabPhi = new JPanel(new BorderLayout());
        tabPhi.setBackground(Color.WHITE);
        tabPhi.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel formPhi = new JPanel(new GridBagLayout());
        formPhi.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 6, 8, 12);
        g.anchor = GridBagConstraints.WEST;

        txtTimBN.setToolTipText("BN... hoặc 090... hoặc 12 số CCCD");
        txtTimBN.addActionListener(e -> timBenhNhan());
        g.gridx = 0;
        g.gridy = 0;
        formPhi.add(new JLabel("Khách cũ (SĐT/CCCD/mã BN)"), g);
        g.gridx = 1;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        formPhi.add(txtTimBN, g);
        g.gridx = 2;
        g.weightx = 0;
        g.fill = GridBagConstraints.NONE;
        formPhi.add(taoNut("Tìm", this::timBenhNhan), g);

        lbThongTinBN.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lbMucPhi.setFont(new Font("Segoe UI", Font.BOLD, 14));

        g.gridx = 0;
        g.gridy = 1;
        formPhi.add(new JLabel("Bệnh nhân"), g);
        g.gridx = 1;
        g.gridwidth = 2;
        formPhi.add(lbThongTinBN, g);

        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 1;
        formPhi.add(new JLabel("Mức phí khám"), g);
        g.gridx = 1;
        g.gridwidth = 2;
        formPhi.add(lbMucPhi, g);

        g.gridx = 0;
        g.gridy = 3;
        g.gridwidth = 1;
        formPhi.add(new JLabel("Hình thức"), g);
        g.gridx = 1;
        cbbHinhThucPhi.setPreferredSize(new Dimension(180, 32));
        formPhi.add(cbbHinhThucPhi, g);

        g.gridx = 0;
        g.gridy = 4;
        formPhi.add(new JLabel("Tiền khách đưa"), g);
        g.gridx = 1;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        formPhi.add(txtTienKhachDua, g);

        g.gridx = 0;
        g.gridy = 5;
        g.gridwidth = 1;
        g.fill = GridBagConstraints.NONE;
        formPhi.add(new JLabel("Tiền thừa"), g);
        g.gridx = 1;
        g.gridwidth = 2;
        lbTienThuaPhi.setFont(new Font("Segoe UI", Font.BOLD, 14));
        formPhi.add(lbTienThuaPhi, g);

        btnThuPhi = taoNut("Thu phí khám", this::thuPhi);
        btnThuPhi.setBackground(new Color(19, 62, 102));
        btnThuPhi.setForeground(Color.WHITE);
        btnXemHoaDon = taoNut("Xem/In hóa đơn", this::xemHoaDonPhi);
        btnXemHoaDon.setEnabled(false);
        btnLapPhieuNgay = taoNut("Lập phiếu khám ngay →", this::sangLapPhieu);
        btnLapPhieuNgay.setVisible(false);

        JPanel hangNutPhi = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        hangNutPhi.setOpaque(false);
        hangNutPhi.add(btnThuPhi);
        hangNutPhi.add(btnXemHoaDon);
        hangNutPhi.add(btnLapPhieuNgay);
        hangNutPhi.add(lbHoaDonPhi);

        g.gridx = 0;
        g.gridy = 6;
        g.gridwidth = 3;
        formPhi.add(hangNutPhi, g);

        tabPhi.add(formPhi, BorderLayout.NORTH);

        cbbHinhThucPhi.addActionListener(e -> {
            if ("CHUYEN_KHOAN".equals(cbbHinhThucPhi.getSelectedItem()) && donGiaPhiKham != null)
                txtTienKhachDua.setText(donGiaPhiKham.toPlainString());
        });
        ganSuKienThayDoi(txtTienKhachDua, this::capNhatTienThuaPhi);

        // ---------- TAB 2 ----------
        JPanel tabDv = new JPanel(new BorderLayout(14, 10));
        tabDv.setBackground(Color.WHITE);
        tabDv.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel trai = new JPanel(new BorderLayout(0, 6));
        trai.setOpaque(false);
        trai.setPreferredSize(new Dimension(420, 0));
        JPanel dauTrai = new JPanel(new BorderLayout());
        dauTrai.setOpaque(false);
        JLabel nhanCho = new JLabel("Lượt khám đã HOAN_TAT — chờ thu");
        nhanCho.setFont(new Font("Segoe UI", Font.BOLD, 13));
        dauTrai.add(nhanCho, BorderLayout.WEST);
        dauTrai.add(taoNut("Tải lại", this::lamMoi), BorderLayout.EAST);
        trai.add(dauTrai, BorderLayout.NORTH);
        tablePhieu.setRowHeight(30);
        tablePhieu.setFillsViewportHeight(true);
        tablePhieu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablePhieu.getTableHeader().setReorderingAllowed(false);
        trai.add(new JScrollPane(tablePhieu), BorderLayout.CENTER);
        tabDv.add(trai, BorderLayout.WEST);

        JPanel phai = new JPanel(new BorderLayout(0, 8));
        phai.setOpaque(false);
        JLabel nhanCt = new JLabel("CHI TIẾT LƯỢT KHÁM");
        nhanCt.setFont(new Font("Segoe UI", Font.BOLD, 13));
        phai.add(nhanCt, BorderLayout.NORTH);
        tableDv.setRowHeight(30);
        tableDv.setFillsViewportHeight(true);
        tableDv.getTableHeader().setReorderingAllowed(false);
        phai.add(new JScrollPane(tableDv), BorderLayout.CENTER);

        JPanel formDv = new JPanel(new GridBagLayout());
        formDv.setOpaque(false);
        GridBagConstraints g2 = new GridBagConstraints();
        g2.insets = new Insets(5, 4, 5, 10);
        g2.anchor = GridBagConstraints.WEST;
        lbThongTin.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbTong.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lbTong.setForeground(new Color(19, 62, 102));

        g2.gridx = 0;
        g2.gridy = 0;
        g2.gridwidth = 2;
        formDv.add(lbThongTin, g2);

        g2.gridy = 1;
        g2.gridwidth = 1;
        formDv.add(new JLabel("TỔNG:"), g2);
        g2.gridx = 1;
        formDv.add(lbTong, g2);

        g2.gridx = 0;
        g2.gridy = 2;
        formDv.add(new JLabel("Hình thức"), g2);
        g2.gridx = 1;
        formDv.add(cbbHinhThucDv, g2);

        g2.gridx = 0;
        g2.gridy = 3;
        formDv.add(new JLabel("Tiền khách đưa"), g2);
        g2.gridx = 1;
        g2.fill = GridBagConstraints.HORIZONTAL;
        g2.weightx = 1;
        formDv.add(txtTienDuaDv, g2);

        g2.gridx = 0;
        g2.gridy = 4;
        g2.fill = GridBagConstraints.NONE;
        g2.weightx = 0;
        formDv.add(new JLabel("Tiền thừa"), g2);
        g2.gridx = 1;
        lbTienThuaDv.setFont(new Font("Segoe UI", Font.BOLD, 14));
        formDv.add(lbTienThuaDv, g2);

        g2.gridx = 0;
        g2.gridy = 5;
        g2.gridwidth = 2;
        JButton btnThanhToan = taoNut("Thanh toán & in hóa đơn", this::thanhToanDichVu);
        btnThanhToan.setBackground(new Color(19, 62, 102));
        btnThanhToan.setForeground(Color.WHITE);
        formDv.add(btnThanhToan, g2);

        phai.add(formDv, BorderLayout.SOUTH);
        tabDv.add(phai, BorderLayout.CENTER);

        tablePhieu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int r = tablePhieu.getSelectedRow();
                chonPhieu(r >= 0 && r < dsPhieuCho.size() ? dsPhieuCho.get(r) : null);
            }
        });
        cbbHinhThucDv.addActionListener(e -> {
            if ("CHUYEN_KHOAN".equals(cbbHinhThucDv.getSelectedItem()) && phieuChon != null)
                txtTienDuaDv.setText(tongDichVu.toPlainString());
        });
        ganSuKienThayDoi(txtTienDuaDv, this::capNhatTienThuaDv);

        tabs.addTab("1 · Phí khám (đầu lượt)", tabPhi);
        tabs.addTab("2 · Dịch vụ cuối lượt (chốt lượt)", tabDv);
        noiDung.add(tabs, BorderLayout.CENTER);
    }

    /**
     * Đăng ký cập nhật khi nội dung ô nhập thay đổi.
     * @param o j văn bản trường
     * @param xuLy xử lý
     */
    private static void ganSuKienThayDoi(JTextField o, Runnable xuLy) {
        o.getDocument().addDocumentListener(new DocumentListener() {
            /**
             * Cập nhật trạng thái sau khi thêm ký tự vào ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void insertUpdate(DocumentEvent e) {
                xuLy.run();
            }

            /**
             * Cập nhật trạng thái sau khi xóa ký tự khỏi ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void removeUpdate(DocumentEvent e) {
                xuLy.run();
            }

            /**
             * Xử lý thay đổi thuộc tính của văn bản trong ô nhập.
             * @param e sự kiện thay đổi văn bản
             */
            @Override
            public void changedUpdate(DocumentEvent e) {
                xuLy.run();
            }
        });
    }

    /** Tìm bệnh nhân. */
    private void timBenhNhan() {
        String tu = txtTimBN.getText().trim();
        if (tu.isEmpty()) {
            trangThai.setText("Nhập SĐT / CCCD / mã BN trước khi bấm Tìm.");
            return;
        }
        boXuLy.thucHien(this, () -> nghiepVu.timBenhNhan(tu), ds -> {
            if (ds.isEmpty()) {
                benhNhan = null;
                lbThongTinBN.setText("(không tìm thấy)");
                lbMucPhi.setText("(chọn bệnh nhân để xem phí)");
                btnXemHoaDon.setEnabled(false);
                btnLapPhieuNgay.setVisible(false);
                JOptionPane.showMessageDialog(this, "Không tìm thấy hồ sơ bệnh nhân phù hợp.",
                        "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            BenhNhan chon = ds.getFirst();
            if (ds.size() > 1) {
                BenhNhan luaChon = (BenhNhan) JOptionPane.showInputDialog(this,
                        "Chọn bệnh nhân:", "Nhiều kết quả phù hợp",
                        JOptionPane.PLAIN_MESSAGE, null, ds.toArray(), ds.getFirst());
                if (luaChon != null)
                    chon = luaChon;
            }
            ganBenhNhan(chon);
        });
    }

    /**
     * Gán bệnh nhân.
     * @param bn bệnh nhân
     */
    private void ganBenhNhan(BenhNhan bn) {
        benhNhan = bn;
        txtTimBN.setText(bn.soDienThoai());
        lbThongTinBN.setText(bn.maBenhNhan() + " - " + bn.hoTen()
                + (bn.cccd() != null ? " · CCCD " + bn.cccd() : ""));
        lbMucPhi.setText(donGiaPhiKham == null ? "—" : DinhDangLeTan.tien(donGiaPhiKham));
        txtTienKhachDua.setText("");
        lbTienThuaPhi.setText(" ");
        boXuLy.thucHien(this, () -> nghiepVu.phiChuaDung(bn.maBenhNhan()), hd -> {
            hoaDonPhiDaThu = hd;
            if (hd != null) {
                lbHoaDonPhi.setText("Đã có phí khám " + hd.maHoaDon() + " chưa dùng.");
                btnXemHoaDon.setEnabled(true);
                btnLapPhieuNgay.setVisible(true);
            } else {
                lbHoaDonPhi.setText(" ");
                btnXemHoaDon.setEnabled(false);
                btnLapPhieuNgay.setVisible(false);
            }
        });
    }

    /** Cập nhật tiền thừa phí. */
    private void capNhatTienThuaPhi() {
        if (donGiaPhiKham == null)
            return;
        try {
            BigDecimal dua = new BigDecimal(txtTienKhachDua.getText().trim());
            lbTienThuaPhi.setText(DinhDangLeTan.tien(dua.subtract(donGiaPhiKham)));
        } catch (Exception ex) {
            lbTienThuaPhi.setText(" ");
        }
    }

    /** Thu phí cho bệnh nhân đang chọn và cập nhật hóa đơn tại quầy. */
    private void thuPhi() {
        if (benhNhan == null)
            throw new IllegalArgumentException("Tìm và chọn bệnh nhân trước khi thu phí.");
        HinhThucThanhToan ht = HinhThucThanhToan.valueOf((String) cbbHinhThucPhi.getSelectedItem());
        String ma = benhNhan.maBenhNhan();
        String tien = txtTienKhachDua.getText();
        boXuLy.thucHien(this, () -> nghiepVu.thuPhi(ma, ht, tien), hd -> {
            hoaDonPhiDaThu = hd;
            lbHoaDonPhi.setText("Đã thu: " + hd.maHoaDon() + " - " + DinhDangLeTan.tien(hd.tongTien()));
            btnXemHoaDon.setEnabled(true);
            btnLapPhieuNgay.setVisible(true);
            trangThai.setText("Đã thu phí khám " + hd.maHoaDon() + ". Bấm 'Lập phiếu khám ngay →' để xếp hàng chờ.");
            JOptionPane.showMessageDialog(this,
                    "Thu phí thành công " + hd.maHoaDon() + ".\nBấm 'Lập phiếu khám ngay →' để xếp phòng khám.",
                    "Hoàn tất", JOptionPane.INFORMATION_MESSAGE);
        });
    }

    /** Xem hóa đơn phí. */
    private void xemHoaDonPhi() {
        if (hoaDonPhiDaThu == null)
            return;
        InChungTuLeTan.xemVaIn(this, "Hóa đơn phí khám " + hoaDonPhiDaThu.maHoaDon(),
                noiDungHoaDon(hoaDonPhiDaThu));
    }

    /** Chuyển bệnh nhân vừa thu phí sang màn hình lập phiếu. */
    private void sangLapPhieu() {
        if (benhNhan != null && khiChuyenLapPhieu != null)
            khiChuyenLapPhieu.accept(benhNhan);
    }

    /**
     * Chọn phiếu.
     * @param p phiếu khám tại quầy
     */
    private void chonPhieu(PhieuLeTan p) {
        phieuChon = p;
        modelDv.setRowCount(0);
        tongDichVu = BigDecimal.ZERO;
        lbTong.setText("0 ₫");
        txtTienDuaDv.setText("");
        lbTienThuaDv.setText(" ");
        if (p == null) {
            lbThongTin.setText("(chưa chọn lượt khám)");
            return;
        }
        lbThongTin.setText(p.maPhieuKham() + " - " + p.tenBenhNhan() + " - " + ngay(p.ngayKham()));
        boXuLy.thucHien(this, () -> nghiepVu.dichVuTheoPhieu(p.maPhieuKham()), ds -> {
            for (DichVuThanhToan dv : ds) {
                modelDv.addRow(new Object[] { dv.tenDichVu(), DinhDangLeTan.tien(dv.donGia()) });
                tongDichVu = tongDichVu.add(dv.donGia());
            }
            lbTong.setText(DinhDangLeTan.tien(tongDichVu));
        });
    }

    /** Cập nhật tiền thừa dịch vụ. */
    private void capNhatTienThuaDv() {
        try {
            BigDecimal dua = new BigDecimal(txtTienDuaDv.getText().trim());
            lbTienThuaDv.setText(DinhDangLeTan.tien(dua.subtract(tongDichVu)));
        } catch (Exception ex) {
            lbTienThuaDv.setText(" ");
        }
    }

    /** Ghi hóa đơn dịch vụ và cập nhật trạng thái thanh toán của lượt khám. */
    private void thanhToanDichVu() {
        if (phieuChon == null)
            throw new IllegalArgumentException("Chọn lượt khám đã hoàn tất ở bảng bên trái.");
        if (!xacNhan("Thanh toán " + DinhDangLeTan.tien(tongDichVu) + " cho lượt khám "
                + phieuChon.maPhieuKham() + "?"))
            return;
        String ma = phieuChon.maPhieuKham();
        HinhThucThanhToan ht = HinhThucThanhToan.valueOf((String) cbbHinhThucDv.getSelectedItem());
        String tien = txtTienDuaDv.getText();
        boXuLy.thucHien(this, () -> nghiepVu.thanhToanDichVu(ma, ht, tien), hd -> {
            InChungTuLeTan.xemVaIn(this, "Hóa đơn dịch vụ " + hd.maHoaDon(), noiDungHoaDon(hd));
            lamMoi();
            trangThai.setText("Đã thanh toán hóa đơn " + hd.maHoaDon() + ".");
        });
    }

    /**
     * Ghép thông tin hóa đơn thành nội dung xem trước hoặc in.
     * @param hd hóa đơn tại quầy
     * @return chuỗi nội dung hóa đơn
     */
    static String noiDungHoaDon(HoaDonLeTan hd) {
        return """
                NHA KHOA SÀI GÒN — DentistClinic
                HÓA ĐƠN %s
                — — — — — — — — — — — — — — — — — — —
                Mã HĐ:        %s
                Bệnh nhân:    %s · %s
                Ngày thu:     %s
                Hình thức:    %s
                Tổng tiền:    %s
                Khách đưa:    %s
                Tiền thừa:    %s
                Thu ngân:     %s
                """.formatted(hd.laPhiKham() ? "PHÍ KHÁM BAN ĐẦU" : "THANH TOÁN DỊCH VỤ",
                hd.maHoaDon(), hd.maBenhNhan(), hd.tenBenhNhan(), DinhDangLeTan.gio(hd.ngayThu()),
                hd.hinhThuc(), DinhDangLeTan.tien(hd.tongTien()),
                DinhDangLeTan.tien(hd.tienKhachDua()), DinhDangLeTan.tien(hd.tienThua()),
                hd.maNhanVien());
    }

    /**
     * Dữ liệu nạp cho màn hình thu phí và thanh toán dịch vụ.
     * @param mucPhi mức phí
     * @param phieuCho phiếu chờ
     * @param phiChuaDung phí chưa dùng
     */
    private record DuLieuThuTien(BigDecimal mucPhi, List<PhieuLeTan> phieuCho, HoaDonLeTan phiChuaDung) {
    }

    /** Cập nhật màn hình thu tiền theo dữ liệu hiện tại. */
    @Override
    public void lamMoi() {
        BenhNhan bnHienTai = benhNhan;
        boXuLy.thucHien(this, () -> new DuLieuThuTien(
                nghiepVu.mucPhiKham(),
                nghiepVu.phieuChoThanhToan(),
                bnHienTai == null ? null : nghiepVu.phiChuaDung(bnHienTai.maBenhNhan())), d -> {
            donGiaPhiKham = d.mucPhi();
            dsPhieuCho = List.copyOf(d.phieuCho());
            modelPhieu.setRowCount(0);
            for (PhieuLeTan p : dsPhieuCho)
                modelPhieu.addRow(new Object[] { p.maPhieuKham(), p.tenBenhNhan(), ngay(p.ngayKham()) });
            if (!dsPhieuCho.isEmpty()) {
                tablePhieu.setRowSelectionInterval(0, 0);
            } else {
                chonPhieu(null);
                lbThongTin.setText("(không có lượt khám nào chờ thanh toán)");
            }
            if (bnHienTai != null) {
                txtTimBN.setText(bnHienTai.soDienThoai());
                lbThongTinBN.setText(bnHienTai.maBenhNhan() + " - " + bnHienTai.hoTen());
                lbMucPhi.setText(DinhDangLeTan.tien(donGiaPhiKham));
                hoaDonPhiDaThu = d.phiChuaDung();
                btnXemHoaDon.setEnabled(hoaDonPhiDaThu != null);
                btnLapPhieuNgay.setVisible(hoaDonPhiDaThu != null);
                lbHoaDonPhi.setText(hoaDonPhiDaThu == null ? " "
                        : "Phí khám đã được thu (" + hoaDonPhiDaThu.maHoaDon() + ") — có thể lập phiếu.");
            } else {
                lbMucPhi.setText("(chọn bệnh nhân để xem phí)");
            }
            trangThai.setText(" ");
        });
    }
}

