package gui;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import main.App;
import entity.ChucVu;
import entity.SessionContext;
import util.AlertUtil;
import entity.Quyen;
import util.QuyenUtil;

/**
 * Màn hình chính: màu nhận diện riêng theo vai trò (Quản lý / Lễ tân / Bác sĩ)
 * + hỗ trợ mở nhiều cửa sổ tài khoản nhân viên song song để demo.
 */
public class GD_Chinh_Controller {

    /** Khung chứa các thành phần của màn hình chính. */
    @FXML private BorderPane rootPane;
    /** Khung nội dung. */
    @FXML private StackPane khungNoiDung;
    /** Khung chứa các mục điều hướng. */
    @FXML private VBox vb_menu;
    /** Nút đăng xuất. */
    @FXML private Button btn_dangXuat;
    /** Ký hiệu đại diện cho người dùng. */
    @FXML private Label lb_avatar;
    /** Nhãn họ tên của người đang đăng nhập. */
    @FXML private Label lb_chipTen;
    /** Nhãn chức vụ của người đang đăng nhập. */
    @FXML private Label lb_chipVaiTro;
    /** Nhãn vai trò của nhân viên đang làm việc. */
    @FXML private Label lb_roleBanner;

    /** Bộ điều khiển của màn hình đang hiển thị. */
    private Object controllerDangMo;

    /**
     * Kiểm tra có thể rời màn hình khi còn dữ liệu chưa lưu.
     * @return true nếu được phép rời màn hình
     */
    public boolean choPhepRoi() { return !(controllerDangMo instanceof GD_KhamBenh_Controller bs) || bs.choPhepRoi(); }

    /** Ánh xạ màn hình với nút điều hướng. */
    private final Map<String, Button> nutMap = new HashMap<>();
    /** Biểu tượng của từng mục điều hướng. */
    private final Map<String, String> iconMap = new HashMap<>();
    /** Kích thước biểu tượng cho từng nút. */
    private final Map<String, Integer> iconSizeMap = new HashMap<>();
    /** Nhóm cha chứa từng màn hình con (để tự mở nhóm khi điều hướng). */
    private final Map<String, VBox> nhomChaMap = new HashMap<>();
    /** Nút cha tương ứng với mỗi VBox nhóm con. */
    private final Map<VBox, Button> nutNhomMap = new HashMap<>();

    private record MucCon(String tieuDe, String iconFile, String fxml, Quyen quyen) {}

    /**
     * Đổi biểu tượng điều hướng theo trạng thái chọn.
     * @param fxml tên tài nguyên FXML
     * @param dangChon đang chọn
     */
    private void doiIcon(String fxml, boolean dangChon) {
        Button b = nutMap.get(fxml);
        if (b == null) return;
        String iconFile = iconMap.get(fxml);
        if (iconFile == null) return;
        String ten = dangChon ? iconFile.replace(".png", "_w.png") : iconFile;
        java.net.URL url = App.class.getResource("/pic/" + ten);
        if (url == null) return;
        int sz = iconSizeMap.getOrDefault(fxml, 26);
        b.setGraphic(new ImageView(new Image(url.toString(), sz, sz, true, true)));
    }

