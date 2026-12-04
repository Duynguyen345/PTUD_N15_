package gui;

import bus.KhamBenh_BUS;
import entity.*;
import javafx.collections.FXCollections;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import main.App;
import java.util.*;
import util.AlertUtil;
import util.FormatUtil;

/** A staged prescription: Cancel never changes the visit or its medication list. */
final class KeDonThuocDialog {
    record Don(String ten,String chanDoan,String danDo,String ghiChu,List<ChiTietCapThuoc> thuoc) {}
    static Optional<Don> mo(Window owner,PhieuKham p,List<ChiTietCapThuoc> current) {
        var drugs=FXCollections.<ChiTietCapThuoc>observableArrayList();current.forEach(t->drugs.add(t.saoChep(p.getMaPhieuKham())));
        var title=new TextField(Objects.toString(p.getTenDonThuoc(),"Đơn thuốc theo lượt khám"));
        var diagnosis=new TextField(Objects.toString(p.getChanDoan(),""));
        var advice=BacSiDialog.area(p.getDanDo(),2);var note=BacSiDialog.area(p.getGhiChuThuocTuMua(),2);
        var templates=new ComboBox<PhieuKham>();templates.setPromptText("Chọn đơn đã lưu của bệnh nhân làm mẫu");templates.setMaxWidth(Double.MAX_VALUE);
        templates.getItems().setAll(KhamBenh_BUS.donThuocLichSu(App.session,p.getMaBenhNhan(),0));
        templates.setConverter(new javafx.util.StringConverter<>() {
            public String toString(PhieuKham v){return v==null?"":FormatUtil.ngay(v.getNgayKham())+" · "+Objects.toString(v.getTenDonThuoc(),v.getMaPhieuKham());}
            public PhieuKham fromString(String s){return null;}
        });
        templates.setOnAction(e->BangNghiepVu.run(()->{
            var chosen=templates.getValue();if(chosen==null)return;
            if(!drugs.isEmpty()&&!BacSiUI.confirm(owner,"Thay thuốc đang soạn bằng đơn mẫu đã chọn?"))return;
            var loaded=KhamBenh_BUS.layThuocLichSu(App.session,chosen.getMaPhieuKham()).stream().map(t->{var copy=t.saoChep(p.getMaPhieuKham());copy.setNgayKe(null);return copy;}).toList();
            drugs.setAll(loaded);title.setText(Objects.toString(chosen.getTenDonThuoc(),"Đơn thuốc theo lượt khám"));advice.setText(Objects.toString(chosen.getDanDo(),""));note.setText(Objects.toString(chosen.getGhiChuThuocTuMua(),""));
        }));
        var table=new TableView<ChiTietCapThuoc>(drugs);BacSiUI.table(table,"Chọn thuốc từ danh mục hoặc dùng đơn đã lưu làm mẫu.");table.setPrefHeight(310);
        java.util.function.Consumer<ChiTietCapThuoc> edit=old->{
            var d=new Dialog<Void>();d.initOwner(table.getScene().getWindow());d.setTitle("CHỌN THUỐC VÀ CÁCH DÙNG");d.setResizable(true);
            var form=BacSiDialog.formThuoc(d.getOwner(),p.getMaPhieuKham(),old,t->{
                if(drugs.stream().anyMatch(x->x!=old&&x.getMaThuoc().equals(t.getMaThuoc()))){AlertUtil.baoLoi("Thuốc đã có trong đơn. Sửa dòng hiện tại để điều chỉnh.");return;}
                if(old==null)drugs.add(t);else drugs.set(drugs.indexOf(old),t);d.close();
            },d::close);
            var scroll=new ScrollPane(form);scroll.setFitToWidth(true);scroll.setPrefViewportWidth(700);scroll.setPrefViewportHeight(560);
            d.getDialogPane().setContent(scroll);d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            d.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());d.getDialogPane().getStyleClass().add("doctor-dialog");d.showAndWait();
        };
        BacSiDialog.cot(table,"STT",t->Integer.toString(drugs.indexOf(t)+1),50);
        BacSiDialog.cot(table,"Mã thuốc",ChiTietCapThuoc::getMaThuoc,90);
        BacSiDialog.cot(table,"Tên thuốc",ChiTietCapThuoc::getTenThuoc,220);
        BacSiDialog.cot(table,"Đơn vị",ChiTietCapThuoc::getDonViTinh,80);
        BacSiDialog.cot(table,"Số lượng",t->Integer.toString(t.getSoLuong()),90);
        BacSiDialog.cot(table,"Cách dùng",ChiTietCapThuoc::getHuongDanString,320);
        BacSiUI.actions(table,"Thao tác",115,t->new HBox(4,BacSiUI.link("Sửa",()->edit.accept(t)),BacSiUI.link("Bỏ",()->drugs.remove(t))));
        var grid=new GridPane();grid.setHgap(20);grid.setVgap(10);
        for(int i=0;i<2;i++){var col=new ColumnConstraints();col.setPercentWidth(50);grid.getColumnConstraints().add(col);}
        grid.add(new VBox(5,new Label("Bệnh nhân: "+p.getTenBenhNhan()),new Label("Bác sĩ kê đơn: "+p.getTenBacSi()),new Label("Tên đơn thuốc *"),title),0,0);
        grid.add(new VBox(5,new Label("Mã hồ sơ: "+p.getMaBenhNhan()),templates,new Label("Chẩn đoán"),diagnosis),1,0);
        var body=new VBox(16,grid,BacSiUI.heading("THUỐC TRONG ĐƠN",BacSiUI.button("+ Thêm thuốc",()->edit.accept(null))),table,
            BacSiUI.heading("LỜI DẶN",BacSiUI.link("Chọn lời dặn có sẵn",()->BacSiDialog.chonNhanh(table.getScene().getWindow(),advice,"Lời dặn",List.of("Tái khám theo lịch đã hẹn.","Dùng thuốc theo hướng dẫn trong đơn.","Liên hệ phòng khám nếu có biểu hiện bất thường.")))),advice,
            new Label("Ghi chú bổ sung (nếu có)"),note,BacSiUI.label("Đơn cấp cho bệnh nhân mua thuốc bên ngoài; không tạo khoản bán thuốc.","doctor-help"));
        return BacSiUI.dialog(owner,"KÊ ĐƠN THUỐC",body,1110,"Lưu đơn thuốc",()->{
            if(title.getText().isBlank())throw new IllegalArgumentException("Nhập tên đơn thuốc.");
            if(drugs.isEmpty())throw new IllegalArgumentException("Chọn ít nhất một thuốc.");
            for(var t:drugs)if(t.getSoLuong()<1||t.getHuongDanString()==null||t.getHuongDanString().isBlank())throw new IllegalArgumentException("Kiểm tra số lượng và cách dùng của từng thuốc.");
            return new Don(title.getText().trim(),diagnosis.getText().trim(),advice.getText(),note.getText(),List.copyOf(drugs));
        }).showAndWait();
    }
}
