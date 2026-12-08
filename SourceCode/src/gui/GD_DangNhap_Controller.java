package gui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import main.App;
import bus.TaiKhoan_BUS;
import entity.SessionContext;

/** Nhận thông tin đăng nhập và mở màn hình theo phiên đã xác thực. */
public class GD_DangNhap_Controller {

    /** Ô nhập tài khoản. */
    @FXML private TextField txt_taiKhoan;
    /** Ô nhập mật khẩu. */
    @FXML private PasswordField txt_matKhau;
    /** Ô nhập mật khẩu hiện. */
    @FXML private TextField txt_matKhauHien;
    /** Nút chuyển chế độ hiển thị mật khẩu. */
    @FXML private Button btn_eye;
    /** Biểu tượng thể hiện chế độ hiển thị mật khẩu. */
    @FXML private ImageView img_eye;
    /** Nút đăng nhập. */
    @FXML private Button btn_dangNhap;
    /** Nhãn thông báo. */
    @FXML private Label lb_thongBao;

    /** Hiện mật khẩu. */
    private boolean hienMatKhau = false;

    /** Thiết lập dữ liệu và gắn sự kiện cho màn hình đăng nhập. */
    @FXML
    private void initialize() {
        txt_taiKhoan.setText("NV0001");
        txt_matKhau.setText("123456");
    }

    /** Chuyển giữa chế độ che và hiện mật khẩu trên biểu mẫu. */
    @FXML
    private void anHienMatKhau() {
        hienMatKhau = !hienMatKhau;
        if (hienMatKhau) {
            txt_matKhauHien.setText(txt_matKhau.getText());
            txt_matKhauHien.setVisible(true);
            txt_matKhauHien.setManaged(true);
            txt_matKhau.setVisible(false);
            txt_matKhau.setManaged(false);
        } else {
            txt_matKhau.setText(txt_matKhauHien.getText());
            txt_matKhau.setVisible(true);
            txt_matKhau.setManaged(true);
            txt_matKhauHien.setVisible(false);
            txt_matKhauHien.setManaged(false);
        }
    }

    /** Gửi thông tin xác thực và mở cửa sổ làm việc khi đăng nhập thành công. */
    @FXML
    private void dangNhap() {
        try {
            SessionContext s = TaiKhoan_BUS.dangNhap(txt_taiKhoan.getText().trim(),
                    hienMatKhau ? txt_matKhauHien.getText() : txt_matKhau.getText());
            App.session = s;
            App.setRoot("GD_Chinh");
            App.maximizeChinh();
        } catch (RuntimeException ex) {
            lb_thongBao.setText(ex.getMessage());
        }
    }

    /** Đóng cửa sổ ứng dụng. */
    @FXML
    private void dongUngDung() {
        Stage stage = (Stage) btn_dangNhap.getScene().getWindow();
        stage.close();
    }

    /** Hiển thị hướng dẫn khi nhân viên quên mật khẩu. */
    @FXML
    private void quenMatKhau() {
        lb_thongBao.setText("Vui lòng liên hệ quản lý để được cấp lại mật khẩu.");
    }
}
