package main;

import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import connectDB.ConnectDB;
import entity.SessionContext;
import gui.GD_Chinh_Controller;

/** Quản lý cửa sổ chính, phiên đăng nhập và việc chuyển màn hình JavaFX. */
public class App extends Application {

    /** Phiên của nhân viên đang đăng nhập. */
    public static SessionContext session;
    /** Cửa sổ chính của ứng dụng. */
    private static Stage primaryStage;
    /** Nội dung cửa sổ JavaFX. */
    private static Scene scene;
    /** Màn hình chính. */
    private static GD_Chinh_Controller manHinhChinh;
    /** Yêu cầu chuyển màn hình. */
    private static Object yeuCauChuyenManHinh;

    /**
     * Lấy cửa sổ JavaFX chính để gắn màn hình hoặc hộp thoại.
     * @return cửa sổ JavaFX
     */
    public static Stage layCuaSoChinh() {
        return primaryStage;
    }

    /**
     * Gán màn hình chính.
     * @param controller bộ điều khiển của màn hình
     */
    public static void ganManHinhChinh(GD_Chinh_Controller controller) {
        manHinhChinh = controller;
    }

    /**
     * Lấy yêu cầu chuyển màn hình.
     * @return đối tượng
     */
    public static Object layYeuCauChuyenManHinh() {
        Object yeuCau = yeuCauChuyenManHinh;
        yeuCauChuyenManHinh = null;
        return yeuCau;
    }

    /**
     * Mở màn hình ứng với mục điều hướng được chọn.
     * @param tenFxml tên FXML
     * @param yeuCau yêu cầu
     */
    public static void moManHinh(String tenFxml, Object yeuCau) {
        yeuCauChuyenManHinh = yeuCau;
        if (manHinhChinh != null) manHinhChinh.moFxml(tenFxml);
    }

    /** Cập nhật tiêu đề cửa sổ theo phiên đang làm việc. */
    public static void capNhatTieuDeCuaSo() {
        if (primaryStage == null) return;
        if (session == null) {
            primaryStage.setTitle("Nha khoa Sài Gòn — Đăng nhập");
        } else {
            String role = session.getChucVu() == null ? "" : "[" + session.getChucVu().toString() + "] ";
            primaryStage.setTitle(role + session.getHoTen() + " (" + session.getMaNhanVien() + ") — Nha khoa Sài Gòn");
        }
    }

    /** Kết thúc phiên làm việc hiện tại. */
    public static void dangXuat() {
        if (manHinhChinh != null && !manHinhChinh.choPhepRoi()) return;
        session = null;
        manHinhChinh = null;
        yeuCauChuyenManHinh = null;
        capNhatTieuDeCuaSo();
        setRoot("GD_DangNhap");
    }

    /** Phóng to cửa sổ làm việc chính. */
    public static void maximizeChinh() {
        if (primaryStage != null) primaryStage.setMaximized(true);
    }

    /** Tiêu de. */
    private static final java.util.Map<String, String> TIEU_DE = java.util.Map.ofEntries(
            java.util.Map.entry("GD_QLBenhNhan", "Quản lý hồ sơ bệnh nhân"),
            java.util.Map.entry("GD_ThuPhi", "Thanh toán hóa đơn"),
            java.util.Map.entry("GD_KhamBenh", "Khám và điều trị"),
            java.util.Map.entry("GD_QLNhanVien", "Quản lý nhân viên & tài khoản"),
            java.util.Map.entry("GD_QLDichVu", "Quản lý dịch vụ"),
            java.util.Map.entry("GD_BaoCao", "Báo cáo lượt khám"));

    /**
     * Gắn theme chung cho mọi Scene (gui/ungdung.css).
     * @param sc scene
     */
    public static void ganTheme(Scene sc) {
        var css = App.class.getResource("/gui/ungdung.css");
        if (css != null && !sc.getStylesheets().contains(css.toExternalForm())) {
            sc.getStylesheets().add(css.toExternalForm());
        }
    }

    /** Đóng cửa sổ ứng dụng. */
    public static void dongUngDung() {
        if (manHinhChinh == null || manHinhChinh.choPhepRoi()) javafx.application.Platform.exit();
    }

    /**
     * Thay nội dung đang hiển thị trong cửa sổ chính.
     * @param tenFxml tên FXML
     */
    public static void setRoot(String tenFxml) {
        try {
            Parent root = FXMLLoader.load(App.class.getResource("/gui/" + tenFxml + ".fxml"));
            if (scene == null) {
                scene = new Scene(root);
            } else {
                scene.setRoot(root);
            }
            ganTheme(scene);
            if (primaryStage != null) {
                primaryStage.setScene(scene);
                capNhatTieuDeCuaSo();
            }
        } catch (IOException ex) {
            throw new RuntimeException("Không mở được màn hình " + tenFxml + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Mở cửa sổ con và chờ người dùng đóng trước khi tiếp tục.
     * @param tenFxml tên FXML
     */
    public static void openModal(String tenFxml) {
        openModal(tenFxml, 0, 0);
    }

    /**
     * Mở cửa sổ con và chờ người dùng hoàn tất thao tác.
     * @param tenFxml tên FXML
     * @param width chiều rộng
     * @param height chiều cao
     */
    public static void openModal(String tenFxml, double width, double height) {
        try {
            Parent root = FXMLLoader.load(App.class.getResource("/gui/" + tenFxml + ".fxml"));
            Stage modal = new Stage();
            modal.initOwner(primaryStage);
            modal.initModality(Modality.WINDOW_MODAL);
            modal.setTitle(TIEU_DE.getOrDefault(tenFxml, "Phòng khám Nha khoa Sài Gòn"));
            Scene sc = new Scene(root);
            ganTheme(sc);
            modal.setScene(sc);
            if (width > 0) modal.setWidth(width);
            if (height > 0) modal.setHeight(height);
            modal.showAndWait();
        } catch (IOException ex) {
            throw new RuntimeException("Không mở được màn hình " + tenFxml + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Khởi tạo cửa sổ chính của ứng dụng JavaFX.
     * @param stage cửa sổ JavaFX của ứng dụng
     */
    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        primaryStage.initStyle(StageStyle.UNDECORATED);
        try {
            ConnectDB.getInstance().connect();
        } catch (RuntimeException ex) {
            System.err.println("[LOI KET NOI CSDL] " + ex.getMessage());
            ex.printStackTrace(System.err);
            Alert a = new Alert(Alert.AlertType.ERROR,
                    "Không thể kết nối SQL Server. Kiểm tra db.properties và DATA/README.md.\nChi tiết: "
                            + ex.getMessage(),
                    ButtonType.OK);
            a.setHeaderText("Lỗi kết nối CSDL");
            a.showAndWait();
            return;
        }
        setRoot("GD_DangNhap");
        capNhatTieuDeCuaSo();
        var iconUrl = App.class.getResource("/pic/logo_glow.png");
        if (iconUrl != null) primaryStage.getIcons().add(new javafx.scene.image.Image(iconUrl.toString()));
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(640);
        primaryStage.setMaximized(true);
        primaryStage.setOnCloseRequest(e -> { if (manHinhChinh != null && !manHinhChinh.choPhepRoi()) e.consume(); });
        primaryStage.show();
    }

    /**
     * Khởi động ứng dụng quản lý phòng khám.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args) {
        launch(args);
    }
}
