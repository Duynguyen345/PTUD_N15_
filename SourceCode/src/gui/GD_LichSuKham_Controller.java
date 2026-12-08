package gui;

import java.time.LocalDate;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.collections.FXCollections;
import entity.PhieuKham;
import bus.KetQuaKham_BUS;
import bus.KhamBenh_BUS;
import main.App;
import util.AlertUtil;
import util.FormatUtil;

/** Lịch sử chỉ đọc: tìm trực tiếp lượt hoàn tất, không cần chọn bệnh nhân trước. */
public class GD_LichSuKham_Controller {
    /** Ô nhập tìm. */
    @FXML private TextField txt_tim;
    /** Ô chọn ngày từ ngày và ô chọn ngày ngày kết thúc. */
    @FXML private DatePicker dp_tuNgay, dp_denNgay;
    /** Nhãn kết quả, nhãn bệnh nhân và nhãn trạng. */
    @FXML private Label lb_ketQua, lb_benhNhan, lb_trang;
    /** Bảng lịch sử. */
    @FXML private TableView<PhieuKham> table_lichSu;
    /** Ô văn bản chi tiết. */
    @FXML private TextArea ta_chiTiet;
    /** Nút tệp đã lưu, nút trước và nút sau. */
    @FXML private Button btn_tepDaLuu, btn_truoc, btn_sau;
    /** Khung phân trang. */
    @FXML private FlowPane pn_phanTrang;
    /** Khung chi tiết. */
    @FXML private javafx.scene.layout.VBox pn_chiTiet;
    /** Trang kết quả đang hiển thị. */
    private int trang;
    /** Còn trạng sau. */
    private boolean conTrangSau;
    /** Từ khóa đã lọc. */
    private String tuKhoaDaLoc = "";
    /** Từ đã lọc và đến đã lọc. */
    private LocalDate tuDaLoc, denDaLoc;

