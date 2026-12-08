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

/** Dialogs and table treatment scoped to the dentist workspace. */
final class BacSiUI {
    private BacSiUI() {}
    /** Ghép nhãn và điều khiển nhập cho hộp thoại tiến trình điều trị. */
    static VBox field(String caption, Node value) {
        return new VBox(5, label(caption, "field-caption"), value);
    }
    static Button button(String text,Runnable action) {
        var b=BangNghiepVu.button(text,action); b.getStyleClass().add("doctor-primary"); return b;
    }
    static Button link(String text,Runnable action) {
        var b=BangNghiepVu.button(text,action); b.getStyleClass().add("doctor-link"); return b;
    }
    static Label label(String text,String style) { var l=new Label(text);l.setWrapText(true);l.getStyleClass().add(style);return l; }
    static boolean confirm(Window owner,String message) {
        var a=new Alert(Alert.AlertType.CONFIRMATION,message,ButtonType.OK,ButtonType.CANCEL);
        if(owner!=null)a.initOwner(owner);a.setTitle("Xác nhận");a.setHeaderText(null);
        a.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        a.getDialogPane().getStyleClass().add("doctor-dialog");
        return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    static HBox heading(String title,Node... actions) {
        var space=new Region();HBox.setHgrow(space,Priority.ALWAYS);
        var row=new HBox(10,label(title,"doctor-section"),space);row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);row.getChildren().addAll(actions);return row;
    }
    static <T> void table(TableView<T> table,String empty) {
        table.getStyleClass().add("doctor-table");table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(label(empty,"doctor-empty"));table.setFixedCellSize(54);
    }
    static <T> Dialog<T> dialog(Window owner,String title,Node content,double width,String submit,Supplier<T> save) {
        var d=new Dialog<T>();if(owner!=null)d.initOwner(owner);d.setTitle(title);d.setResizable(true);
        d.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        d.getDialogPane().getStyleClass().add("doctor-dialog");
        var bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
        var scroll=new ScrollPane(content);scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(Math.min(Math.max(width, 620), bounds.getWidth() * 0.86));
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
    static <T> void actions(TableView<T> table,String title,double width,java.util.function.Function<T,Node> factory) {
        var col=new TableColumn<T,T>(title);col.setPrefWidth(width);col.setMinWidth(width);
        col.setCellValueFactory(v->new javafx.beans.property.ReadOnlyObjectWrapper<>(v.getValue()));
        col.setCellFactory(c->new TableCell<>() { protected void updateItem(T item,boolean empty){super.updateItem(item,empty);setText(null);setGraphic(empty||item==null?null:factory.apply(item));}});
        table.getColumns().add(col);
    }
}
