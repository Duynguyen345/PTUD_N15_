package gui;

import javafx.collections.FXCollections;
import javafx.application.Platform;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import main.App;
import bus.BenhNhan_BUS;
import entity.BenhNhan;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * (Tối ưu UX lễ tân) Ô tìm bệnh nhân có GỢI Ý gõ-tới-đâu-hiện-tới-đó:
 * gõ tên (kể cả không dấu), SĐT hoặc mã BN → danh sách tối đa 8 gợi ý → bấm chọn.
 * Dùng chung cho Lập phiếu khám / Thu tiền — lễ tân không phải copy SĐT giữa các màn.
 */
public class TimKiemBenhNhanBox extends VBox {

    /** Tìm kiếm. */
    private static final ExecutorService TIM_KIEM = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "tim-kiem-goi-y-benh-nhan");
        thread.setDaemon(true);
        return thread;
    });

    /** Nhận bệnh nhân được chọn từ danh sách gợi ý. */
    public interface NguoiChon {
        /**
         * Đăng ký thao tác sau khi người dùng chọn một bệnh nhân.
         * @param bn bệnh nhân
         */
        void khiChon(BenhNhan bn);
    }

    /** Ô nhập. */
    private final TextField txt = new TextField();
    /** Danh sách bệnh nhân phù hợp với từ khóa. */
    private final ListView<BenhNhan> lvGoiY = new ListView<>();
    /** Mục đang được chọn. */
    private BenhNhan daChon;
    /** Người chọn. */
    private NguoiChon nguoiChon;
    /** Đánh dấu lúc điền hồ sơ đã chọn vào ô tìm kiếm. */
    private boolean dangGanBenhNhan;
    /** Nhận biết lần tìm kiếm mới nhất khi trả kết quả gợi ý. */
    private long lanTimHienTai;
    /** Khoảng đợi trước khi truy vấn từ khóa mới. */
    private final PauseTransition treTimKiem = new PauseTransition(Duration.millis(300));

    /** Khởi tạo tìm kiếm bệnh nhân và gắn các điều khiển. */
    public TimKiemBenhNhanBox() {
        setSpacing(2);
        txt.setPromptText("Gõ tên / SĐT / mã BN — gợi ý hiện ngay khi gõ");
        lvGoiY.setPrefHeight(150);
        lvGoiY.setPlaceholder(new javafx.scene.control.Label("Đang tìm bệnh nhân…"));
        lvGoiY.setVisible(false);
        lvGoiY.setManaged(false);
        lvGoiY.setCellFactory(lv -> new ListCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param bn bệnh nhân
             * @param empty ô đang trống
             */
            @Override
            protected void updateItem(BenhNhan bn, boolean empty) {
                super.updateItem(bn, empty);
                setText(empty || bn == null ? null
                        : bn.getMaBenhNhan() + " · " + bn.getHoTen() + " · " + bn.getSoDienThoai());
            }
        });
        getChildren().addAll(txt, lvGoiY);
        txt.textProperty().addListener((o, cu, moi) -> {
            if (!dangGanBenhNhan) {
                capNhatGoiY(moi);
            }
        });
        lvGoiY.setOnMouseClicked(e -> {
            if (e.getClickCount() == 1) {
                chon(lvGoiY.getSelectionModel().getSelectedItem());
            }
        });
        txt.setOnAction(e -> {
            if (!lvGoiY.getItems().isEmpty()) {
                chon(lvGoiY.getItems().get(0));
            }
        });
    }

    /**
     * Cập nhật gợi ý.
     * @param tuMoi từ khóa vừa nhập
     */
    private void capNhatGoiY(String tuMoi) {
        boolean daCoBenhNhan = daChon != null;
        daChon = null;
        if (daCoBenhNhan && nguoiChon != null) nguoiChon.khiChon(null);
        String tu = tuMoi == null ? "" : tuMoi.trim();
        var phien = App.session;
        long lanTim = ++lanTimHienTai;
        treTimKiem.stop();
        if (tu.isEmpty()) {
            anGoiY();
            return;
        }
        lvGoiY.setItems(FXCollections.observableArrayList());
        lvGoiY.setPlaceholder(new javafx.scene.control.Label("Đang tìm bệnh nhân…"));
        lvGoiY.setVisible(true);
        lvGoiY.setManaged(true);
        treTimKiem.setOnFinished(event -> CompletableFuture
                .supplyAsync(() -> BenhNhan_BUS.goiYBenhNhan(phien, tu, 8), TIM_KIEM)
                .whenComplete((ketQua, loi) -> Platform.runLater(() -> {
                    if (lanTim != lanTimHienTai || App.session != phien) {
                        return;
                    }
                    if (loi != null) {
                        lvGoiY.setPlaceholder(new javafx.scene.control.Label(util.MaThongBao.TB09));
                        return;
                    }
                    lvGoiY.setItems(FXCollections.observableArrayList(ketQua));
                    lvGoiY.setPlaceholder(new javafx.scene.control.Label("Không tìm thấy bệnh nhân phù hợp."));
                })));
        treTimKiem.playFromStart();
    }

    /** Ẩn danh sách gợi ý bệnh nhân. */
    private void anGoiY() {
        treTimKiem.stop();
        lanTimHienTai++;
        lvGoiY.getItems().clear();
        lvGoiY.setVisible(false);
        lvGoiY.setManaged(false);
    }

    /**
     * Gán bệnh nhân được chọn và đóng danh sách gợi ý.
     * @param bn bệnh nhân
     */
    private void chon(BenhNhan bn) {
        if (bn == null) {
            return;
        }
        daChon = bn;
        ganTextBenhNhan(bn);
        anGoiY();
        if (nguoiChon != null) {
            nguoiChon.khiChon(bn);
        }
    }

    /**
     * Đặt sẵn bệnh nhân (khi luồng khác chuyển bệnh nhân sang).
     * @param bn bệnh nhân
     */
    public void datBenhNhan(BenhNhan bn) {
        if (bn == null) {
            return;
        }
        daChon = bn;
        ganTextBenhNhan(bn);
        anGoiY();
    }

    /**
     * Điền thông tin bệnh nhân đã chọn vào ô tìm kiếm.
     * @param bn bệnh nhân
     */
    private void ganTextBenhNhan(BenhNhan bn) {
        dangGanBenhNhan = true;
        try {
            // Giữ SĐT có thể sửa/tìm lại; tên người được chọn hiển thị riêng ở form.
            txt.setText(bn.getSoDienThoai());
        } finally {
            dangGanBenhNhan = false;
        }
    }

    /** Xóa tìm kiếm bệnh nhân hộp chọn. */
    public void xoa() {
        txt.clear();
        daChon = null;
        anGoiY();
    }

    /** @return bệnh nhân đã chọn */
    public BenhNhan getBenhNhanDaChon() {
        return daChon;
    }

    /** @param nguoiChon người chọn cần gán */
    public void setNguoiChon(NguoiChon nguoiChon) {
        this.nguoiChon = nguoiChon;
    }

    /**
     * Lấy ô nhập từ khóa của thành phần chọn bệnh nhân.
     * @return ô nhập văn bản
     */
    public TextField oNhap() {
        return txt;
    }
}
