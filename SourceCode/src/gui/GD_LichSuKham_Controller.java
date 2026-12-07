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
    @FXML private TextField txt_tim;
    @FXML private DatePicker dp_tuNgay, dp_denNgay;
    @FXML private Label lb_ketQua, lb_benhNhan, lb_trang;
    @FXML private TableView<PhieuKham> table_lichSu;
    @FXML private TextArea ta_chiTiet;
    @FXML private Button btn_tepDaLuu, btn_truoc, btn_sau;
    @FXML private FlowPane pn_phanTrang;
    private int trang;
    private boolean conTrangSau;
    private String tuKhoaDaLoc = "";
    private LocalDate tuDaLoc, denDaLoc;

    @FXML
    private void initialize() {
        BacSiDialog.dinhDangNgay(dp_tuNgay);
        BacSiDialog.dinhDangNgay(dp_denNgay);
        BacSiDialog.cot(table_lichSu, "Ngày khám", p -> FormatUtil.ngay(p.getNgayKham()), 110);
        BacSiDialog.cot(table_lichSu, "Mã phiếu", PhieuKham::getMaPhieuKham, 150);
        BacSiDialog.cot(table_lichSu, "Bệnh nhân", PhieuKham::getTenBenhNhan, 230);
        BacSiDialog.cot(table_lichSu, "Mã bệnh nhân", PhieuKham::getMaBenhNhan, 150);
        BacSiDialog.cot(table_lichSu, "Bác sĩ", PhieuKham::getTenBacSi, 180);
        table_lichSu.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table_lichSu.setPlaceholder(new Label("Nhập tên/mã bệnh nhân hoặc chọn khoảng ngày rồi bấm Tìm kiếm để tra cứu."));
        table_lichSu.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> hienChiTiet(b));
        lb_ketQua.setText("Nhập từ khóa hoặc chọn khoảng ngày để tra cứu lịch sử khám.");
        pn_phanTrang.setVisible(false);
        pn_phanTrang.setManaged(false);
        hienChiTiet(null);
    }

    @FXML
    private void loc() {
        thucHien(() -> {
            // Nhận cả ngày người dùng gõ bằng bàn phím, không chỉ ngày chọn trên lịch.
            dp_tuNgay.commitValue();
            dp_denNgay.commitValue();
            String tu = txt_tim.getText().trim();
            LocalDate batDau = dp_tuNgay.getValue(), ketThuc = dp_denNgay.getValue();
            if (tu.isBlank() && batDau == null && ketThuc == null) {
                tuKhoaDaLoc = "";
                tuDaLoc = null;
                denDaLoc = null;
                trang = 0;
                conTrangSau = false;
                table_lichSu.getItems().clear();
                hienChiTiet(null);
                lb_ketQua.setText("Nhập từ khóa hoặc chọn khoảng ngày để tra cứu lịch sử khám.");
                pn_phanTrang.setVisible(false);
                pn_phanTrang.setManaged(false);
                return;
            }
            List<PhieuKham> ds = KhamBenh_BUS.traCuuLichSu(App.session, tu, batDau, ketThuc, 0);
            tuKhoaDaLoc = tu;
            tuDaLoc = batDau;
            denDaLoc = ketThuc;
            trang = 0;
            hienDanhSach(ds);
        });
    }

    private void hienDanhSach(List<PhieuKham> ds) {
        boolean coTieuChi = !tuKhoaDaLoc.isBlank() || tuDaLoc != null || denDaLoc != null;
        conTrangSau = coTieuChi && ds.size() > KhamBenh_BUS.SO_LUOT_LICH_SU;
        table_lichSu.getSelectionModel().clearSelection();
        table_lichSu.setItems(FXCollections.observableArrayList(ds.subList(0, Math.min(KhamBenh_BUS.SO_LUOT_LICH_SU, ds.size()))));
        hienChiTiet(null);
        lb_ketQua.setText(coTieuChi ? table_lichSu.getItems().size() + " lượt khớp bộ lọc · tối đa 10 lượt/trang"
                : "10 lượt hoàn tất mới nhất · hiện có " + table_lichSu.getItems().size() + " lượt");
        lb_trang.setText("Trang " + (trang + 1));
        btn_truoc.setDisable(trang == 0);
        btn_sau.setDisable(!conTrangSau);
        pn_phanTrang.setVisible(trang > 0 || conTrangSau);
        pn_phanTrang.setManaged(pn_phanTrang.isVisible());
        if (!table_lichSu.getItems().isEmpty())
            table_lichSu.getSelectionModel().selectFirst();
    }

    private void hienChiTiet(PhieuKham p) {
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

    private void chuyenTrang(int moi) {
        thucHien(() -> {
            List<PhieuKham> ds = KhamBenh_BUS.traCuuLichSu(App.session, tuKhoaDaLoc, tuDaLoc, denDaLoc, moi);
            trang = moi;
            hienDanhSach(ds);
        });
    }

    @FXML private void truoc() { if (trang > 0) chuyenTrang(trang - 1); }
    @FXML private void sau() { if (conTrangSau) chuyenTrang(trang + 1); }

    @FXML
    private void inPhieu() {
        var p=table_lichSu.getSelectionModel().getSelectedItem();
        if(p!=null) thucHien(()->SoThuView.phieuDieuTri(p));
    }

    @FXML private void xemTepDaLuu() {
        PhieuKham p = table_lichSu.getSelectionModel().getSelectedItem();
        if (p != null)
            thucHien(() -> BacSiDialog.xemTepDaLuu(ta_chiTiet.getScene().getWindow(), p));
    }

    private void thucHien(Runnable r) {
        try { r.run(); }
        catch (RuntimeException ex) { AlertUtil.baoLoi(ex.getMessage()); }
    }
}
