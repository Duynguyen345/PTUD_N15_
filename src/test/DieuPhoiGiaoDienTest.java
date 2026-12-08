

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import bus.*;
import dao.*;
import gui.*;
import util.BoBamMatKhau;

/** Kiểm thử Swing thật: đăng nhập, quyền menu, gọi số, tra cứu và ảnh kiểm tra trong thư mục build. */
class DieuPhoiGiaoDienTest {
    /**
     * Các đối tượng dùng chung cho kịch bản kiểm thử giao diện.
     * @param phien bộ quản lý phiên và quyền của nhân viên
     * @param dangNhap đăng nhập
     * @param dieuPhoi điều phối
     * @param traCuu tra cứu
     * @param nhanSu nhân sử
     * @param taiKhoan tài khoản
     * @param danhMuc danh mục
     * @param hangHoa hàng hóa
     * @param baoCao báo cáo
     */
    private record BoCanh(QuanLyPhienDangNhap phien, DangNhapBUS dangNhap, DieuPhoiBUS dieuPhoi,
            TraCuuHoSoBUS traCuu, NhanVienBUS nhanSu, TaiKhoanBUS taiKhoan, DichVuBUS danhMuc, HangHoaBUS hangHoa, BaoCaoBUS baoCao) { }

    /**
     * Khởi tạo các đối tượng và dữ liệu dùng chung cho kịch bản giao diện.
     * @return bối cảnh
     */
    private BoCanh taoBoCanh() {
        var bam = new BoBamMatKhau();
        var dao = BoDAO.duLieuMau(bam);
        var phien = new QuanLyPhienDangNhap(dao.dangNhap());
        Clock dongHo = Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"));
        var dieuPhoiDAO = new DieuPhoiDuLieuMauDAO(LocalDate.now(dongHo));
        return new BoCanh(phien, new DangNhapBUS(dao.dangNhap(), bam, phien), new DieuPhoiBUS(dieuPhoiDAO, phien, dongHo),
                new TraCuuHoSoBUS(dieuPhoiDAO, phien), new NhanVienBUS(dao.nhanVien(), phien), new TaiKhoanBUS(dao.taiKhoan(), phien, bam),
                new DichVuBUS(dao.dichVu(), phien), new HangHoaBUS(dao.hangHoa(), phien), new BaoCaoBUS(dao.baoCao(), phien));
    }

    /**
     * Tạo cửa sổ chính với bộ nghiệp vụ dùng cho kiểm thử.
     * @param boCanh bối cảnh
     * @return màn hình chính
     */
    private GD_Chinh taoKhung(BoCanh boCanh) {
        GD_Chinh win = new GD_Chinh(boCanh.dangNhap(), boCanh.phien(), boCanh.nhanSu(), boCanh.taiKhoan(), boCanh.danhMuc(), boCanh.hangHoa(),
                boCanh.baoCao(), boCanh.dieuPhoi(), boCanh.traCuu(), null);
        win.addNotify();
        win.validate();
        return win;
    }