    /** Thiết lập dữ liệu và gắn sự kiện cho màn hình chính. */
    @FXML
    private void initialize() {
        App.ganManHinhChinh(this);
        SessionContext s = App.session;
        String ten = s == null ? "" : s.getHoTen();
        String[] tu = ten.trim().split("\\s+");
        lb_avatar.setText(tu.length == 0 || tu[0].isEmpty() ? "?" :
                (tu[0].substring(0, 1) + (tu.length > 1 ? tu[tu.length - 1].substring(0, 1) : "")).toUpperCase());
        lb_chipTen.setText(ten);
        String roleText = s == null || s.getChucVu() == null ? "—" : s.getChucVu().toString();
        lb_chipVaiTro.setText(roleText);

        // Áp bảng màu nhận diện riêng cho từng Actor
        if (rootPane != null && s != null && s.getChucVu() != null) {
            rootPane.getStyleClass().removeAll("actor-quanly", "actor-letan", "actor-bacsi");
            switch (s.getChucVu()) {
                case QUAN_LY -> {
                    rootPane.getStyleClass().add("actor-quanly");
                    if (lb_roleBanner != null) lb_roleBanner.setText("QUẢN LÝ PHÒNG KHÁM");
                }
                case LE_TAN -> {
                    rootPane.getStyleClass().add("actor-letan");
                    if (lb_roleBanner != null) lb_roleBanner.setText("LỄ TÂN & THU NGÂN");
                }
                case BAC_SI -> {
                    rootPane.getStyleClass().add("actor-bacsi");
                    if (lb_roleBanner != null) lb_roleBanner.setText("BÁC SĨ ĐIỀU TRỊ");
                }
                default -> {
                    if (lb_roleBanner != null) lb_roleBanner.setText(roleText.toUpperCase());
                }
            }
        }

        boolean laQuanLy = s != null && s.getChucVu() == ChucVu.QUAN_LY;
        if (laQuanLy) {
            themNhom("Quản lý danh mục", "icon_users.png",
                    new MucCon("Quản lý nhân viên", "icon_users.png", "GD_QLNhanVien", Quyen.QL_NHAN_VIEN),
                    new MucCon("Quản lý dịch vụ", "icon_tooth.png", "GD_QLDichVu", Quyen.QL_DICH_VU),
                    new MucCon("Quản lý hàng hóa", "icon_folder.png", "GD_QLHangHoa", Quyen.QL_HANG_HOA));
            themNhom("Giám sát thu ngân", "icon_dollar.png",
                    new MucCon("Giám sát ca thu ngân", "icon_receipt.png", "KetCa", Quyen.XEM_BAO_CAO),
                    new MucCon("Giám sát hóa đơn", "icon_dollar.png", "SoThu", Quyen.XEM_BAO_CAO));
            themNhom("Thống kê & Báo cáo", "icon_chart.png",
                    new MucCon("Thu chi và thống kê", "icon_chart.png", "ThuChi", Quyen.XEM_BAO_CAO),
                    new MucCon("Báo cáo lượt khám", "icon_chart.png", "GD_BaoCao", Quyen.XEM_BAO_CAO));
            them("Phân ca làm việc", "icon_calendar.png", "LichLam", Quyen.XEM_TONG_QUAN);
        } else {
            them("Nhận / Chốt ca", "icon_receipt.png", "KetCa", Quyen.QL_CA_THU_NGAN);
            themNhom("Tiếp nhận & Hồ sơ", "icon_folder.png",
                    new MucCon("Hồ sơ bệnh nhân", "icon_folder.png", "GD_QLBenhNhan", Quyen.QL_HO_SO_BENH_NHAN),
                    new MucCon("Lịch hẹn", "icon_clock.png", "LichHen", Quyen.LAP_PHIEU_KHAM));
            themNhom("Khám bệnh", "icon_stethoscope.png",
                    new MucCon("Khám và điều trị", "icon_stethoscope.png", "GD_KhamBenh", Quyen.KHAM_BENH),
                    new MucCon("Lịch sử khám", "icon_history.png", "GD_LichSuKham", Quyen.XEM_LICH_SU_KHAM));
            them("Hóa đơn và thanh toán", "icon_dollar.png", "SoThu", Quyen.THU_TIEN);
            them("Lịch làm việc", "icon_calendar.png", "LichLam", Quyen.XEM_TONG_QUAN);
        }

        moTongQuan();
    }

    /** Mở màn hình ảnh bìa mặc định khi vừa đăng nhập. */
    public void moTongQuan() {
        if (!choPhepRoi()) return;
        controllerDangMo = null;
        khungNoiDung.setMinSize(0, 0);
        java.net.URL url = App.class.getResource("/pic/dashboard_clinic.png");
        if (url != null) {
            ImageView iv = new ImageView(new Image(url.toString()));
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            iv.fitWidthProperty().bind(khungNoiDung.widthProperty());
            iv.fitHeightProperty().bind(khungNoiDung.heightProperty());
            khungNoiDung.getChildren().setAll(iv);
        } else {
            khungNoiDung.getChildren().clear();
        }
        nutMap.forEach((k, b) -> {
            b.getStyleClass().remove("active");
            doiIcon(k, false);
        });
    }

    /** Đăng xuất sau khi màn hình hiện tại cho phép rời. */
    @FXML
    private void dangXuat() {
        App.dangXuat();
    }

    /**
     * Nạp giao diện từ tệp FXML vào khung làm việc chính.
     * @param tenFxml tên FXML
     */
    public void moFxml(String tenFxml) {
        if (!choPhepRoi()) return;
        try {
            Node node = switch (tenFxml) {
                case "SoThu", "GD_ThuTien", "GD_ThuPhi" -> new ThanhToanView();
                case "KetCa", "GD_ChotCa" -> new ChotCaView();
                case "LichHen" -> new LichPhongKhamView(true);
                case "LichLam" -> new LichPhongKhamView(false);
                case "ThuChi" -> new ThuChiView();
                default -> null;
            };
            if (node == null) {
                FXMLLoader loader = new FXMLLoader(App.class.getResource("/gui/" + tenFxml + ".fxml"));
                node = loader.load();
                controllerDangMo = loader.getController();
            } else controllerDangMo = node;
            khungNoiDung.getChildren().setAll(node);
            nutMap.forEach((k, b) -> {
                b.getStyleClass().remove("active");
                doiIcon(k, false);
            });
            Button b = nutMap.get(tenFxml);
            if (b != null) {
                b.getStyleClass().add("active");
                doiIcon(tenFxml, true);
            }
            VBox nhomCha = nhomChaMap.get(tenFxml);
            if (nhomCha != null && !nhomCha.isVisible()) {
                chuyenTrangThaiNhom(nhomCha);
            }
        } catch (IOException | RuntimeException ex) {
            AlertUtil.baoLoi("Không mở được màn hình " + tenFxml + ": " + ex.getMessage());
        }
    }

