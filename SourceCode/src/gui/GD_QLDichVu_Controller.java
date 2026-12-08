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

/** Hiển thị, lọc và cập nhật danh mục dịch vụ. */
public class GD_QLDichVu_Controller {

    /** Bảng dịch vụ. */
    @FXML private TableView<DichVu> table_dichVu;
    /** Cột số thứ tự. */
    @FXML private TableColumn<DichVu, String> cl_stt;
    /** Cột mã. */
    @FXML private TableColumn<DichVu, String> cl_ma;
    /** Cột tên. */
    @FXML private TableColumn<DichVu, String> cl_ten;
    /** Cột nhóm. */
    @FXML private TableColumn<DichVu, String> cl_nhom;
    /** Cột phạm vi. */
    @FXML private TableColumn<DichVu, String> cl_phamVi;
    /** Cột giá. */
    @FXML private TableColumn<DichVu, String> cl_gia;
    /** Cột trạng thái. */
    @FXML private TableColumn<DichVu, String> cl_tt;
    /** Ô nhập tên dịch vụ và ô nhập nhóm. */
    @FXML private TextField txt_tenDichVu,txt_nhom;
    /** Hộp chọn cách tính. */
    @FXML private ComboBox<String> cachTinh;
    /**
     * Đọc phạm vi áp dụng của dịch vụ từ biểu mẫu.
     * @return phạm vi áp dụng
     */
    private DichVu.PhamViApDung phamVi() {
        return switch(cachTinh.getSelectionModel().getSelectedIndex()) {
            case 1 -> DichVu.PhamViApDung.THEO_RANG;
            case 2 -> DichVu.PhamViApDung.LINH_HOAT;
            default -> DichVu.PhamViApDung.TOAN_CANH;
        };
    }
    /** Ô nhập đơn giá. */
    @FXML private TextField txt_donGia;
    /** Hộp chọn trạng thái. */
    @FXML private ComboBox<TrangThaiDichVu> cbb_trangThai;
    /** Ô nhập tìm kiếm, ô nhập giá tối thiểu và ô nhập giá tối đa. */
    @FXML private TextField txt_timKiem, txt_giaTu, txt_giaDen;
    /** Hộp chọn lọc nhóm, hộp chọn lọc phạm vi và hộp chọn lọc trạng thái. */
    @FXML private ComboBox<String> cbb_locNhom, cbb_locPhamVi, cbb_locTrangThai;
    /** Nhãn kết quả. */
    @FXML private Label lb_ketQua;
    /** Nút sửa và nút thay đổi trạng thái mục đang chọn. */
    @FXML private Button btn_sua, btn_doiTT;
    /** Khoảng đợi sau lần gõ cuối trước khi thực hiện tìm kiếm. */
    private final PauseTransition choGo = new PauseTransition(Duration.millis(180));

    /** Thiết lập dữ liệu và gắn sự kiện cho màn hình dịch vụ. */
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

    /** Điền nhóm dịch vụ vào danh sách lọc. */
    private void napNhomLoc() {
        String chon = cbb_locNhom.getValue();
        cbb_locNhom.getItems().setAll("Tất cả nhóm");
        try { cbb_locNhom.getItems().addAll(DichVu_BUS.danhSachNhom(App.session)); } catch (RuntimeException ignored) { }
        cbb_locNhom.setValue(chon != null && cbb_locNhom.getItems().contains(chon) ? chon : "Tất cả nhóm");
    }

    /** Điền biểu mẫu bằng dữ liệu của dòng đang chọn. */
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

    /** Nạp các dòng thỏa bộ lọc vào bảng. */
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

    /** Thêm dịch vụ. */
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

    /** Sửa dịch vụ. */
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

    /** Cập nhật trạng thái của bản ghi được chọn. */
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

    /** Đưa các điều kiện lọc về giá trị mặc định. */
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

    /** Cập nhật màn hình dịch vụ theo dữ liệu hiện tại. */
    @FXML
    private void lamMoi() {
        datLaiLoc();
        xoaForm();
    }

    /** Xóa dữ liệu nhập để chuẩn bị cho lần chọn hoặc tạo tiếp theo. */
    private void xoaForm() {
        txt_tenDichVu.clear();
        txt_donGia.clear();
        txt_nhom.setText("Chưa phân nhóm");cachTinh.getSelectionModel().selectFirst();
        cbb_trangThai.setValue(null);
        table_dichVu.getSelectionModel().clearSelection();
    }
}
