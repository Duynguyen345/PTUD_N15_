package util;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Window;
import main.App;

/** Hộp thoại thông báo JavaFX đồng bộ theme & kích thước chuẩn (thay JOptionPane cũ). */
public final class AlertUtil {
    private AlertUtil() { }

    private static Window activeOwner() {
        return Window.getWindows().stream()
                .filter(w -> w.isShowing() && w.isFocused())
                .findFirst()
                .orElseGet(() -> Window.getWindows().stream().filter(Window::isShowing).findFirst().orElse(null));
    }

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
        content.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #1E293B; -fx-padding: 6 4 6 4;");
        var pane = a.getDialogPane();
        pane.setContent(content);
        pane.setMinWidth(460);
        pane.setPrefWidth(520);
        var css = App.class.getResource("/gui/ungdung.css");
        if (css != null) pane.getStylesheets().add(css.toExternalForm());
        pane.getStyleClass().add("app-alert");
        return a;
    }

    public static void baoLoi(String message) {
        if (!Platform.isFxApplicationThread()) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    message == null || message.isBlank() ? MaThongBao.TB09 : message,
                    "Lỗi", javax.swing.JOptionPane.ERROR_MESSAGE);
            return;
        }
        build(Alert.AlertType.ERROR, "Thông báo lỗi", "Không thể thực hiện thao tác", message, ButtonType.OK).showAndWait();
    }

    public static void baoThongTin(String message) {
        if (!Platform.isFxApplicationThread()) {
            javax.swing.JOptionPane.showMessageDialog(null, message, "Thông báo",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        build(Alert.AlertType.INFORMATION, "Thông báo", null, message, ButtonType.OK).showAndWait();
    }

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
