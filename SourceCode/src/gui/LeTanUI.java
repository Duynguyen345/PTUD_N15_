package gui;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.stage.Window;
import java.math.BigDecimal;
import java.util.List;
import main.App;

/** Tạo biểu mẫu, bảng và nút thao tác dùng chung tại quầy lễ tân. */
final class LeTanUI {
    /** Dùng lớp qua các thành viên tĩnh. */
    private LeTanUI() {}
    /**
     * Tạo nhãn văn bản theo kiểu hiển thị được chọn.
     * @param text nội dung văn bản
     * @param style kiểu hiển thị
     * @return nhãn hiển thị
     */
    static Label label(String text,String style) {
        var label=new Label(text);label.setWrapText(true);label.getStyleClass().add(style);return label;
    }
    /**
     * Tạo nút và gắn thao tác khi người dùng bấm.
     * @param text nội dung văn bản
     * @param action thao tác cần thực hiện
     * @return nút thao tác
     */
    static Button button(String text,Runnable action) {
        var b=BangNghiepVu.button(text,action);b.getStyleClass().add("reception-outline");return b;
    }
    /**
     * Tạo thẻ hiển thị một chỉ số tại quầy.
     * @param title tiêu đề hiển thị
     * @param value giá trị cần xử lý
     * @return khung bố trí theo chiều dọc
     */
    static VBox card(String title,Label value) {
        value.getStyleClass().add("reception-value");
        var card=new VBox(6,label(title,"reception-muted"),value);card.getStyleClass().add("reception-card");
        card.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(card,Priority.ALWAYS);return card;
    }
    /**
     * Định dạng bảng dữ liệu và nội dung khi không có dòng.
     * @param <T> kiểu dữ liệu của một dòng trong bảng
     * @param table bảng hiển thị dữ liệu
     * @param empty thông báo khi bảng chưa có dữ liệu
     */
    static <T> void table(TableView<T> table,String empty) {
        table.getStyleClass().add("reception-table");table.setFixedCellSize(54);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.widthProperty().addListener((o,old,width)->table.setColumnResizePolicy(width.doubleValue()<980?
                TableView.UNCONSTRAINED_RESIZE_POLICY:TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN));
        table.setPlaceholder(label(empty,"reception-muted"));
    }
    /**
     * Định dạng cột tiền và làm nổi bật số dư nợ.
     * @param col cột cần định dạng
     * @param debt đánh dấu tiền còn nợ
     */
    static void money(TableColumn<List<String>,String> col,boolean debt) {
        col.setCellFactory(c->new TableCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param value giá trị cần xử lý
             * @param empty ô đang trống
             */
            protected void updateItem(String value,boolean empty) {
                super.updateItem(value,empty);
                setText(empty||value==null?null:util.FormatUtil.tien(new BigDecimal(value)));
                setStyle("-fx-alignment: center-left; -fx-padding: 0 12 0 6;"+(debt?"-fx-text-fill: #b91c1c; -fx-font-weight: bold;":""));
            }
        });
    }
    /**
     * Mở biểu mẫu và gọi thao tác lưu khi người dùng xác nhận.
     * @param owner cửa sổ chủ của hộp thoại
     * @param title tiêu đề hiển thị
     * @param submit nhãn của nút xác nhận
     * @param save thao tác lưu khi xác nhận
     * @param fields các cặp nhãn và trường nhập
     */
    static void form(Window owner,String title,String submit,Runnable save,Object... fields) {
        form(owner,title,submit,720,Math.min(560,Math.max(260,fields.length/2*82)),save,fields);
    }
    /**
     * Mở biểu mẫu và gọi thao tác lưu khi người dùng xác nhận.
     * @param owner cửa sổ chủ của hộp thoại
     * @param title tiêu đề hiển thị
     * @param submit nhãn của nút xác nhận
     * @param width chiều rộng
     * @param height chiều cao
     * @param save thao tác lưu khi xác nhận
     * @param fields các cặp nhãn và trường nhập
     */
    static void form(Window owner,String title,String submit,int width,int height,Runnable save,Object... fields) {
        var dlg=new Dialog<Void>();if(owner!=null)dlg.initOwner(owner);dlg.setTitle(title);dlg.setResizable(true);
        var pane=dlg.getDialogPane();pane.getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        pane.getStyleClass().add("reception-dialog");
        var bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
        double w = Math.min(Math.max(width, 620), bounds.getWidth() * 0.85);
        double h = Math.min(Math.max(height, 260), bounds.getHeight() * 0.72);
        var grid=new GridPane();grid.setHgap(18);grid.setVgap(14);grid.setPadding(new Insets(6));
        var left=new ColumnConstraints(155);var right=new ColumnConstraints();right.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(left,right);
        for(int i=0;i<fields.length;i+=2) {
            Node fieldNode = (Node)fields[i+1];
            if (fieldNode instanceof Control ctrl && !(fieldNode instanceof CheckBox)) ctrl.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(fieldNode, Priority.ALWAYS);
            grid.add(label((String)fields[i],"reception-muted"),0,i/2);
            grid.add(fieldNode,1,i/2);
        }
        var error=label("","reception-error");error.setManaged(false);error.setVisible(false);error.setId("reception-form-error");
        var scroll=new ScrollPane(grid);scroll.setFitToWidth(true);scroll.setPrefViewportWidth(w);scroll.setPrefViewportHeight(h);scroll.setMaxHeight(bounds.getHeight() * 0.72);
        pane.setContent(new VBox(14,label(title,"reception-title"),scroll,error));
        var ok=new ButtonType(submit,ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(ok,new ButtonType("Quay lại",ButtonBar.ButtonData.CANCEL_CLOSE));
        pane.lookupButton(ok).getStyleClass().add("btn-primary");
        pane.lookupButton(ok).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            try {save.run();}catch(RuntimeException ex){e.consume();error.setText(ex.getMessage());error.setManaged(true);error.setVisible(true);}
        });
        dlg.showAndWait();
    }
    /**
     * Chuyển chuỗi thời gian từ cơ sở dữ liệu sang định dạng hiển thị tại quầy.
     * @param raw nội dung trước khi chuẩn hóa
     * @return ngày giờ đã định dạng để hiển thị
     */
    static String thoiDiem(String raw) {
        if(raw==null||raw.isBlank())return "";
        return java.time.LocalDateTime.parse(raw.replace(' ','T')).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
}
