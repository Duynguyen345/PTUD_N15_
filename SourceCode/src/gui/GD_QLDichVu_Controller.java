package gui;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.cell.PropertyValueFactory;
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
    @FXML private TextField txt_timKiem;
    @FXML private Label lb_ketQua;
    @FXML private Button btn_sua, btn_doiTT;
    private TimKiemDanhMuc<DichVu> timKiem;

    @FXML
    private void initialize() {
        cachTinh.getItems().addAll("Một lần","Theo răng","Linh hoạt");
        cachTinh.getSelectionModel().selectFirst();
        cl_stt.setCellValueFactory(cd -> new SimpleStringProperty(
                String.valueOf(table_dichVu.getItems().indexOf(cd.getValue()) + 1)));
        cl_ma.setCellValueFactory(new PropertyValueFactory<>("maDichVu"));
        cl_ten.setCellValueFactory(new PropertyValueFactory<>("tenDichVu"));
        cl_gia.setCellValueFactory(cd -> new SimpleStringProperty(FormatUtil.tien(cd.getValue().getDonGiaNiemYet())));
        cl_tt.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getTrangThai().toString()));
        cbb_trangThai.getItems().addAll(TrangThaiDichVu.values());
        table_dichVu.getSelectionModel().selectedItemProperty().addListener((o, cu, moi) -> {
            if (moi == null) xoaForm(); else doForm();
        });
        btn_sua.disableProperty().bind(table_dichVu.getSelectionModel().selectedItemProperty().isNull());
        btn_doiTT.disableProperty().bind(btn_sua.disableProperty());
        timKiem = new TimKiemDanhMuc<>(txt_timKiem, table_dichVu, lb_ketQua,
                tu -> DichVu_BUS.timDanhMuc(App.session, tu), () -> table_dichVu.getSelectionModel().clearSelection());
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
        timKiem.taiLai();
    }

    @FXML
    private void them() {
        try {
            DichVu dv = DichVu_BUS.themDichVu(App.session, txt_tenDichVu.getText(), txt_donGia.getText(),txt_nhom.getText(),phamVi());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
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
    private void lamMoi() {
        timKiem.xoaTimKiem();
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
