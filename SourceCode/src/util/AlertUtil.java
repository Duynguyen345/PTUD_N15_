package util;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Window;
import main.App;

/** Tạo hộp thoại thông tin, xác nhận và báo lỗi dùng chung trong ứng dụng. */
public final class AlertUtil {
    /** Dùng lớp qua các thành viên tĩnh. */
    private AlertUtil() { }

    /**
     * Tìm cửa sổ đang hiển thị để làm chủ hộp thoại.
     * @return cửa sổ chủ hoặc null nếu chưa có cửa sổ nào hiển thị
     */
    private static Window activeOwner() {
        return Window.getWindows().stream()
                .filter(w -> w.isShowing() && w.isFocused())
                .findFirst()
                .orElseGet(() -> Window.getWindows().stream().filter(Window::isShowing).findFirst().orElse(null));
    }

    /**
     * Tạo hộp thoại với tiêu đề, nội dung và các nút đã chọn.
     * @param type kiểu đối tượng cần dùng
     * @param title tiêu đề hiển thị
     * @param header tiêu đề trong hộp thoại
     * @param message nội dung thông báo
     * @param buttons các nút được phép chọn
     * @return hộp thoại thông báo
     */
    private static Alert build(Alert.AlertType type, String title, String header, String message, ButtonType... buttons) {
        Alert a = new Alert(type, "", buttons);
        Window owner = activeOwner();
        if (owner != null) a.initOwner(owner);
        a.setTitle(title);
        a.setHeaderText(header);
        a.setResizable(true);
        Label content = new Label(message == null || message.isBlank() ? MaThongBao.TB09 : message);
        content.setWrapText(true);
        content.setMaxWidth(560);
        boolean laLoi = type == Alert.AlertType.ERROR;
        content.setStyle("-fx-font-size: 13.5px; -fx-text-fill: " + (laLoi ? "#DC2626" : "#1E293B") + "; -fx-padding: 6 4 6 4;");
        var pane = a.getDialogPane();
        if (laLoi) {
            a.setGraphic(null);
            pane.setGraphic(null);
            pane.getStyleClass().add("app-alert-error");
        }
        pane.setContent(content);
        pane.setMinWidth(460);
        pane.setPrefWidth(520);
        var css = App.class.getResource("/gui/ungdung.css");
        if (css != null) pane.getStylesheets().add(css.toExternalForm());
        pane.getStyleClass().add("app-alert");
        return a;
    }

    /**
     * Hiển thị lỗi thao tác và chờ người dùng đóng thông báo.
     * @param message nội dung thông báo
     */
    public static void baoLoi(String message) {
        if (!Platform.isFxApplicationThread()) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    message == null || message.isBlank() ? MaThongBao.TB09 : message,
                    "Lỗi", javax.swing.JOptionPane.ERROR_MESSAGE);
            return;
        }
        build(Alert.AlertType.ERROR, "Thông báo lỗi", "Không thể thực hiện thao tác", message, ButtonType.OK).showAndWait();
    }

    /**
     * Hiển thị thông tin cho người dùng.
     * @param message nội dung thông báo
     */
    public static void baoThongTin(String message) {
        if (!Platform.isFxApplicationThread()) {
            javax.swing.JOptionPane.showMessageDialog(null, message, "Thông báo",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        build(Alert.AlertType.INFORMATION, "Thông báo", null, message, ButtonType.OK).showAndWait();
    }

    /**
     * Hỏi người dùng có đồng ý tiếp tục thao tác.
     * @param message nội dung thông báo
     * @return true nếu người dùng đồng ý
     */
    public static boolean xacNhan(String message) {
        if (!Platform.isFxApplicationThread()) {
            return javax.swing.JOptionPane.showConfirmDialog(null, message, "Xác nhận",
                    javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.QUESTION_MESSAGE)
                    == javax.swing.JOptionPane.OK_OPTION;
        }
        return build(Alert.AlertType.CONFIRMATION, "Xác nhận thao tác", null, message,
                ButtonType.OK, ButtonType.CANCEL).showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
}
