package gui;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.cell.PropertyValueFactory;
import main.App;
import bus.NhanVien_BUS;
import entity.ChucVu;
import entity.NhanVien;
import util.AlertUtil;
import util.MaThongBao;

/** UC010 - Quan ly nhan vien + tai khoan (chu file: Duy). */
public class GD_QLNhanVien_Controller {

    @FXML private TableView<NhanVien> table_nhanVien;
    @FXML private TableColumn<NhanVien, String> cl_stt;
    @FXML private TableColumn<NhanVien, String> cl_ma;
    @FXML private TableColumn<NhanVien, String> cl_hoTen;
    @FXML private TableColumn<NhanVien, String> cl_sdt;
    @FXML private TableColumn<NhanVien, String> cl_chucVu;
    @FXML private TableColumn<NhanVien, String> cl_lamViec;
    @FXML private TextField txt_hoTen;
    @FXML private TextField txt_sdt;
    @FXML private TextField txt_cccd;
    @FXML private DatePicker dp_ngaySinh;
    @FXML private ComboBox<String> cbb_gioiTinh;
    @FXML private ComboBox<ChucVu> cbb_chucVu;
    @FXML private TextField txt_tenDangNhap;
    @FXML private PasswordField txt_matKhau;
    @FXML private TextField txt_timKiem;
    @FXML private Label lb_ketQua;
    @FXML private Button btn_sua, btn_xoa, btn_taoTk, btn_khoaMo;
    private TimKiemDanhMuc<NhanVien> timKiem;

    @FXML
    private void initialize() {
        cl_stt.setCellValueFactory(cd -> new SimpleStringProperty(
                String.valueOf(table_nhanVien.getItems().indexOf(cd.getValue()) + 1)));
        cl_ma.setCellValueFactory(new PropertyValueFactory<>("maNhanVien"));
        cl_hoTen.setCellValueFactory(new PropertyValueFactory<>("hoTen"));
        cl_sdt.setCellValueFactory(new PropertyValueFactory<>("soDienThoai"));
        cl_chucVu.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getChucVu().toString()));
        cl_lamViec.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().isConLamViec() ? "Có" : "Không"));
        cbb_gioiTinh.getItems().addAll("Nam", "Nữ");
        cbb_chucVu.getItems().addAll(ChucVu.LE_TAN,ChucVu.BAC_SI,ChucVu.QUAN_LY);
        table_nhanVien.getSelectionModel().selectedItemProperty().addListener((o, cu, moi) -> {
            if (moi == null) xoaForm(); else doForm();
        });
        btn_sua.disableProperty().bind(table_nhanVien.getSelectionModel().selectedItemProperty().isNull());
        btn_xoa.disableProperty().bind(btn_sua.disableProperty());
        btn_taoTk.disableProperty().bind(btn_sua.disableProperty());
        btn_khoaMo.disableProperty().bind(btn_sua.disableProperty());
        timKiem = new TimKiemDanhMuc<>(txt_timKiem, table_nhanVien, lb_ketQua,
                tu -> NhanVien_BUS.timDanhMuc(App.session, tu), () -> table_nhanVien.getSelectionModel().clearSelection());
    }

    private void doForm() {
        NhanVien nv = table_nhanVien.getSelectionModel().getSelectedItem();
        if (nv == null) {
            return;
        }
        txt_hoTen.setText(nv.getHoTen());
        txt_sdt.setText(nv.getSoDienThoai());
        txt_cccd.setText(nv.getCccd() == null ? "" : nv.getCccd());
        dp_ngaySinh.setValue(nv.getNgaySinh());
        cbb_gioiTinh.setValue(nv.getGioiTinh() == null ? null : (nv.getGioiTinh() ? "Nam" : "Nữ"));
        cbb_chucVu.setValue(nv.getChucVu());
        txt_tenDangNhap.setText(nv.getMaNhanVien());
        txt_matKhau.clear();
    }

    private void loadTableData() {
        timKiem.taiLai();
    }

    private Boolean gioiTinhChon() {
        String g = cbb_gioiTinh.getValue();
        return g == null ? null : (g.equals("Nam") ? Boolean.TRUE : Boolean.FALSE);
    }

    @FXML
    private void them() {
        try {
            NhanVien nv = NhanVien_BUS.themNhanVien(App.session, txt_hoTen.getText(), txt_sdt.getText(),
                    dp_ngaySinh.getValue(), gioiTinhChon(), txt_cccd.getText(), cbb_chucVu.getValue());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            loadTableData();
            xoaForm();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    @FXML
    private void sua() {
        NhanVien nv = table_nhanVien.getSelectionModel().getSelectedItem();
        if (nv == null) {
            AlertUtil.baoLoi(MaThongBao.QL_CHON_NV);
            return;
        }
        try {
            NhanVien banSua = new NhanVien(nv.getMaNhanVien(), txt_hoTen.getText(), txt_sdt.getText(),
                    dp_ngaySinh.getValue(), gioiTinhChon(), txt_cccd.getText(),
                    cbb_chucVu.getValue(), nv.isConLamViec());
            NhanVien_BUS.suaNhanVien(App.session, banSua);
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            loadTableData();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    @FXML
    private void xoa() {
        NhanVien nv = table_nhanVien.getSelectionModel().getSelectedItem();
        if (nv == null) {
            AlertUtil.baoLoi(MaThongBao.QL_CHON_NV);
            return;
        }
        try {
            if (!AlertUtil.xacNhan(MaThongBao.QL_XAC_NHAN_XOA.formatted(nv.getMaNhanVien(), nv.getHoTen()))) {
                return;
            }
            NhanVien_BUS.xoaNhanVien(App.session, nv.getMaNhanVien());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            loadTableData();
            xoaForm();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    @FXML
    private void taoTaiKhoan() {
        NhanVien nv = table_nhanVien.getSelectionModel().getSelectedItem();
        if (nv == null) {
            AlertUtil.baoLoi(MaThongBao.QL_CHON_NV);
            return;
        }
        try {
            NhanVien_BUS.taoTaiKhoan(App.session, nv, txt_tenDangNhap.getText(),
                    txt_matKhau.getText());
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            txt_matKhau.clear();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    @FXML
    private void khoaMo() {
        NhanVien nv = table_nhanVien.getSelectionModel().getSelectedItem();
        if (nv == null) { AlertUtil.baoLoi(MaThongBao.QL_CHON_NV); return; }
        try {
            NhanVien_BUS.khoaMoTaiKhoanCuaNhanVien(App.session, nv);
            AlertUtil.baoThongTin(MaThongBao.QL_THANH_CONG);
            txt_matKhau.clear();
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
        txt_hoTen.clear();
        txt_sdt.clear();
        txt_cccd.clear();
        dp_ngaySinh.setValue(null);
        cbb_gioiTinh.setValue(null);
        cbb_chucVu.setValue(null);
        txt_tenDangNhap.clear();
        txt_matKhau.clear();
        table_nhanVien.getSelectionModel().clearSelection();
    }
}
