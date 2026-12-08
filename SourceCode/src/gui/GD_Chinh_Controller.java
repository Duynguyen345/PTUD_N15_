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
        b.setGraphic(new ImageView(new Image(url.toString(), 22, 22, true, true)));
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

        them("Hồ sơ bệnh nhân", "icon_folder.png", "GD_QLBenhNhan", Quyen.QL_HO_SO_BENH_NHAN);
        them("Hóa đơn và thanh toán", "icon_dollar.png", "SoThu", s != null && s.getChucVu() == ChucVu.QUAN_LY ? Quyen.XEM_BAO_CAO : Quyen.THU_TIEN);
        them("Lịch hẹn", "icon_clock.png", "LichHen", Quyen.LAP_PHIEU_KHAM);
        them("Lịch làm việc", "icon_clock.png", "LichLam", Quyen.XEM_TONG_QUAN);
        them("Thu chi và thống kê", "icon_chart.png", "ThuChi", Quyen.XEM_BAO_CAO);
        them("Chốt ca", "icon_receipt.png", "KetCa", s != null && s.getChucVu() == ChucVu.QUAN_LY ? Quyen.XEM_BAO_CAO : Quyen.QL_CA_THU_NGAN);
        them("Khám và điều trị", "icon_stethoscope.png", "GD_KhamBenh", Quyen.KHAM_BENH);
        them("Lịch sử khám", "icon_history.png", "GD_LichSuKham", Quyen.XEM_LICH_SU_KHAM);
        them("Quản lý hàng hóa", "icon_folder.png", "GD_QLHangHoa", Quyen.QL_HANG_HOA);
        them("Quản lý nhân viên", "icon_users.png", "GD_QLNhanVien", Quyen.QL_NHAN_VIEN);
        them("Quản lý dịch vụ", "icon_tooth.png", "GD_QLDichVu", Quyen.QL_DICH_VU);
        them("Báo cáo lượt khám", "icon_chart.png", "GD_BaoCao", Quyen.XEM_BAO_CAO);

        moTongQuan();
    }

    /** Mở tổng quan. */
    public void moTongQuan() {
        SessionContext s = App.session;
        if (s == null || s.getChucVu() == null) return;
        String macDinh = switch (s.getChucVu()) {
            case LE_TAN -> "GD_QLBenhNhan";
            case BAC_SI -> "GD_KhamBenh";
            case QUAN_LY -> "ThuChi";
            default -> "LichLam";
        };
        moFxml(macDinh);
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
        } catch (IOException | RuntimeException ex) {
            AlertUtil.baoLoi("Không mở được màn hình " + tenFxml + ": " + ex.getMessage());
        }
    }

    /**
     * Thêm mục điều hướng vào trình đơn theo vai trò.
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
            b.setGraphic(new ImageView(new Image(url.toString(), 22, 22, true, true)));
        }
        b.getStyleClass().add("menu-btn");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> moFxml(fxml));
        vb_menu.getChildren().add(b);
        nutMap.put(fxml, b);
        iconMap.put(fxml, iconFile);
    }

    /** Đóng cửa sổ ứng dụng. */
    @FXML
    private void dongUngDung() {
        App.dongUngDung();
    }
}