    /**
     * Đóng/mở nhóm menu con theo kiểu accordion.
     */
    private void chuyenTrangThaiNhom(VBox hopCon) {
        boolean dangMo = hopCon.isVisible();
        nutNhomMap.forEach((box, btn) -> {
            boolean mo = (box == hopCon) && !dangMo;
            box.setVisible(mo);
            box.setManaged(mo);
            btn.getStyleClass().remove("expanded");
            if (mo) btn.getStyleClass().add("expanded");
        });
    }

    /**
     * Thêm một nhóm chức năng có các mục con xổ xuống khi bấm.
     */
    private void themNhom(String tieuDe, String iconFile, MucCon... cacMuc) {
        java.util.List<MucCon> hopLe = new java.util.ArrayList<>();
        for (MucCon m : cacMuc) {
            if (QuyenUtil.coQuyen(App.session, m.quyen())) hopLe.add(m);
        }
        if (hopLe.isEmpty()) return;
        if (hopLe.size() == 1) {
            MucCon m = hopLe.get(0);
            them(m.tieuDe(), m.iconFile(), m.fxml(), m.quyen());
            return;
        }
        Button btnCha = new Button(tieuDe);
        btnCha.setWrapText(true);
        java.net.URL url = App.class.getResource("/pic/" + iconFile);
        if (url != null) {
            btnCha.setGraphic(new ImageView(new Image(url.toString(), 32, 32, true, true)));
        }
        btnCha.getStyleClass().add("menu-group-btn");
        btnCha.setMaxWidth(Double.MAX_VALUE);

        VBox hopCon = new VBox();
        hopCon.getStyleClass().add("menu-sub-box");
        hopCon.setVisible(false);
        hopCon.setManaged(false);

        for (MucCon m : hopLe) {
            Button btnCon = new Button(m.tieuDe());
            btnCon.setWrapText(true);
            java.net.URL subUrl = App.class.getResource("/pic/" + m.iconFile());
            if (subUrl != null) {
                btnCon.setGraphic(new ImageView(new Image(subUrl.toString(), 24, 24, true, true)));
            }
            btnCon.getStyleClass().add("menu-sub-btn");
            btnCon.setMaxWidth(Double.MAX_VALUE);
            btnCon.setOnAction(e -> moFxml(m.fxml()));
            hopCon.getChildren().add(btnCon);
            nutMap.put(m.fxml(), btnCon);
            iconMap.put(m.fxml(), m.iconFile());
            iconSizeMap.put(m.fxml(), 24);
            nhomChaMap.put(m.fxml(), hopCon);
        }

        btnCha.setOnAction(e -> chuyenTrangThaiNhom(hopCon));
        nutNhomMap.put(hopCon, btnCha);
        vb_menu.getChildren().addAll(btnCha, hopCon);
    }

    /**
     * Thêm mục điều hướng đơn vào trình đơn theo vai trò.
     * @param tieuDe tiêu đề
     * @param iconFile tệp biểu tượng
     * @param fxml tên tài nguyên FXML
     * @param quyen quyền thao tác
     */
    private void them(String tieuDe, String iconFile, String fxml, Quyen quyen) {
        if (!QuyenUtil.coQuyen(App.session, quyen)) return;
        Button b = new Button(tieuDe);
        b.setWrapText(true);
        java.net.URL url = App.class.getResource("/pic/" + iconFile);
        if (url != null) {
            b.setGraphic(new ImageView(new Image(url.toString(), 32, 32, true, true)));
        }
        b.getStyleClass().add("menu-btn");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> moFxml(fxml));
        vb_menu.getChildren().add(b);
        nutMap.put(fxml, b);
        iconMap.put(fxml, iconFile);
        iconSizeMap.put(fxml, 32);
    }

    /** Đóng cửa sổ ứng dụng. */
    @FXML
    private void dongUngDung() {
        App.dongUngDung();
    }
}
