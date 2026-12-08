package gui;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import main.App;
import util.DanhMucDiaChi;
import util.DanhMucDiaChi.DonVi;

/** Chọn địa chỉ trong hồ sơ bệnh nhân; chỉ trả kết quả khi bấm Chọn. */
public class ChonDiaChiDialog extends Dialog<String> {
    /** Danh mục dùng để tra địa chỉ hành chính. */
    private final DanhMucDiaChi danhMuc = new DanhMucDiaChi();
    /** Ô nhập tìm tỉnh. */
    private final TextField txt_timTinh = new TextField();
    /** Ô nhập tìm xã. */
    private final TextField txt_timXa = new TextField();
    /** Ô nhập chi tiết. */
    private final TextField txt_chiTiet = new TextField();
    /** Danh sách tính. */
    private final ListView<DonVi> list_tinh = new ListView<>();
    /** Danh sách xã. */
    private final ListView<DonVi> list_xa = new ListView<>();
    /** Nhãn địa chỉ. */
    private final Label lb_diaChi = new Label();
    /** Nút chọn. */
    private final ButtonType btnChon = new ButtonType("Chọn", ButtonBar.ButtonData.OK_DONE);

    /**
     * Khởi tạo chọn địa chỉ và gắn các điều khiển.
     * @param chu chữ
     * @param diaChiCu địa chỉ cũ
     */
    public ChonDiaChiDialog(Window chu, String diaChiCu) {
        initOwner(chu);
        setTitle("Chọn địa chỉ");
        setHeaderText("Tỉnh / thành phố → Phường / xã / đặc khu");
        var css = App.class.getResource("/gui/ungdung.css");
        if (css != null) getDialogPane().getStylesheets().add(css.toExternalForm());
        txt_timTinh.setPromptText("Tìm tỉnh / thành phố");
        txt_timXa.setPromptText("Tìm phường / xã / đặc khu");
        txt_chiTiet.setPromptText("Số nhà, tên đường, thôn / ấp");
        list_tinh.setPlaceholder(new Label("Không tìm thấy tỉnh / thành phố."));
        list_xa.setPlaceholder(new Label("Chọn tỉnh / thành phố trước."));
        VBox tinh = new VBox(8, new Label("Tỉnh / thành phố"), txt_timTinh, list_tinh);
        VBox xa = new VBox(8, new Label("Phường / xã / đặc khu"), txt_timXa, list_xa);
        tinh.setPrefWidth(300);
        xa.setPrefWidth(330);
        HBox.setHgrow(tinh, Priority.ALWAYS);
        HBox.setHgrow(xa, Priority.ALWAYS);
        VBox.setVgrow(list_tinh, Priority.ALWAYS);
        VBox.setVgrow(list_xa, Priority.ALWAYS);
        HBox danhSach = new HBox(12, tinh, xa);
        VBox.setVgrow(danhSach, Priority.ALWAYS);
        lb_diaChi.setWrapText(true);
        VBox noiDung = new VBox(10, danhSach, new Label("Địa chỉ chi tiết"), txt_chiTiet, lb_diaChi);
        noiDung.setPadding(new Insets(10));
        noiDung.setPrefSize(680, 460);
        getDialogPane().setContent(noiDung);
        getDialogPane().getButtonTypes().addAll(btnChon, new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE));
        getDialogPane().lookupButton(btnChon).setDisable(true);
        txt_timXa.setDisable(true);
        txt_timTinh.textProperty().addListener((o, cu, moi) -> napTinh());
        txt_timXa.textProperty().addListener((o, cu, moi) -> napXa());
        list_tinh.getSelectionModel().selectedItemProperty().addListener((o, cu, moi) -> {
            txt_timXa.clear();
            txt_timXa.setDisable(moi == null);
            napXa();
        });
        list_xa.getSelectionModel().selectedItemProperty().addListener((o, cu, moi) -> capNhatDiaChi());
        txt_chiTiet.textProperty().addListener((o, cu, moi) -> capNhatDiaChi());
        setResultConverter(nut -> nut == btnChon ? ghepDiaChi() : null);
        napTinh();
        ganDiaChiCu(diaChiCu);
        setResizable(true);
    }

    /** Nạp tính. */
    private void napTinh() {
        DonVi daChon = list_tinh.getSelectionModel().getSelectedItem();
        list_tinh.setItems(FXCollections.observableArrayList(danhMuc.timTinh(txt_timTinh.getText())));
        if (daChon != null && list_tinh.getItems().contains(daChon)) list_tinh.getSelectionModel().select(daChon);
    }

    /** Nạp xã. */
    private void napXa() {
        DonVi tinh = list_tinh.getSelectionModel().getSelectedItem();
        DonVi daChon = list_xa.getSelectionModel().getSelectedItem();
        list_xa.setItems(FXCollections.observableArrayList(danhMuc.timXa(
                tinh == null ? null : tinh.getMa(), txt_timXa.getText())));
        list_xa.setPlaceholder(new Label(tinh == null ? "Chọn tỉnh / thành phố trước."
                : "Không tìm thấy phường / xã phù hợp."));
        if (daChon != null && list_xa.getItems().contains(daChon)) list_xa.getSelectionModel().select(daChon);
        capNhatDiaChi();
    }

    /** Cập nhật địa chỉ. */
    private void capNhatDiaChi() {
        boolean hopLe = list_tinh.getSelectionModel().getSelectedItem() != null
                && list_xa.getSelectionModel().getSelectedItem() != null;
        getDialogPane().lookupButton(btnChon).setDisable(!hopLe);
        lb_diaChi.setText(hopLe ? ghepDiaChi() : "Chọn tỉnh / thành phố và phường / xã.");
    }

    /**
     * Ghép địa chỉ chi tiết với đơn vị hành chính đã chọn.
     * @return địa chỉ đã ghép từ các phần trên biểu mẫu
     */
    private String ghepDiaChi() {
        DonVi tinh = list_tinh.getSelectionModel().getSelectedItem();
        DonVi xa = list_xa.getSelectionModel().getSelectedItem();
        if (tinh == null || xa == null) return "";
        String chiTiet = txt_chiTiet.getText().trim();
        return (chiTiet.isEmpty() ? "" : chiTiet + ", ") + xa.getTen() + ", " + tinh.getTen();
    }

    /**
     * Gán địa chỉ cũ.
     * @param diaChiCu địa chỉ cũ
     */
    private void ganDiaChiCu(String diaChiCu) {
        if (diaChiCu == null || diaChiCu.isBlank()) return;
        for (DonVi tinh : danhMuc.timTinh("")) {
            for (DonVi xa : danhMuc.timXa(tinh.getMa(), "")) {
                String duoi = xa.getTen() + ", " + tinh.getTen();
                if (diaChiCu.equals(duoi) || diaChiCu.endsWith(", " + duoi)) {
                    list_tinh.getSelectionModel().select(tinh);
                    list_tinh.scrollTo(tinh);
                    list_xa.getSelectionModel().select(xa);
                    list_xa.scrollTo(xa);
                    txt_chiTiet.setText(diaChiCu.equals(duoi) ? ""
                            : diaChiCu.substring(0, diaChiCu.length() - duoi.length() - 2));
                    return;
                }
            }
        }
        // Địa chỉ cũ chưa theo danh mục: giữ nguyên để người dùng tự sửa phần chi tiết.
        txt_chiTiet.setText(diaChiCu);
    }
}