    /** Kiểm tra phụ tá đăng nhập, gọi số và xem trạng thái phòng. */
    @Test
    void phuTaDangNhapGoiSoVaXemPhong() throws Exception {
        BoCanh boCanh = taoBoCanh();
        AtomicReference<GD_Chinh> thamChieu = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception loi) { throw new RuntimeException(loi); }
            GD_Chinh win = taoKhung(boCanh);
            thamChieu.set(win);
            chupAnh(win, "01_dang_nhap.png");
            cacThanhPhan(win, JTextField.class).stream().filter(t -> !(t instanceof JPasswordField)).findFirst().orElseThrow().setText("TK2601010004");
            cacThanhPhan(win, JPasswordField.class).getFirst().setText("123456");
            nut(win, "Đăng nhập").doClick();
        });
        GD_Chinh win = thamChieu.get();
        try {
            cho(() -> cacThanhPhan(win, JTable.class).stream().anyMatch(t -> t.isEnabled() && t.getRowCount() == 4));
            SwingUtilities.invokeAndWait(() -> {
                assertFalse(coNut(win, "Tra cứu hồ sơ"));
                assertFalse(coNut(win, "Nhân viên"));
                nut(win, "Gọi số tiếp theo").doClick();
            });
            cho(() -> cacThanhPhan(win, JTable.class).stream().anyMatch(t -> t.isEnabled() && t.getValueAt(0, 5).toString().equals("Đang gọi")));
            SwingUtilities.invokeAndWait(() -> {
                JTable tbl = cacThanhPhan(win, JTable.class).getFirst();
                tbl.setRowSelectionInterval(0, 0);
                assertTrue(nut(win, "Xác nhận vào khám").isEnabled());
                assertFalse(nut(win, "Gọi số tiếp theo").isEnabled());
                chupAnh(win, "02_hang_cho.png");
                nut(win, "Phòng nhận bệnh").doClick();
            });
            cho(() -> cacThanhPhan(win, JTable.class).stream().anyMatch(t -> t.isEnabled() && t.getRowCount() == 3));
            SwingUtilities.invokeAndWait(() -> chupAnh(win, "03_phong_nhan_benh.png"));
            AtomicReference<GD_BangGoiSo> bangSo = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                var bang = new GD_BangGoiSo(boCanh.dieuPhoi());
                bang.addNotify(); bang.validate(); bangSo.set(bang);
            });
            try {
                cho(() -> cacThanhPhan(bangSo.get(), JLabel.class).stream().anyMatch(l -> "001".equals(l.getText())));
                SwingUtilities.invokeAndWait(() -> {
                    assertTrue(cacThanhPhan(bangSo.get(), JLabel.class).stream().noneMatch(l -> l.getText().contains("Nguyễn Minh Châu")));
                    chupAnh(bangSo.get(), "05_bang_goi_so.png");
                });
            } finally { SwingUtilities.invokeAndWait(bangSo.get()::dispose); }
        } finally { SwingUtilities.invokeAndWait(win::dispose); }
    }

    /** Kiểm tra quyền tra cứu của lễ tân và các nút điều phối theo vai trò bác sĩ. */
    @Test
    void leTanTraCuuHoSoVaBacSiKhongCoNutDieuPhoi() throws Exception {
        BoCanh boCanh = taoBoCanh();
        AtomicReference<JFrame> thamChieu = new AtomicReference<>();
        boCanh.dangNhap().dangNhap("TK2601010002", "123456".toCharArray());
        SwingUtilities.invokeAndWait(() -> {
            JFrame win = new JFrame(); win.setSize(1380, 820);
            GD_TraCuuHoSo pnl = new GD_TraCuuHoSo(boCanh.traCuu(), new BoXuLyTacVuGiaoDien());
            win.setContentPane(pnl); win.addNotify(); win.validate(); thamChieu.set(win); pnl.lamMoi();
            cacThanhPhan(win, JTextField.class).getFirst().setText("nguyen minh chau");
            nut(win, "Tìm hồ sơ").doClick();
        });
        JFrame win = thamChieu.get();
        try {
            cho(() -> cacThanhPhan(win, JTable.class).getFirst().getRowCount() == 1 && cacThanhPhan(win, JTable.class).getFirst().isEnabled());
            SwingUtilities.invokeAndWait(() -> cacThanhPhan(win, JTable.class).getFirst().setRowSelectionInterval(0, 0));
            cho(() -> cacThanhPhan(win, JTable.class).get(1).isEnabled() && cacThanhPhan(win, JTable.class).get(1).getRowCount() == 3);
            SwingUtilities.invokeAndWait(() -> {
                cacThanhPhan(win, JTable.class).get(1).setRowSelectionInterval(1, 1);
                assertTrue(cacThanhPhan(win, JTextArea.class).stream().anyMatch(t -> t.getText().contains("Penicillin")));
                assertTrue(cacThanhPhan(win, JTextArea.class).stream().anyMatch(t -> t.getText().contains("Kiểm tra sau điều trị")));
                chupAnh(win, "04_tra_cuu_ho_so.png");
                cacThanhPhan(win, JTextField.class).getFirst().setText("khong co");
                assertEquals(0, cacThanhPhan(win, JTable.class).getFirst().getRowCount());
                assertTrue(cacThanhPhan(win, JTextArea.class).stream().allMatch(t -> t.getText().isEmpty()));
                nut(win, "Tìm hồ sơ").doClick();
            });
            cho(() -> cacThanhPhan(win, JLabel.class).stream().anyMatch(l -> l.getText().equals("Không tìm thấy hồ sơ phù hợp.")));
        } finally { SwingUtilities.invokeAndWait(win::dispose); }
        boCanh.dangNhap().dangNhap("TK2601010003", "123456".toCharArray());
        SwingUtilities.invokeAndWait(() -> {
            GD_HangCho pnl = new GD_HangCho(boCanh.dieuPhoi(), false, new BoXuLyTacVuGiaoDien(), () -> { });
            assertFalse(coNut(pnl, "Gọi số tiếp theo"));
            assertFalse(coNut(pnl, "Xác nhận vào khám"));
        });
    }

    /**
     * Kiểm tra trong màn hình có nút với nhãn cần tìm.
     * @param goc thành phần gốc
     * @param nhan nhãn hiển thị
     * @return true nếu tìm thấy nút
     */
    private boolean coNut(Component goc, String nhan) { return cacThanhPhan(goc, JButton.class).stream().anyMatch(b -> nhan.equals(b.getText())); }

    /**
     * Tìm nút theo nhãn để mô phỏng thao tác người dùng.
     * @param goc thành phần gốc
     * @param nhan nhãn hiển thị
     * @return nút thao tác
     */
    private JButton nut(Component goc, String nhan) { return cacThanhPhan(goc, JButton.class).stream().filter(b -> nhan.equals(b.getText())).findFirst().orElseThrow(); }

    /**
     * Duyệt cây giao diện và thu thập các thành phần đúng kiểu.
     * @param <T> kiểu thành phần giao diện cần tìm
     * @param goc thành phần gốc
     * @param loai loại
     * @return các thành phần khớp kiểu trong cây giao diện
     */
    private <T> List<T> cacThanhPhan(Component goc, Class<T> loai) {
        List<T> ketQua = new ArrayList<>();
        if (loai.isInstance(goc)) ketQua.add(loai.cast(goc));
        if (goc instanceof Container vung) for (Component con : vung.getComponents()) ketQua.addAll(cacThanhPhan(con, loai));
        return ketQua;
    }

    /**
     * Chờ điều kiện kiểm thử được thỏa mãn.
     * @param dieuKien điều kiện
     */
    private void cho(BooleanSupplier dieuKien) throws Exception {
        long han = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        while (System.nanoTime() < han) {
            AtomicReference<Boolean> xong = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> xong.set(dieuKien.getAsBoolean()));
            if (xong.get()) return;
            Thread.sleep(25);
        }
        fail("Hết thời gian chờ Swing.");
    }

    /**
     * Ghi ảnh màn hình của bước kiểm thử để đối chiếu.
     * @param win cửa sổ đang kiểm thử
     * @param ten tên hiển thị
     */
    private void chupAnh(JFrame win, String ten) {
        try {
            win.validate();
            Container pnl = win.getContentPane();
            BufferedImage anh = new BufferedImage(pnl.getWidth(), pnl.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D doHoa = anh.createGraphics();
            pnl.printAll(doHoa); doHoa.dispose();
            Path duongDan = Path.of("target", "thanh-preview", ten);
            Files.createDirectories(duongDan.getParent());
            ImageIO.setUseCache(false);
            ImageIO.write(anh, "png", duongDan.toFile());
        } catch (Exception loi) { throw new RuntimeException(loi); }
    }
}
