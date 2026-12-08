package gui;

import dao.Sql;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import java.time.LocalDate;
import java.util.*;
import util.AlertUtil;

/** Bảng tra cứu và các trường nhập dùng chung cho sổ thu, lịch và chứng từ. */
class BangNghiepVu extends VBox {
    /** Vùng chứa các nút thao tác trên bảng. */
    final FlowPane actions=new FlowPane(8,8);
    /** Bảng hiển thị các dòng nghiệp vụ. */
    final TableView<List<String>> table=new TableView<>();
    /**
     * Tạo khung danh sách với tiêu đề, vùng thao tác và bảng kết quả.
     * @param title tiêu đề hiển thị
     */
    BangNghiepVu(String title) {
        super(12); setPadding(new Insets(16));
        Label h=new Label(title); h.getStyleClass().add("page-title");
        getChildren().addAll(h,actions,table);
        VBox.setVgrow(table,Priority.ALWAYS);
        table.setPlaceholder(new Label("Chưa có dữ liệu"));
    }
    /**
     * Đổ tên cột và các dòng dữ liệu vào bảng nghiệp vụ.
     * @param grid tên cột và các dòng dữ liệu
     */
    void show(Sql.Grid grid) {
        table.getColumns().clear();
        for(int i=0;i<grid.columns().size();i++) {
            final int index=i;
            TableColumn<List<String>,String> col=new TableColumn<>(grid.columns().get(i));
            col.setCellValueFactory(v->new ReadOnlyStringWrapper(v.getValue().get(index)));
            col.setPrefWidth(130); table.getColumns().add(col);
        }
        table.getItems().setAll(grid.rows());
    }
    /**
     * Lấy dòng được chọn hoặc báo lỗi nếu bảng chưa có lựa chọn.
     * @return các giá trị của dòng đang chọn
     */
    List<String> selected() {
        var row=table.getSelectionModel().getSelectedItem();
        if(row==null) throw new IllegalArgumentException("Chọn một dòng trong bảng.");
        return row;
    }
    /**
     * Tạo nút và gắn thao tác khi người dùng bấm.
     * @param label nội dung nhãn
     * @param action thao tác cần thực hiện
     * @return nút thao tác
     */
    static Button button(String label,Runnable action) {
        Button b=new Button(label);
        b.setOnAction(e->run(action)); return b;
    }
    /**
     * Thực hiện thao tác giao diện và báo lỗi nghiệp vụ nếu phát sinh.
     * @param action thao tác cần thực hiện
     */
    static void run(Runnable action) {
        try { action.run(); } catch(RuntimeException e) { AlertUtil.baoLoi(e.getMessage()); }
    }
    /**
     * Gắn nút thao tác với công việc cần thực hiện.
     * @param name tên dùng cho thao tác
     * @param r thao tác cần thực hiện
     */
    void action(String name,Runnable r) { actions.getChildren().add(button(name,r)); }
    /**
     * Tạo ô nhập với lời gợi ý khi chưa có nội dung.
     * @param prompt gợi ý cho ô nhập
     * @return ô nhập văn bản
     */
    static TextField field(String prompt) {
        TextField t=new TextField(); t.setPromptText(prompt); return t;
    }
    /**
     * Tạo hộp chọn từ các giá trị văn bản.
     * @param values các giá trị có thể chọn
     * @return hộp chọn văn bản
     */
    static ComboBox<String> choice(String... values) {
        ComboBox<String> c=new ComboBox<>(); c.getItems().setAll(values);
        c.getSelectionModel().selectFirst(); return c;
    }
    /**
     * Giữ mã để xử lý và tên để hiển thị trong danh sách chọn.
     * @param ma mã định danh cần xử lý
     * @param ten tên hiển thị
     */
    record LuaChon(String ma,String ten) { 
        /**
         * Tạo chuỗi hiển thị cho lựa chọn.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        public String toString(){return ma+" · "+ten;} }
    /**
     * Tạo danh sách chọn từ cặp mã và tên trong bảng dữ liệu.
     * @param grid tên cột và các dòng dữ liệu
     * @return hộp chọn lựa chọn
     */
    static ComboBox<LuaChon> choices(Sql.Grid grid) {
        ComboBox<LuaChon> box=new ComboBox<>();
        for(var r:grid.rows()) box.getItems().add(new LuaChon(r.get(0),r.get(1)));
        box.getSelectionModel().selectFirst(); return box;
    }
    /**
     * @param box hộp chọn đang lấy giá trị
     * @return mã
     */
    static String ma(ComboBox<LuaChon> box) {
        if(box.getValue()==null) throw new IllegalArgumentException("Chưa có lựa chọn phù hợp.");
        return box.getValue().ma();
    }
    /**
     * Chốt phần ngày vừa nhập và lấy ngày hợp lệ từ bộ chọn.
     * @param d bộ chọn ngày
     * @return ngày đã nhập hoặc chọn
     */
    static LocalDate date(DatePicker d) {
        if (d.getSkin()!=null) d.commitValue();
        return Objects.requireNonNull(d.getValue(),"Chọn ngày.");
    }
    /**
     * Mở biểu mẫu và gọi thao tác lưu khi người dùng xác nhận.
     * @param title tiêu đề hiển thị
     * @param save thao tác lưu khi xác nhận
     * @param fields các cặp nhãn và trường nhập
     */
    static void form(String title,Runnable save,Object... fields) {
        form(title,"Lưu",save,fields);
    }
    /**
     * Mở biểu mẫu và gọi thao tác lưu khi người dùng xác nhận.
     * @param title tiêu đề hiển thị
     * @param submit nhãn của nút xác nhận
     * @param save thao tác lưu khi xác nhận
     * @param fields các cặp nhãn và trường nhập
     */
    static void form(String title,String submit,Runnable save,Object... fields) {
        Dialog<Void> dlg=new Dialog<>();
        javafx.stage.Window.getWindows().stream().filter(w->w.isShowing()&&w.isFocused()).findFirst()
                .or(()->javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).findFirst())
                .ifPresent(dlg::initOwner);
        dlg.setTitle(title);dlg.setResizable(true);
        var pane=dlg.getDialogPane();
        var css=main.App.class.getResource("/gui/ungdung.css");
        if(css!=null) pane.getStylesheets().add(css.toExternalForm());
        pane.getStyleClass().add("reception-dialog");
        GridPane grid=new GridPane(); grid.setHgap(16); grid.setVgap(12); grid.setPadding(new Insets(10));
        var c1=new ColumnConstraints(145); var c2=new ColumnConstraints(); c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1,c2);
        for(int i=0;i<fields.length;i+=2) {
            Label l=new Label((String)fields[i]); l.getStyleClass().add("reception-muted"); l.setWrapText(true);
            Node n=(Node)fields[i+1];
            if(n instanceof Control ctrl) ctrl.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(n,Priority.ALWAYS);
            grid.add(l,0,i/2); grid.add(n,1,i/2);
        }
        ScrollPane scroll=new ScrollPane(grid); scroll.setFitToWidth(true); scroll.setPrefViewportWidth(620); scroll.setMaxHeight(560);
        Label heading=new Label(title); heading.getStyleClass().add("reception-title");
        pane.setContent(new VBox(12,heading,scroll));
        ButtonType ok=new ButtonType(submit,ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(ok,new ButtonType("Hủy",ButtonBar.ButtonData.CANCEL_CLOSE));
        pane.lookupButton(ok).getStyleClass().add("btn-primary");
        pane.lookupButton(ok).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            try { save.run(); } catch(RuntimeException ex) {e.consume(); AlertUtil.baoLoi(ex.getMessage());}
        });
        dlg.showAndWait();
    }
    /**
     * Hiển thị các trường chi tiết của dòng đang chọn.
     * @param title tiêu đề hiển thị
     * @param grid tên cột và các dòng dữ liệu
     */
    static void details(String title,Sql.Grid grid) {
        Dialog<Void> dlg=new Dialog<>();
        javafx.stage.Window.getWindows().stream().filter(w->w.isShowing()&&w.isFocused()).findFirst()
                .or(()->javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).findFirst())
                .ifPresent(dlg::initOwner);
        dlg.setTitle(title);dlg.setResizable(true);
        var pane=dlg.getDialogPane();
        var css=main.App.class.getResource("/gui/ungdung.css");
        if(css!=null) pane.getStylesheets().add(css.toExternalForm());
        pane.getStyleClass().add("reception-dialog");
        BangNghiepVu view=new BangNghiepVu(title);
        LeTanUI.table(view.table,"Chưa có dữ liệu.");
        view.table.setFixedCellSize(44);
        view.actions.setVisible(false);view.actions.setManaged(false);
        view.show(grid); view.setPrefSize(900,480);
        pane.setContent(view); pane.getButtonTypes().add(ButtonType.CLOSE); dlg.showAndWait();
    }
}
