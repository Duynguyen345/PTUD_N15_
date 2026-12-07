package gui;

import bus.HangHoa_BUS;
import entity.HangHoa;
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
import util.AlertUtil;
import util.MaThongBao;

public class GD_QLHangHoa_Controller {
    @FXML private TableView<HangHoa> table_hangHoa;
    @FXML private TableColumn<HangHoa, String> cl_ma, cl_ten, cl_donVi, cl_soLuong, cl_mucToiThieu, cl_canhBao;
    @FXML private TextField txt_ten, txt_donVi, txt_soLuong, txt_mucToiThieu;
    @FXML private TextField txt_timKiem;
    @FXML private ComboBox<String> cbb_locTonKho, cbb_locDonVi;
    @FXML private Label lb_ketQua;
    @FXML private Button btn_capNhat;
    private final PauseTransition choGo = new PauseTransition(Duration.millis(180));

    @FXML private void initialize() {
        cl_ma.setCellValueFactory(new PropertyValueFactory<>("maHangHoa"));
        cl_ten.setCellValueFactory(new PropertyValueFactory<>("tenHangHoa"));
        cl_donVi.setCellValueFactory(new PropertyValueFactory<>("donViTinh"));
        cl_soLuong.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getSoLuongTon())));
        cl_mucToiThieu.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getMucTonToiThieu())));
        cl_canhBao.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getSoLuongTon() == 0 ? "Hết hàng"
                        : c.getValue().canBoSung() ? "Cần bổ sung" : "Đủ hàng"));
        table_hangHoa.setPlaceholder(new Label(MaThongBao.QL_KHONG_KHOP));
        table_hangHoa.getSelectionModel().selectedItemProperty().addListener((obs, cu, moi) -> {
            if (moi != null) {
                txt_ten.setText(moi.getTenHangHoa());
                txt_donVi.setText(moi.getDonViTinh());
                txt_soLuong.setText(String.valueOf(moi.getSoLuongTon()));
                txt_mucToiThieu.setText(String.valueOf(moi.getMucTonToiThieu()));
            } else xoaForm();
        });
        btn_capNhat.disableProperty().bind(table_hangHoa.getSelectionModel().selectedItemProperty().isNull());

        cbb_locTonKho.getItems().addAll("Tất cả tình trạng", "Cần bổ sung (≤ tối thiểu)", "Hết hàng (= 0)", "Đủ hàng");
        cbb_locTonKho.getSelectionModel().selectFirst();
        napDonViLoc();

        choGo.setOnFinished(e -> taiDanhSach());
        txt_timKiem.textProperty().addListener((o, cu, moi) -> { choGo.stop(); choGo.playFromStart(); });
        txt_timKiem.setOnAction(e -> { taiDanhSach(); e.consume(); });
        cbb_locTonKho.setOnAction(e -> taiDanhSach());
        cbb_locDonVi.setOnAction(e -> taiDanhSach());
        txt_timKiem.sceneProperty().addListener((o, cu, moi) -> { if (moi == null) choGo.stop(); });
        table_hangHoa.setPlaceholder(new Label("Nhập tên/mã hàng hóa hoặc chọn bộ lọc để tra cứu."));
        lb_ketQua.setText("Nhập từ khóa hoặc chọn bộ lọc để xem tồn kho.");
    }

    private void napDonViLoc() {
        String chon = cbb_locDonVi.getValue();
        cbb_locDonVi.getItems().setAll("Tất cả ĐVT");
        try { cbb_locDonVi.getItems().addAll(HangHoa_BUS.danhSachDonVi(App.session)); } catch (RuntimeException ignored) { }
        cbb_locDonVi.setValue(chon != null && cbb_locDonVi.getItems().contains(chon) ? chon : "Tất cả ĐVT");
    }

    private void taiDanhSach() {
        choGo.stop();
        String tt = switch (cbb_locTonKho.getSelectionModel().getSelectedIndex()) {
            case 1 -> "CAN_BO_SUNG";
            case 2 -> "HET_HANG";
            case 3 -> "DU_TON";
            default -> null;
        };
        String dvt = "Tất cả ĐVT".equals(cbb_locDonVi.getValue()) ? null : cbb_locDonVi.getValue();
        boolean khongCoLoc = txt_timKiem.getText().isBlank() && tt == null && dvt == null;
        if (khongCoLoc) {
            table_hangHoa.getItems().clear();
            table_hangHoa.setPlaceholder(new Label("Nhập tên/mã hàng hóa hoặc chọn bộ lọc để tra cứu."));
            lb_ketQua.setText("Nhập từ khóa hoặc chọn bộ lọc để xem tồn kho.");
            return;
        }
        try {
            var ds = HangHoa_BUS.timKiemThongMinh(App.session, txt_timKiem.getText(), tt, dvt);
            table_hangHoa.setPlaceholder(new Label(MaThongBao.QL_KHONG_KHOP));
            table_hangHoa.getItems().setAll(ds);
            long thieu = ds.stream().filter(HangHoa::canBoSung).count();
            lb_ketQua.setText(ds.isEmpty() ? MaThongBao.QL_KHONG_KHOP
                    : ds.size() + " mặt hàng" + (thieu > 0 ? " · " + thieu + " cần bổ sung" : ""));
        } catch (RuntimeException ex) {
            lb_ketQua.setText(ex.getMessage());
        }
    }

    @FXML private void them() {
        try {
            HangHoa h = HangHoa_BUS.them(App.session, txt_ten.getText(), txt_donVi.getText(),
                    txt_soLuong.getText(), txt_mucToiThieu.getText());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            napDonViLoc();
            txt_timKiem.setText(h.getMaHangHoa());
            taiDanhSach(); xoaForm();
        } catch (RuntimeException ex) { AlertUtil.baoLoi(ex.getMessage()); }
    }

    @FXML private void capNhat() {
        HangHoa h = table_hangHoa.getSelectionModel().getSelectedItem();
        if (h == null) { AlertUtil.baoLoi(MaThongBao.TB19); return; }
        try {
            HangHoa_BUS.capNhat(App.session, h.getMaHangHoa(), txt_ten.getText(), txt_donVi.getText(),
                    txt_soLuong.getText(), txt_mucToiThieu.getText());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            napDonViLoc();
            taiDanhSach(); xoaForm();
        } catch (RuntimeException ex) { AlertUtil.baoLoi(ex.getMessage()); }
    }

    @FXML private void datLaiLoc() {
        choGo.stop();
        txt_timKiem.clear();
        cbb_locTonKho.getSelectionModel().selectFirst();
        cbb_locDonVi.setValue("Tất cả ĐVT");
        taiDanhSach();
    }

    @FXML private void lamMoi() {
        datLaiLoc();
        xoaForm();
    }

    private void xoaForm() {
        table_hangHoa.getSelectionModel().clearSelection();
        txt_ten.clear(); txt_donVi.clear(); txt_soLuong.clear(); txt_mucToiThieu.clear();
    }

}
