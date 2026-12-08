package gui;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.geometry.Insets;
import javafx.event.ActionEvent;
import java.util.function.Supplier;
import util.AlertUtil;
import main.App;

/** Tạo các điều khiển và hộp thoại dùng chung trên màn hình bác sĩ. */
final class BacSiUI {
    /** Dùng lớp qua các thành viên tĩnh. */
    private BacSiUI() {}
    /**
     * Tạo nút và gắn thao tác khi người dùng bấm.
     * @param text nội dung văn bản
     * @param action thao tác cần thực hiện
     * @return nút thao tác
     */
    static Button button(String text,Runnable action) {
        var b=BangNghiepVu.button(text,action); b.getStyleClass().add("doctor-primary"); return b;
    }
    /**
     * Tạo nút dạng liên kết cho thao tác trên màn hình.
     * @param text nội dung văn bản
     * @param action thao tác cần thực hiện
     * @return nút thao tác
     */
    static Button link(String text,Runnable action) {
        var b=BangNghiepVu.button(text,action); b.getStyleClass().add("doctor-link"); return b;
    }
    /**
     * Tạo nhãn văn bản theo kiểu hiển thị được chọn.
     * @param text nội dung văn bản
     * @param style kiểu hiển thị
     * @return nhãn hiển thị
     */
    static Label label(String text,String style) { var l=new Label(text);l.setWrapText(true);l.getStyleClass().add(style);return l; }
    /**
     * Xếp nhãn và điều khiển thành một trường trên biểu mẫu bác sĩ.
     * @param caption nhãn của trường
     * @param value giá trị cần xử lý
     * @return khung bố trí theo chiều dọc
     */
    static VBox field(String caption,Node value) {
        return new VBox(5,label(caption,"field-caption"),value);
    }
    /**
     * Hỏi người dùng có xác nhận thao tác đang thực hiện.
     * @param owner cửa sổ chủ của hộp thoại
     * @param message nội dung thông báo
     * @return true nếu người dùng đồng ý
     */
    static boolean confirm(Window owner,String message) {
        var a=new Alert(Alert.AlertType.CONFIRMATION,message,ButtonType.OK,ButtonType.CANCEL);
        if(owner!=null)a.initOwner(owner);a.setTitle("Xác nhận");a.setHeaderText(null);
        a.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        a.getDialogPane().getStyleClass().add("doctor-dialog");
        return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    /**
     * Tạo vùng tiêu đề cho nhóm điều khiển trên màn hình bác sĩ.
     * @param title tiêu đề hiển thị
     * @param actions các nút thao tác
     * @return khung bố trí theo chiều ngang
     */
    static HBox heading(String title,Node... actions) {
        var space=new Region();HBox.setHgrow(space,Priority.ALWAYS);
        var row=new HBox(10,label(title,"doctor-section"),space);row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);row.getChildren().addAll(actions);return row;
    }
    /**
     * Định dạng bảng dữ liệu và nội dung khi không có dòng.
     * @param <T> kiểu dữ liệu của một dòng trong bảng
     * @param table bảng hiển thị dữ liệu
     * @param empty thông báo khi bảng chưa có dữ liệu
     */
    static <T> void table(TableView<T> table,String empty) {
        table.getStyleClass().add("doctor-table");table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(label(empty,"doctor-empty"));table.setFixedCellSize(54);
    }
    /**
     * Tạo hộp thoại và thiết lập các nút xác nhận.
     * @param <T> kiểu kết quả trả về khi xác nhận hộp thoại
     * @param owner cửa sổ chủ của hộp thoại
     * @param title tiêu đề hiển thị
     * @param content nội dung hiển thị
     * @param width chiều rộng
     * @param submit nhãn của nút xác nhận
     * @param save thao tác lưu khi xác nhận
     * @return hộp thoại
     */
    static <T> Dialog<T> dialog(Window owner,String title,Node content,double width,String submit,Supplier<T> save) {
        var d=new Dialog<T>();if(owner!=null)d.initOwner(owner);d.setTitle(title);d.setResizable(true);
        d.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        d.getDialogPane().getStyleClass().add("doctor-dialog");
        var bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
        var panel=new StackPane(content);panel.getStyleClass().add("doctor-form");
        var scroll=new ScrollPane(panel);scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(Math.min(width, bounds.getWidth() * 0.86));
        scroll.setMaxHeight(Math.min(640, bounds.getHeight() * 0.72));
        var body=new VBox(16,label(title,"doctor-dialog-title"),scroll);body.setPadding(new Insets(16));
        d.getDialogPane().setContent(body);
        var ok=new ButtonType(submit,ButtonBar.ButtonData.OK_DONE);var cancel=new ButtonType("Hủy bỏ",ButtonBar.ButtonData.CANCEL_CLOSE);
        d.getDialogPane().getButtonTypes().addAll(ok,cancel);d.getDialogPane().lookupButton(ok).getStyleClass().add("doctor-primary");
        d.getDialogPane().lookupButton(ok).addEventFilter(ActionEvent.ACTION,e->{
            try { d.setResult(save.get()); } catch(RuntimeException ex) {e.consume();AlertUtil.baoLoi(ex.getMessage());}
        });
        d.setResultConverter(b->b==ok?d.getResult():null);return d;
    }
    /**
     * Thêm cột chứa thao tác cho từng dòng trong bảng.
     * @param <T> kiểu dữ liệu của một dòng trong bảng
     * @param table bảng hiển thị dữ liệu
     * @param title tiêu đề hiển thị
     * @param width chiều rộng
     * @param factory hàm tạo nội dung cho từng dòng
     */
    static <T> void actions(TableView<T> table,String title,double width,java.util.function.Function<T,Node> factory) {
        var col=new TableColumn<T,T>(title);col.setPrefWidth(width);col.setMinWidth(width);
        col.setCellValueFactory(v->new javafx.beans.property.ReadOnlyObjectWrapper<>(v.getValue()));
        col.setCellFactory(c->new TableCell<>() { 
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param item giá trị của dòng đang hiển thị
             * @param empty ô đang trống
             */
            protected void updateItem(T item,boolean empty){super.updateItem(item,empty);setText(null);setGraphic(empty||item==null?null:factory.apply(item));}});
        table.getColumns().add(col);
    }
}
