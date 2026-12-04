package gui;

import bus.*;
import entity.ChucVu;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import main.App;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import static gui.BangNghiepVu.*;

final class LichPhongKhamView extends BorderPane {
    private static final String[] STATUSES={"Đặt lịch trước","Đã tới quầy","Hủy lịch"};
    private final DatePicker ngay=new DatePicker(LocalDate.now());
    private final boolean lichHen;
    private final TableView<List<String>> table=new TableView<>();
    private final TextField tim=field("Tìm tên, mã bệnh nhân hoặc số điện thoại");
    private final Label khoang=new Label(),count=new Label();
    private final ToggleGroup cheDo=new ToggleGroup();
    private List<List<String>> rows=List.of();

    LichPhongKhamView(boolean lichHen) {
        this.lichHen=lichHen;getStyleClass().add("reception-screen");setPadding(new Insets(18));
        BacSiDialog.dinhDangNgay(ngay);ngay.setPrefWidth(140);
        var title=LeTanUI.label(lichHen?"Lịch hẹn và tái khám":"Lịch làm việc của tôi","reception-title");
        if(!lichHen && App.session.getChucVu()==ChucVu.QUAN_LY)title.setText("Phân ca làm việc");
        var bar=new FlowPane(8,8);bar.setAlignment(Pos.CENTER_LEFT);
        if(lichHen)for(String mode:List.of("Ngày","Tuần","Tháng")) {
            var b=new ToggleButton(mode);b.setToggleGroup(cheDo);b.setUserData(mode);
            b.setOnAction(e->{if(!b.isSelected())b.setSelected(true);run(this::load);});bar.getChildren().add(b);
            if(mode.equals("Ngày"))b.setSelected(true);
        }
        bar.getChildren().addAll(LeTanUI.button("‹",()->move(-1)),ngay,LeTanUI.button("›",()->move(1)),
                LeTanUI.button("Hôm nay",()->{ngay.setValue(LocalDate.now());load();}),LeTanUI.button("Làm mới",this::load));
        if(lichHen) {
            tim.setPrefWidth(280);bar.getChildren().addAll(tim,LeTanUI.button("+ Thêm lịch",()->edit(null)));
            tim.textProperty().addListener((o,a,b)->filter());
            LeTanUI.table(table,"Không có lịch hẹn trong khoảng đang xem.");
            column("#",42,r->Integer.toString(table.getItems().indexOf(r)+1));
            column("Ngày hẹn",170,r->{var d=time(r.get(11));return util.FormatUtil.ngay(d.toLocalDate())+"\n"+(r.get(14).equals("1")?"Chờ xác nhận giờ":r.get(5)+" – "+r.get(6));});
            column("Mã BN",100,r->r.get(1));column("Bệnh nhân",170,r->r.get(2));column("Số điện thoại",115,r->r.get(10));
            var status=column("Trạng thái",165,r->r.get(7));status.setMinWidth(150);
            status.setCellFactory(c->new TableCell<>() {
                protected void updateItem(String value,boolean empty) {
                    super.updateItem(value,empty);setText(null);setGraphic(null);
                    if(empty||getTableRow().getItem()==null)return;
                    var row=getTableRow().getItem();
                    if(row.get(13).equals("VANG_MAT")){setText(value);return;}
                    var box=choice(STATUSES);box.setValue(value);box.setMaxWidth(Double.MAX_VALUE);
                    box.getStyleClass().add("appointment-status");box.setDisable(!row.get(9).isBlank());
                    box.setTooltip(new Tooltip(row.get(9).isBlank()?"Cập nhật trạng thái lịch hẹn":"Đã tiếp nhận · "+row.get(9)));
                    box.setOnAction(e->run(()->{try{DieuHanh_BUS.doiTrangThaiHen(App.session,row.get(0),box.getValue(),row.get(13));}finally{load();}}));
                    setGraphic(box);
                }
            });
            column("Bác sĩ",145,r->r.get(4));column("Nội dung",170,r->r.get(8));
            var edit=column("",80,r->r.get(0));edit.setMinWidth(80);
            edit.setCellFactory(c->new TableCell<>() {
                protected void updateItem(String v,boolean empty) {
                    super.updateItem(v,empty);setText(null);setGraphic(null);
                    if(empty||getTableRow().getItem()==null)return;
                    var r=getTableRow().getItem();var b=LeTanUI.button("Sửa",()->edit(r));
                    b.setDisable(!r.get(9).isBlank()||!Set.of("DA_HEN","DA_DEN").contains(r.get(13)));setGraphic(b);
                }
            });
            setCenter(table);
            var footer=new HBox(16,LeTanUI.label("Đã tới quầy → lập phiếu tại Hồ sơ bệnh nhân để đưa vào danh sách chờ khám.","reception-muted"),count);
            footer.setAlignment(Pos.CENTER_LEFT);footer.setPadding(new Insets(12,0,0,0));setBottom(footer);
        } else if(App.session.getChucVu()==ChucVu.QUAN_LY) {
            bar.getChildren().add(LeTanUI.button("+ Phân ca",()->assign(date(ngay),"Sáng")));
        }
        var header=new VBox(12,title,bar,khoang);header.setPadding(new Insets(0,0,16,0));setTop(header);
        ngay.setOnAction(e->run(this::load));load();
    }
    private static LocalDateTime time(String raw){return LocalDateTime.parse(raw.replace(' ','T'));}
    private String mode(){return !lichHen?"Tuần":cheDo.getSelectedToggle().getUserData().toString();}
    private void move(int n){var d=date(ngay);ngay.setValue(switch(mode()){case "Tuần"->d.plusWeeks(n);case "Tháng"->d.plusMonths(n);default->d.plusDays(n);});load();}
    private TableColumn<List<String>,String> column(String name,double width,Function<List<String>,String> value) {
        var col=new TableColumn<List<String>,String>(name);col.setPrefWidth(width);col.setSortable(false);
        col.setCellValueFactory(v->new ReadOnlyStringWrapper(value.apply(v.getValue())));table.getColumns().add(col);return col;
    }
    private void load() {
        var d=date(ngay);var start=switch(mode()){case "Tuần"->d.with(DayOfWeek.MONDAY);case "Tháng"->d.withDayOfMonth(1);default->d;};
        var end=switch(mode()){case "Tuần"->start.plusDays(6);case "Tháng"->start.plusMonths(1).minusDays(1);default->start;};
        khoang.setText(util.FormatUtil.ngay(start)+(start.equals(end)?"":" – "+util.FormatUtil.ngay(end)));
        if(lichHen){rows=DieuHanh_BUS.lichHen(App.session,start,end).rows();filter();}else calendar(start);
    }
    private static String normalized(String s) {
        return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT);
    }
    private void filter(){String key=normalized(tim.getText().trim());table.getItems().setAll(rows.stream().filter(r->normalized(r.get(1)+" "+r.get(2)+" "+r.get(10)).contains(key)).toList());count.setText(table.getItems().size()+" lịch hẹn");}
    private void calendar(LocalDate monday) {
        var data=DieuHanh_BUS.lichLam(App.session,monday);boolean manager=App.session.getChucVu()==ChucVu.QUAN_LY;
        var grid=new GridPane();grid.getStyleClass().add("reception-calendar");grid.setMinWidth(860);
        var first=new ColumnConstraints();first.setPercentWidth(8);grid.getColumnConstraints().add(first);
        for(int i=0;i<7;i++){var c=new ColumnConstraints();c.setPercentWidth(92.0/7);c.setHgrow(Priority.ALWAYS);grid.getColumnConstraints().add(c);}
        grid.getRowConstraints().add(new RowConstraints(72));
        grid.add(LeTanUI.label("Ca làm","calendar-heading"),0,0);
        for(int i=0;i<7;i++) {
            var day=monday.plusDays(i);var h=LeTanUI.label((i==6?"Chủ nhật":"Thứ "+(i+2))+"\n"+day.format(DateTimeFormatter.ofPattern("dd/MM")),"calendar-heading");
            h.setMinHeight(68);h.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);if(day.equals(LocalDate.now()))h.getStyleClass().add("calendar-today");grid.add(h,i+1,0);
            for(int j=0;j<3;j++) {
                String shift=List.of("Sáng","Chiều","Tối").get(j);
                var cell=new VBox(8);cell.getStyleClass().add("calendar-cell");cell.setMinHeight(135);cell.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);
                var assigned=data.rows().stream().filter(r->r.get(0).equals(day.toString())&&r.get(1).equals(shift)).toList();
                for(var row:assigned){var event=LeTanUI.label(row.get(2)+(row.get(3).isBlank()?"":"\nPhòng "+row.get(3))+(row.get(4).isBlank()?"":"\n"+row.get(4)),"calendar-event");event.setMaxWidth(Double.MAX_VALUE);cell.getChildren().add(event);}
                if(assigned.isEmpty())cell.getChildren().add(LeTanUI.label("—","reception-muted"));
                if(manager)cell.getChildren().add(LeTanUI.button("+ Xếp ca",()->assign(day,shift)));
                grid.add(cell,i+1,j+1);GridPane.setVgrow(cell,Priority.ALWAYS);
            }
        }
        for(int j=0;j<3;j++)grid.add(LeTanUI.label(List.of("Sáng","Chiều","Tối").get(j),"calendar-heading"),0,j+1);
        var scroll=new ScrollPane(grid);scroll.setFitToWidth(true);scroll.setFitToHeight(true);setCenter(scroll);
        var hint=LeTanUI.label(manager?"Chọn ô ngày và ca để phân công nhân viên.":"Lịch do quản lý phân công · Chỉ hiển thị lịch của "+App.session.getHoTen()+". Ô trống là chưa được phân ca.","reception-muted");
        hint.setPadding(new Insets(12,0,0,0));setBottom(hint);
    }
    private void assign(LocalDate day,String shift) {
        var nv=choices(DieuHanh_BUS.nhanVien(App.session,false));var phong=choices(TiepNhan_BUS.phong(App.session));phong.setValue(null);
        var ca=choice("Sáng","Chiều","Tối");ca.setValue(shift);var note=field("Ghi chú phân ca");
        LeTanUI.form(getScene()==null?null:getScene().getWindow(),"Phân ca · "+util.FormatUtil.ngay(day),"Lưu phân ca",()->{
            DieuHanh_BUS.xepCa(App.session,ma(nv),day,ca.getValue(),note.getText(),phong.getValue()==null?null:ma(phong));load();
        },"Nhân viên",nv,"Ca làm",ca,"Phòng trực bác sĩ",phong,"Ghi chú",note);
    }
    private static ComboBox<String> hours(String initial) {
        var box=new ComboBox<String>();for(int m=0;m<1440;m+=15)box.getItems().add(LocalTime.of(m/60,m%60).toString());
        box.setEditable(true);box.setValue(initial);box.setPrefWidth(160);return box;
    }
    private static LocalTime hour(ComboBox<String> box) {
        try{return LocalTime.parse(box.getEditor().getText().trim());}catch(RuntimeException ex){throw new IllegalArgumentException("Chọn giờ theo dạng HH:mm, ví dụ 09:30.");}
    }
    private void edit(List<String> old) {
        var bn=new TimKiemBenhNhanBox();var bs=choices(DieuHanh_BUS.nhanVien(App.session,true));
        var d=new DatePicker(old==null?date(ngay):time(old.get(11)).toLocalDate());BacSiDialog.dinhDangNgay(d);
        var start=hours(old==null||old.get(5).isBlank()?"08:00":old.get(5));var end=hours(old==null||old.get(6).isBlank()?"08:30":old.get(6));
        var note=new TextArea();note.setPrefRowCount(2);note.setWrapText(true);var status=choice("Đặt lịch trước","Đã tới quầy");
        if(old!=null) {
            if(!old.get(9).isBlank()||!Set.of("DA_HEN","DA_DEN").contains(old.get(13)))throw new IllegalStateException("Chỉ sửa lịch chưa lập phiếu và chưa hủy.");
            bn.datBenhNhan(BenhNhan_BUS.layBenhNhanTheoMa(old.get(1)));status.setValue(old.get(7));
            bs.getItems().stream().filter(v->v.ma().equals(old.get(3))).findFirst().ifPresent(bs::setValue);note.setText(old.get(8));
        }
        var available=LeTanUI.label("Chọn ngày, giờ và bác sĩ để kiểm tra lịch trống.","reception-muted");
        var check=LeTanUI.button("Kiểm tra lịch trống",()->available.setText(DieuHanh_BUS.kiemTraLichTrong(App.session,old==null?null:old.get(0),ma(bs),date(d).atTime(hour(start)),date(d).atTime(hour(end)))));
        LeTanUI.form(getScene()==null?null:getScene().getWindow(),old==null?"Thêm lịch hẹn":"Cập nhật lịch hẹn","Lưu lịch hẹn",()->{
            var patient=bn.getBenhNhanDaChon();if(patient==null)throw new IllegalArgumentException("Tìm và chọn bệnh nhân.");
            DieuHanh_BUS.hen(App.session,old==null?null:old.get(0),patient.getMaBenhNhan(),ma(bs),date(d).atTime(hour(start)),date(d).atTime(hour(end)),note.getText(),status.getValue());
            ngay.setValue(date(d));load();
        },"Bệnh nhân",bn,"Bác sĩ",bs,"Ngày hẹn",d,"Khung giờ",new HBox(10,start,new Label("đến"),end),"Trạng thái",status,"Nội dung",note,"Lịch trống",new VBox(8,check,available));
    }
}
