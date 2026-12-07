package gui;

import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;
import main.App;
import bus.DichVu_BUS;
import entity.DichVu;
import entity.TrangThaiDichVu;
import util.AlertUtil;
import util.FormatUtil;
import util.MaThongBao;

/** UC007 - Quan ly danh muc dich vu (chu file: Duy). */
public class GD_QLDichVu_Controller {

    @FXML private TableView<DichVu> table_dichVu;
    @FXML private TableColumn<DichVu, String> cl_stt;
    @FXML private TableColumn<DichVu, String> cl_ma;
    @FXML private TableColumn<DichVu, String> cl_ten;
    @FXML private TableColumn<DichVu, String> cl_nhom;
    @FXML private TableColumn<DichVu, String> cl_phamVi;
    @FXML private TableColumn<DichVu, String> cl_gia;
    @FXML private TableColumn<DichVu, String> cl_tt;
    @FXML private TextField txt_tenDichVu,txt_nhom;
    @FXML private ComboBox<String> cachTinh;
    private DichVu.PhamViApDung phamVi() {
        return switch(cachTinh.getSelectionModel().getSelectedIndex()) {
            case 1 -> DichVu.PhamViApDung.THEO_RANG;
            case 2 -> DichVu.PhamViApDung.LINH_HOAT;
            default -> DichVu.PhamViApDung.TOAN_CANH;
        };
    }
    @FXML private TextField txt_donGia;
    @FXML private ComboBox<TrangThaiDichVu> cbb_trangThai;
    @FXML private TextField txt_timKiem, txt_giaTu, txt_giaDen;
    @FXML private ComboBox<String> cbb_locNhom, cbb_locPhamVi, cbb_locTrangThai;
    @FXML private Label lb_ketQua;
    @FXML private Button btn_sua, btn_doiTT;
    private final PauseTransition choGo = new PauseTransition(Duration.millis(180));

