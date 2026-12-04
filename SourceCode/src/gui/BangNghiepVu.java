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
    final FlowPane actions=new FlowPane(8,8);
    final TableView<List<String>> table=new TableView<>();
    BangNghiepVu(String title) {
        super(12); setPadding(new Insets(16));
        Label h=new Label(title); h.getStyleClass().add("page-title");
        getChildren().addAll(h,actions,table);
        VBox.setVgrow(table,Priority.ALWAYS);
        table.setPlaceholder(new Label("Chưa có dữ liệu"));
    }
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
    List<String> selected() {
        var row=table.getSelectionModel().getSelectedItem();
        if(row==null) throw new IllegalArgumentException("Chọn một dòng trong bảng.");
        return row;
    }
    static Button button(String label,Runnable action) {
        Button b=new Button(label);
        b.setOnAction(e->run(action)); return b;
    }
    static void run(Runnable action) {
        try { action.run(); } catch(RuntimeException e) { AlertUtil.baoLoi(e.getMessage()); }
    }
    void action(String name,Runnable r) { actions.getChildren().add(button(name,r)); }
    static TextField field(String prompt) {
        TextField t=new TextField(); t.setPromptText(prompt); return t;
    }
    static ComboBox<String> choice(String... values) {
        ComboBox<String> c=new ComboBox<>(); c.getItems().setAll(values);
        c.getSelectionModel().selectFirst(); return c;
    }
    record LuaChon(String ma,String ten) { public String toString(){return ma+" · "+ten;} }
    static ComboBox<LuaChon> choices(Sql.Grid grid) {
        ComboBox<LuaChon> box=new ComboBox<>();
        for(var r:grid.rows()) box.getItems().add(new LuaChon(r.get(0),r.get(1)));
        box.getSelectionModel().selectFirst(); return box;
    }
    static String ma(ComboBox<LuaChon> box) {
        if(box.getValue()==null) throw new IllegalArgumentException("Chưa có lựa chọn phù hợp.");
        return box.getValue().ma();
    }
    static LocalDate date(DatePicker d) {
        if (d.getSkin()!=null) d.commitValue();
        return Objects.requireNonNull(d.getValue(),"Chọn ngày.");
    }
    static void form(String title,Runnable save,Object... fields) {
        form(title,"Lưu",save,fields);
    }
    static void form(String title,String submit,Runnable save,Object... fields) {
        Dialog<Void> dlg=new Dialog<>(); dlg.setTitle(title);
        GridPane grid=new GridPane(); grid.setHgap(12); grid.setVgap(9); grid.setPadding(new Insets(12));
        for(int i=0;i<fields.length;i+=2) {
            grid.add(new Label((String)fields[i]),0,i/2); grid.add((Node)fields[i+1],1,i/2);
        }
        ScrollPane scroll=new ScrollPane(grid); scroll.setFitToWidth(true); scroll.setMaxHeight(550);
        dlg.getDialogPane().setContent(scroll); ButtonType ok=new ButtonType(submit,ButtonBar.ButtonData.OK_DONE);
        dlg.getDialogPane().getButtonTypes().addAll(ok,new ButtonType("Hủy",ButtonBar.ButtonData.CANCEL_CLOSE));
        dlg.getDialogPane().lookupButton(ok).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            try { save.run(); } catch(RuntimeException ex) {e.consume(); AlertUtil.baoLoi(ex.getMessage());}
        });
        dlg.showAndWait();
    }
    static void details(String title,Sql.Grid grid) {
        Dialog<Void> dlg=new Dialog<>(); dlg.setTitle(title);
        BangNghiepVu view=new BangNghiepVu(title); view.show(grid); view.setPrefSize(720,360);
        dlg.getDialogPane().setContent(view); dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE); dlg.showAndWait();
    }
}