    /** Thiết lập dữ liệu và gắn sự kiện cho màn hình lịch sử khám. */
    @FXML
    private void initialize() {
        BacSiDialog.dinhDangNgay(dp_tuNgay);
        BacSiDialog.dinhDangNgay(dp_denNgay);
        BacSiDialog.cot(table_lichSu, "Ngày khám", p -> FormatUtil.ngay(p.getNgayKham()), 110);
        BacSiDialog.cot(table_lichSu, "Mã phiếu", PhieuKham::getMaPhieuKham, 150);
        BacSiDialog.cot(table_lichSu, "Bệnh nhân", PhieuKham::getTenBenhNhan, 230);
        BacSiDialog.cot(table_lichSu, "Mã bệnh nhân", PhieuKham::getMaBenhNhan, 150);
        BacSiDialog.cot(table_lichSu, "Bác sĩ", PhieuKham::getTenBacSi, 180);
        BacSiUI.table(table_lichSu,"Không có lượt khám đã hoàn tất phù hợp.");
        table_lichSu.setFixedCellSize(44);
        table_lichSu.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> hienChiTiet(b));
        hienDanhSach(List.of());
    }

    /** Áp dụng điều kiện tra cứu cho danh sách lượt khám. */
    @FXML
    private void loc() {
        thucHien(() -> {
            // Nhận cả ngày người dùng gõ bằng bàn phím, không chỉ ngày chọn trên lịch.
            dp_tuNgay.commitValue();
            dp_denNgay.commitValue();
            String tu = txt_tim.getText().trim();
            LocalDate batDau = dp_tuNgay.getValue(), ketThuc = dp_denNgay.getValue();
            List<PhieuKham> ds = tu.isBlank() && batDau == null && ketThuc == null ? List.of()
                    : KhamBenh_BUS.traCuuLichSu(App.session, tu, batDau, ketThuc, 0);
            tuKhoaDaLoc = tu;
            tuDaLoc = batDau;
            denDaLoc = ketThuc;
            trang = 0;
            hienDanhSach(ds);
        });
    }

    /**
     * Hiện danh sách.
     * @param ds danh sách phiếu khám
     */
    private void hienDanhSach(List<PhieuKham> ds) {
        boolean coTieuChi = !tuKhoaDaLoc.isBlank() || tuDaLoc != null || denDaLoc != null;
        conTrangSau = coTieuChi && ds.size() > KhamBenh_BUS.SO_LUOT_LICH_SU;
        table_lichSu.getSelectionModel().clearSelection();
        table_lichSu.setItems(FXCollections.observableArrayList(ds.subList(0, Math.min(KhamBenh_BUS.SO_LUOT_LICH_SU, ds.size()))));
        hienChiTiet(null);
        table_lichSu.setPlaceholder(BacSiUI.label(coTieuChi ? "Không có lượt khám phù hợp."
                : "Nhập thông tin bệnh nhân hoặc chọn khoảng ngày để tra cứu.","doctor-empty"));
        lb_ketQua.setText(coTieuChi ? table_lichSu.getItems().size() + " lượt trên trang này"
                : "");
        lb_trang.setText("Trang " + (trang + 1));
        btn_truoc.setDisable(trang == 0);
        btn_sau.setDisable(!conTrangSau);
        pn_phanTrang.setVisible(trang > 0 || conTrangSau);
        pn_phanTrang.setManaged(pn_phanTrang.isVisible());
        if (!table_lichSu.getItems().isEmpty())
            table_lichSu.getSelectionModel().selectFirst();
    }

    /**
     * Hiện chi tiết.
     * @param p phiếu khám
     */
    private void hienChiTiet(PhieuKham p) {
        pn_chiTiet.setManaged(p != null);
        pn_chiTiet.setVisible(p != null);
        ta_chiTiet.clear();
        lb_benhNhan.setText(p == null ? "Chọn lượt khám để xem chi tiết" : p.getTenBenhNhan() + " · " + p.getMaPhieuKham());
        btn_tepDaLuu.setVisible(false);
        btn_tepDaLuu.setManaged(false);
        if (p != null)
            thucHien(() -> {
                ta_chiTiet.setText(GD_KhamBenh_Controller.chiTiet(p));
                boolean coTep = KetQuaKham_BUS.danhSach(App.session, p.getMaPhieuKham()).stream()
                        .anyMatch(k -> k.getTenTep() != null);
                btn_tepDaLuu.setVisible(coTep);
                btn_tepDaLuu.setManaged(coTep);
            });
    }

    /**
     * Nạp trang lịch sử khám theo hướng chuyển trang.
     * @param moi dữ liệu sau khi sửa
     */
    private void chuyenTrang(int moi) {
        thucHien(() -> {
            List<PhieuKham> ds = KhamBenh_BUS.traCuuLichSu(App.session, tuKhoaDaLoc, tuDaLoc, denDaLoc, moi);
            trang = moi;
            hienDanhSach(ds);
        });
    }

    /** Hiển thị trang kết quả liền trước. */
    @FXML private void truoc() { if (trang > 0) chuyenTrang(trang - 1); }
    /** Hiển thị trang kết quả kế tiếp. */
    @FXML private void sau() { if (conTrangSau) chuyenTrang(trang + 1); }

    /** Xem trước và in phiếu y tế của lượt khám đang chọn. */
    @FXML private void inPhieu() {
        PhieuKham p = table_lichSu.getSelectionModel().getSelectedItem();
        if (p != null)
            thucHien(() -> PhieuYTeView.phieuKham(table_lichSu.getScene().getWindow(), p));
    }

    /** Xem tệp đã lưu. */
    @FXML private void xemTepDaLuu() {
        PhieuKham p = table_lichSu.getSelectionModel().getSelectedItem();
        if (p != null)
            thucHien(() -> BacSiDialog.xemTepDaLuu(ta_chiTiet.getScene().getWindow(), p));
    }

    /**
     * Chạy thao tác tra lịch sử và hiển thị thông báo nếu có lỗi.
     * @param r thao tác cần thực hiện
     */
    private void thucHien(Runnable r) {
        try { r.run(); }
        catch (RuntimeException ex) { AlertUtil.baoLoi(ex.getMessage()); }
    }
}