    @FXML
    private void initialize() {
        cachTinh.getItems().addAll("Một lần","Theo răng","Linh hoạt");
        cachTinh.getSelectionModel().selectFirst();
        cl_stt.setCellValueFactory(cd -> new SimpleStringProperty(
                String.valueOf(table_dichVu.getItems().indexOf(cd.getValue()) + 1)));
        cl_ma.setCellValueFactory(new PropertyValueFactory<>("maDichVu"));
        cl_ten.setCellValueFactory(new PropertyValueFactory<>("tenDichVu"));
        cl_nhom.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getNhomDichVu()));
        cl_phamVi.setCellValueFactory(cd -> new SimpleStringProperty(switch (cd.getValue().getPhamViApDung()) {
            case THEO_RANG -> "Theo răng";
            case LINH_HOAT -> "Linh hoạt";
            default -> "Một lần";
        }));
        cl_gia.setCellValueFactory(cd -> new SimpleStringProperty(FormatUtil.tien(cd.getValue().getDonGiaNiemYet())));
        cl_tt.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getTrangThai().toString()));
        cbb_trangThai.getItems().addAll(TrangThaiDichVu.values());
        table_dichVu.setPlaceholder(new Label(MaThongBao.QL_KHONG_KHOP));
        table_dichVu.getSelectionModel().selectedItemProperty().addListener((o, cu, moi) -> {
            if (moi == null) xoaForm(); else doForm();
        });
        btn_sua.disableProperty().bind(table_dichVu.getSelectionModel().selectedItemProperty().isNull());
        btn_doiTT.disableProperty().bind(btn_sua.disableProperty());

        cbb_locPhamVi.getItems().addAll("Tất cả cách tính", "Một lần", "Theo răng", "Linh hoạt");
        cbb_locPhamVi.getSelectionModel().selectFirst();
        cbb_locTrangThai.getItems().addAll("Tất cả trạng thái", "Đang phục vụ", "Ngừng phục vụ");
        cbb_locTrangThai.getSelectionModel().selectFirst();
        napNhomLoc();

        choGo.setOnFinished(e -> loadTableData());
        for (TextField tf : new TextField[]{txt_timKiem, txt_giaTu, txt_giaDen}) {
            tf.textProperty().addListener((o, cu, moi) -> { choGo.stop(); choGo.playFromStart(); });
            tf.setOnAction(e -> { loadTableData(); e.consume(); });
        }
        cbb_locNhom.setOnAction(e -> loadTableData());
        cbb_locPhamVi.setOnAction(e -> loadTableData());
        cbb_locTrangThai.setOnAction(e -> loadTableData());
        txt_timKiem.sceneProperty().addListener((o, cu, moi) -> { if (moi == null) choGo.stop(); });
        table_dichVu.setPlaceholder(new Label("Nhập tên/mã dịch vụ hoặc chọn bộ lọc để tra cứu."));
        lb_ketQua.setText("Nhập từ khóa hoặc chọn bộ lọc để xem dịch vụ.");
    }

    private void napNhomLoc() {
        String chon = cbb_locNhom.getValue();
        cbb_locNhom.getItems().setAll("Tất cả nhóm");
        try { cbb_locNhom.getItems().addAll(DichVu_BUS.danhSachNhom(App.session)); } catch (RuntimeException ignored) { }
        cbb_locNhom.setValue(chon != null && cbb_locNhom.getItems().contains(chon) ? chon : "Tất cả nhóm");
    }

    private void doForm() {
        DichVu dv = table_dichVu.getSelectionModel().getSelectedItem();
        if (dv == null) {
            return;
        }
        txt_tenDichVu.setText(dv.getTenDichVu());
        txt_donGia.setText(dv.getDonGiaNiemYet() == null ? "" : dv.getDonGiaNiemYet().toPlainString());
        cbb_trangThai.setValue(dv.getTrangThai());
        txt_nhom.setText(dv.getNhomDichVu());
        cachTinh.getSelectionModel().select(switch(dv.getPhamViApDung()){case TOAN_CANH -> 0;case THEO_RANG -> 1;case LINH_HOAT -> 2;});
    }

    private void loadTableData() {
        choGo.stop();
        String nhom = "Tất cả nhóm".equals(cbb_locNhom.getValue()) ? null : cbb_locNhom.getValue();
        DichVu.PhamViApDung pv = switch (cbb_locPhamVi.getSelectionModel().getSelectedIndex()) {
            case 1 -> DichVu.PhamViApDung.TOAN_CANH;
            case 2 -> DichVu.PhamViApDung.THEO_RANG;
            case 3 -> DichVu.PhamViApDung.LINH_HOAT;
            default -> null;
        };
        TrangThaiDichVu tt = switch (cbb_locTrangThai.getSelectionModel().getSelectedIndex()) {
            case 1 -> TrangThaiDichVu.DANG_PHUC_VU;
            case 2 -> TrangThaiDichVu.NGUNG_PHUC_VU;
            default -> null;
        };
        boolean khongCoLoc = txt_timKiem.getText().isBlank() && txt_giaTu.getText().isBlank() && txt_giaDen.getText().isBlank()
                && nhom == null && pv == null && tt == null;
        if (khongCoLoc) {
            table_dichVu.getItems().clear();
            table_dichVu.setPlaceholder(new Label("Nhập tên/mã dịch vụ hoặc chọn bộ lọc để tra cứu."));
            lb_ketQua.setText("Nhập từ khóa hoặc chọn bộ lọc để xem dịch vụ.");
            return;
        }
        try {
            var ds = DichVu_BUS.timKiemThongMinh(App.session, txt_timKiem.getText(), nhom, pv, tt,
                    txt_giaTu.getText(), txt_giaDen.getText());
            table_dichVu.setPlaceholder(new Label(MaThongBao.QL_KHONG_KHOP));
            table_dichVu.getItems().setAll(ds);
            lb_ketQua.setText(ds.isEmpty() ? MaThongBao.QL_KHONG_KHOP : ds.size() + " dịch vụ phù hợp");
        } catch (RuntimeException ex) {
            lb_ketQua.setText(ex.getMessage());
        }
    }

    @FXML
    private void them() {
        try {
            DichVu dv = DichVu_BUS.themDichVu(App.session, txt_tenDichVu.getText(), txt_donGia.getText(),txt_nhom.getText(),phamVi());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            napNhomLoc();
            txt_timKiem.setText(dv.getMaDichVu());
            loadTableData();
            xoaForm();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    @FXML
    private void sua() {
        DichVu dv = table_dichVu.getSelectionModel().getSelectedItem();
        if (dv == null) {
            AlertUtil.baoLoi(MaThongBao.QL_CHON_DV);
            return;
        }
        try {
            DichVu_BUS.suaDichVu(App.session, dv, txt_tenDichVu.getText(), txt_donGia.getText(),txt_nhom.getText(),phamVi());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            napNhomLoc();
            loadTableData();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    @FXML
    private void doiTrangThai() {
        DichVu dv = table_dichVu.getSelectionModel().getSelectedItem();
        if (dv == null) {
            AlertUtil.baoLoi(MaThongBao.QL_CHON_DV);
            return;
        }
        TrangThaiDichVu moi = cbb_trangThai.getValue();
        if (moi == null) {
            AlertUtil.baoLoi(MaThongBao.QL_CHON_TT);
            return;
        }
        try {
            DichVu_BUS.doiTrangThai(App.session, dv, moi);
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            loadTableData();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    @FXML
    private void datLaiLoc() {
        choGo.stop();
        txt_timKiem.clear();
        txt_giaTu.clear();
        txt_giaDen.clear();
        cbb_locNhom.setValue("Tất cả nhóm");
        cbb_locPhamVi.getSelectionModel().selectFirst();
        cbb_locTrangThai.getSelectionModel().selectFirst();
        loadTableData();
    }

    @FXML
    private void lamMoi() {
        datLaiLoc();
        xoaForm();
    }

    private void xoaForm() {
        txt_tenDichVu.clear();
        txt_donGia.clear();
        txt_nhom.setText("Chưa phân nhóm");cachTinh.getSelectionModel().selectFirst();
        cbb_trangThai.setValue(null);
        table_dichVu.getSelectionModel().clearSelection();
    }
}
