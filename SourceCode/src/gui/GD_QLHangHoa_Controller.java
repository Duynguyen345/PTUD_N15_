package gui;

import bus.HangHoa_BUS;
import entity.HangHoa;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.cell.PropertyValueFactory;
import main.App;
import util.AlertUtil;
import util.MaThongBao;

public class GD_QLHangHoa_Controller {
    @FXML private TableView<HangHoa> table_hangHoa;
    @FXML private TableColumn<HangHoa, String> cl_ma, cl_ten, cl_donVi, cl_soLuong, cl_mucToiThieu, cl_canhBao;
    @FXML private TextField txt_ten, txt_donVi, txt_soLuong, txt_mucToiThieu;
    @FXML private TextField txt_timKiem;
    @FXML private Label lb_ketQua;
    @FXML private Button btn_capNhat;
    private TimKiemDanhMuc<HangHoa> timKiem;

    @FXML private void initialize() {
        cl_ma.setCellValueFactory(new PropertyValueFactory<>("maHangHoa"));
        cl_ten.setCellValueFactory(new PropertyValueFactory<>("tenHangHoa"));
        cl_donVi.setCellValueFactory(new PropertyValueFactory<>("donViTinh"));
        cl_soLuong.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getSoLuongTon())));
        cl_mucToiThieu.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getMucTonToiThieu())));
        cl_canhBao.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().canBoSung() ? "Cần bổ sung" : "Đủ hàng"));
        table_hangHoa.getSelectionModel().selectedItemProperty().addListener((obs, cu, moi) -> {
            if (moi != null) {
                txt_ten.setText(moi.getTenHangHoa());
                txt_donVi.setText(moi.getDonViTinh());
                txt_soLuong.setText(String.valueOf(moi.getSoLuongTon()));
                txt_mucToiThieu.setText(String.valueOf(moi.getMucTonToiThieu()));
            } else xoaForm();
        });
        btn_capNhat.disableProperty().bind(table_hangHoa.getSelectionModel().selectedItemProperty().isNull());
        timKiem = new TimKiemDanhMuc<>(txt_timKiem, table_hangHoa, lb_ketQua,
                tu -> HangHoa_BUS.timDanhMuc(App.session, tu), () -> table_hangHoa.getSelectionModel().clearSelection());
    }

    private void taiDanhSach() {
        timKiem.taiLai();
    }

    @FXML private void them() {
        try {
            HangHoa h = HangHoa_BUS.them(App.session, txt_ten.getText(), txt_donVi.getText(),
                    txt_soLuong.getText(), txt_mucToiThieu.getText());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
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
            taiDanhSach(); xoaForm();
        } catch (RuntimeException ex) { AlertUtil.baoLoi(ex.getMessage()); }
    }

    @FXML private void lamMoi() {
        timKiem.xoaTimKiem();
        xoaForm();
    }

    private void xoaForm() {
        table_hangHoa.getSelectionModel().clearSelection();
        txt_ten.clear(); txt_donVi.clear(); txt_soLuong.clear(); txt_mucToiThieu.clear();
    }

}
