package gui;

import java.util.List;
import java.util.function.Function;
import javafx.animation.PauseTransition;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.Duration;
import util.MaThongBao;

/**
 * Hành vi tìm khi gõ dùng chung cho ba danh mục quản lý; nguồn dữ liệu do BUS cung cấp.
 * @param <T> kiểu dữ liệu của một dòng trong bảng
 */
public final class TimKiemDanhMuc<T> {
    /** Ô nhập từ khóa. */
    private final TextField tuKhoa;
    /** Bảng hiển thị các mục khớp từ khóa. */
    private final TableView<T> bang;
    /** Nhãn thông tin. */
    private final Label thongTin;
    /** Tìm. */
    private final Function<String, ? extends List<T>> tim;
    /** Khoảng đợi sau lần gõ cuối trước khi thực hiện tìm kiếm. */
    private final PauseTransition choGo = new PauseTransition(Duration.millis(180));

    /**
     * Khởi tạo tìm kiếm danh mục và gắn các điều khiển.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param bang bảng
     * @param thongTin thông tin
     * @param tim thao tác tìm kiếm
     * @param boLuaChon thao tác xóa lựa chọn hiện tại
     */
    public TimKiemDanhMuc(TextField tuKhoa, TableView<T> bang, Label thongTin,
            Function<String, ? extends List<T>> tim, Runnable boLuaChon) {
        this.tuKhoa = tuKhoa;
        this.bang = bang;
        this.thongTin = thongTin;
        this.tim = tim;
        bang.managedProperty().bind(bang.visibleProperty());
        bang.setPlaceholder(new Label(MaThongBao.QL_KHONG_KHOP));
        anDanhSach();
        choGo.setOnFinished(e -> taiLai());
        tuKhoa.textProperty().addListener((o, cu, moi) -> {
            choGo.stop();
            boLuaChon.run();
            anDanhSach();
            if (!moi.isBlank()) {
                thongTin.setText(MaThongBao.QL_DANG_TIM);
                choGo.playFromStart();
            }
        });
        tuKhoa.setOnAction(e -> { taiLai(); e.consume(); });
        // Màn đã rời khỏi scene không tiếp tục truy vấn bằng session khác.
        tuKhoa.sceneProperty().addListener((o, cu, moi) -> {
            if (moi == null) choGo.stop();
        });
    }

    /** Nạp lại danh sách danh mục theo từ khóa hiện tại. */
    public void taiLai() {
        choGo.stop();
        String tu = tuKhoa.getText().trim();
        anDanhSach();
        if (tu.isEmpty()) return;
        try {
            bang.getItems().setAll(tim.apply(tu));
            bang.setVisible(true);
            thongTin.setText(bang.getItems().isEmpty() ? MaThongBao.QL_KHONG_KHOP
                    : bang.getItems().size() + " kết quả phù hợp");
        } catch (RuntimeException ex) {
            thongTin.setText(MaThongBao.TB08.equals(ex.getMessage()) ? MaThongBao.TB08 : MaThongBao.QL_LOI_TIM);
        }
    }

    /** Xóa tìm kiếm. */
    public void xoaTimKiem() {
        choGo.stop();
        tuKhoa.clear();
        anDanhSach();
    }

    /** Ẩn nội dung bảng và hiển thị hướng dẫn tìm kiếm. */
    private void anDanhSach() {
        bang.getSelectionModel().clearSelection();
        bang.getItems().clear();
        bang.setVisible(false);
        thongTin.setText(MaThongBao.QL_NHAP_TIM);
    }
}
