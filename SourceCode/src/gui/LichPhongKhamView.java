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

/** Lịch hẹn và lịch làm việc; bác sĩ xem ca của mình qua kiểm tra quyền tại BUS. */
final class LichPhongKhamView extends BorderPane {
    private static final String[] STATUSES={"Đặt lịch trước","Đã tới quầy","Hủy lịch"};
    private final DatePicker ngay=new DatePicker(LocalDate.now());
    private final boolean lichHen;
    private final TableView<List<String>> table=new TableView<>();
    private final TextField tim=field("Tìm tên, mã bệnh nhân hoặc số điện thoại");
    private final Label khoang=new Label(),count=new Label();
    private final ToggleGroup cheDo=new ToggleGroup();
    private final ComboBox<String> locVaiTroCa=choice("Tất cả vai trò","Bác sĩ","Lễ tân");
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
            var addLich = LeTanUI.button("+ Thêm lịch",()->edit(null)); addLich.getStyleClass().add("btn-primary");
            tim.setPrefWidth(280);bar.getChildren().addAll(tim,addLich);
            tim.textProperty().addListener((o,a,b)->filter());
            LeTanUI.table(table,"Không có lịch hẹn trong khoảng đang xem.");
            column("#",42,r->Integer.toString(table.getItems().indexOf(r)+1));
            column("Ngày hẹn",170,r->{var d=time(r.get(11));return util.FormatUtil.ngay(d.toLocalDate())+"\n"+(r.get(14).equals("1")?"Chờ xác nhận giờ":r.get(5)+" – "+r.get(6));});
            column("Mã BN",100,r->r.get(1));column("Bệnh nhân",170,r->r.get(2));column("Số điện thoại",115,r->r.get(10));
            var status=column("Trạng thái",172,r->r.get(7));status.setMinWidth(156);
            status.setCellFactory(c->new TableCell<>() {
                private ListCell<String> styledCell() {
                    return new ListCell<>() {
                        @Override protected void updateItem(String s, boolean emp) {
                            super.updateItem(s, emp);
                            if (emp || s == null) { setText(null); setStyle(""); return; }
                            setText(s);
                            String color = switch (s) {
                                case "Đã tới quầy" -> "#15803D";
                                case "Hủy lịch" -> "#DC2626";
                                default -> "#1D4ED8";
                            };
                            setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
                        }
                    };
                }
                protected void updateItem(String value,boolean empty) {
                    super.updateItem(value,empty);setText(null);setGraphic(null);
                    if(empty||getTableRow().getItem()==null)return;
                    var row=getTableRow().getItem();
                    if(row.get(13).equals("VANG_MAT")){setText(value);setStyle("-fx-text-fill: #64748B; -fx-font-weight: bold;");return;}
                    var box=choice(STATUSES);box.setValue(value);box.setMaxWidth(Double.MAX_VALUE);
                    box.setCellFactory(lv -> styledCell());
                    box.setButtonCell(styledCell());
                    box.getStyleClass().add("appointment-status");
                    String borderBg = switch (Objects.toString(value, "")) {
                        case "Đã tới quầy" -> "-fx-background-color: #F0FDF4; -fx-border-color: #86EFAC;";
                        case "Hủy lịch" -> "-fx-background-color: #FEF2F2; -fx-border-color: #FCA5A5;";
                        default -> "-fx-background-color: #EFF6FF; -fx-border-color: #93C5FD;";
                    };
                    box.setStyle(borderBg + " -fx-opacity: 1;");
                    box.setDisable(!row.get(9).isBlank());
                    box.setTooltip(new Tooltip(row.get(9).isBlank()?"Cập nhật trạng thái lịch hẹn":"Đã tiếp nhận · "+row.get(9)));
                    box.setOnAction(e->run(()->{try{DieuHanh_BUS.doiTrangThaiHen(App.session,row.get(0),box.getValue(),row.get(13));}finally{load();}}));
                    setGraphic(box);
                }
            });
            column("Bác sĩ",145,r->r.get(4));column("Nội dung",170,r->r.get(8));
            var edit=column("",72,r->r.get(0));edit.setMinWidth(72);
            edit.setCellFactory(c->new TableCell<>() {
                protected void updateItem(String v,boolean empty) {
                    super.updateItem(v,empty);setText(null);setGraphic(null);
                    if(empty||getTableRow().getItem()==null)return;
                    var r=getTableRow().getItem();var b=LeTanUI.button("Sửa",()->edit(r));
                    b.setDisable(!r.get(9).isBlank()||!Set.of("DA_HEN","DA_DEN").contains(r.get(13)));setGraphic(b);
                }
            });
            var checkin=column("Tiếp nhận",108,r->r.get(0));checkin.setMinWidth(104);
            checkin.setCellFactory(c->new TableCell<>() {
                protected void updateItem(String v,boolean empty) {
                    super.updateItem(v,empty);setText(null);setGraphic(null);
                    if(empty||getTableRow().getItem()==null)return;
                    var r=getTableRow().getItem();
                    boolean homNay = time(r.get(11)).toLocalDate().equals(LocalDate.now());
                    boolean sanSang = homNay && r.get(9).isBlank() && !"1".equals(r.get(14)) && Set.of("DA_HEN","DA_DEN").contains(r.get(13));
                    var b=LeTanUI.button(r.get(9).isBlank() ? "Tiếp nhận" : "Đã lập PK", () -> {
                        var bn = BenhNhan_BUS.layBenhNhanTheoMa(r.get(1));
                        HoSoBenhNhanView.moTiepNhan(getScene()==null?null:getScene().getWindow(), bn, LichPhongKhamView.this::load);
                    });
                    if (sanSang) b.getStyleClass().add("btn-primary");
                    b.setDisable(!sanSang);
                    setGraphic(b);
                }
            });
            setCenter(table);
            var footer=new HBox(16,LeTanUI.label("Khách tới trong ngày bấm trực tiếp nút Tiếp nhận ở cuối dòng để lập phiếu chờ khám ngay.","reception-muted"),count);
            footer.setAlignment(Pos.CENTER_LEFT);footer.setPadding(new Insets(12,0,0,0));setBottom(footer);
        } else if(App.session.getChucVu()==ChucVu.QUAN_LY) {
            locVaiTroCa.setOnAction(e->run(this::load));
            var phanCaBtn = LeTanUI.button("+ Phân ca",()->{
                LocalDate d=date(ngay);
                LocalDate target=d.isBefore(LocalDate.now())?LocalDate.now():d;
                assign(target,target.equals(LocalDate.now())?TiepNhan_BUS.caLuc(LocalTime.now()):"Sáng",false);
            });
            phanCaBtn.getStyleClass().add("btn-primary");
            bar.getChildren().addAll(
                    locVaiTroCa,
                    phanCaBtn,
                    LeTanUI.button("Nhật ký thay ca",this::xemNhatKy));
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
        String filterRole = switch (Objects.toString(locVaiTroCa.getValue(), "")) {
            case "Bác sĩ" -> "BAC_SI";
            case "Lễ tân" -> "LE_TAN";
            default -> null;
        };
        for(int i=0;i<7;i++) {
            var day=monday.plusDays(i);var h=LeTanUI.label((i==6?"Chủ nhật":"Thứ "+(i+2))+"\n"+day.format(DateTimeFormatter.ofPattern("dd/MM")),"calendar-heading");
            h.setMinHeight(68);h.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);if(day.equals(LocalDate.now()))h.getStyleClass().add("calendar-today");grid.add(h,i+1,0);
            for(int j=0;j<3;j++) {
                String shift=List.of("Sáng","Chiều","Tối").get(j);
                boolean past=DieuHanh_BUS.caDaQua(day,shift);
                var cell=new VBox(8);cell.getStyleClass().add("calendar-cell");cell.setMinHeight(138);cell.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);
                var assigned=data.rows().stream()
                        .filter(r->r.get(0).equals(day.toString())&&r.get(1).equals(shift))
                        .filter(r->!manager||filterRole==null||(r.size()>6&&filterRole.equals(r.get(6))))
                        .toList();
                for(var row:assigned){
                    String role = row.size() > 6 ? row.get(6) : "BAC_SI";
                    boolean isDoctor = "BAC_SI".equals(role);
                    String roleTag = isDoctor ? "Bác sĩ" : "LE_TAN".equals(role) ? "Lễ tân" : "Quản lý";
                    String roomText = row.get(3).isBlank() ? "" : " · " + row.get(3);
                    String cardText = "[" + roleTag + roomText + "]\n" + row.get(2)
                            + (row.get(4).isBlank() ? "" : "\n" + row.get(4));
                    var event=LeTanUI.label(cardText,"calendar-event");
                    event.getStyleClass().add(isDoctor ? "calendar-event-bacsi" : "calendar-event-letan");
                    event.setMaxWidth(Double.MAX_VALUE);
                    if(manager&&!past){
                        var del=LeTanUI.button("Xóa",()->{
                            if(util.AlertUtil.xacNhan("Xóa ca "+shift+" của "+row.get(2)+" ngày "+util.FormatUtil.ngay(day)+"?")){
                                DieuHanh_BUS.xoaCa(App.session,row.get(5),day,shift);load();
                            }
                        });
                        del.getStyleClass().add("btn-mini-danger");
                        del.setMinWidth(Region.USE_PREF_SIZE);
                        HBox actionRow;
                        if (isDoctor) {
                            var swap=LeTanUI.button("Thay ca",()->thayCa(row,day,shift));
                            swap.getStyleClass().add("btn-mini-swap");
                            swap.setMinWidth(Region.USE_PREF_SIZE);
                            actionRow = new HBox(5, swap, del);
                        } else {
                            actionRow = new HBox(5, del);
                        }
                        actionRow.setAlignment(Pos.CENTER_LEFT);
                        var card = new VBox(5, event, actionRow);
                        card.getStyleClass().addAll("calendar-card", isDoctor ? "calendar-card-bacsi" : "calendar-card-letan");
                        cell.getChildren().add(card);
                    } else {
                        cell.getChildren().add(event);
                    }
                }
                if(assigned.isEmpty())cell.getChildren().add(LeTanUI.label("—","reception-muted"));
                if(manager&&!past)cell.getChildren().add(LeTanUI.button("+ Xếp ca",()->assign(day,shift,true)));
                grid.add(cell,i+1,j+1);GridPane.setVgrow(cell,Priority.ALWAYS);
            }
        }
        for(int j=0;j<3;j++)grid.add(LeTanUI.label(List.of("Sáng","Chiều","Tối").get(j),"calendar-heading"),0,j+1);
        var scroll=new ScrollPane(grid);scroll.setFitToWidth(true);scroll.setFitToHeight(true);setCenter(scroll);
        if (manager) {
            Label legBs = new Label("Bác sĩ"); legBs.getStyleClass().addAll("status-pill", "role-pill-bacsi"); legBs.setMinWidth(Region.USE_PREF_SIZE);
            Label legLt = new Label("Lễ tân"); legLt.getStyleClass().addAll("status-pill", "role-pill-letan"); legLt.setMinWidth(Region.USE_PREF_SIZE);
            var hint = LeTanUI.label("Bấm Thay ca trên thẻ Bác sĩ để đổi người trực đột xuất (tự chuyển phiếu chờ/đang khám & lịch hẹn, ghi Nhật ký nghiệp vụ).", "reception-muted");
            var footer = new HBox(12, legBs, legLt, hint);
            footer.setAlignment(Pos.CENTER_LEFT); footer.setPadding(new Insets(12,0,0,0));
            setBottom(footer);
        } else {
            var hint=LeTanUI.label("Lịch do quản lý phân công · Chỉ hiển thị lịch của "+App.session.getHoTen()+". Ô trống là chưa được phân ca.","reception-muted");
            hint.setPadding(new Insets(12,0,0,0));setBottom(hint);
        }
    }
    private void thayCa(List<String> row, LocalDate day, String shift) {
        String bsCu = row.get(5);
        String tenBsCu = row.get(2);
        var preview = DieuHanh_BUS.xemTruocThayCa(App.session, bsCu, day, shift);
        var allDocs = DieuHanh_BUS.nhanVien(App.session, true).rows();
        var busyDocs = DieuHanh_BUS.lichLam(App.session, day).rows().stream()
                .filter(r -> r.get(0).equals(day.toString()) && r.get(1).equals(shift))
                .map(r -> r.get(5)).collect(java.util.stream.Collectors.toSet());
        ComboBox<LuaChon> bsMoi = new ComboBox<>();
        bsMoi.setMaxWidth(Double.MAX_VALUE);
        bsMoi.setPromptText("Chọn bác sĩ thay thế...");
        for (var d : allDocs) {
            if (d.get(0).equals(bsCu)) continue;
            boolean ban = busyDocs.contains(d.get(0));
            String label = d.get(1) + (ban ? " (Đã có ca này)" : " (Trống ca)");
            bsMoi.getItems().add(new LuaChon(d.get(0), label));
        }
        bsMoi.getItems().stream().filter(x -> !x.ten().contains("Đã có ca")).findFirst().ifPresent(bsMoi::setValue);
        TextField lyDo = field("VD: Nghỉ đột xuất vì sức khỏe");
        lyDo.setMaxWidth(Double.MAX_VALUE);
        String phongInfo = preview.maPhong().isBlank() ? "Chưa gán phòng"
                : preview.maPhong() + (preview.tenPhong().isBlank() ? "" : " - " + preview.tenPhong());
        Label impact = LeTanUI.label(
                "- Phiếu Chờ khám chuyển tự động (giữ nguyên STT): " + preview.soPhieuCho()
                + "\n- Phiếu Đang khám dang dở chuyển bàn giao: " + preview.soPhieuDangKham()
                + "\n- Lịch hẹn sắp tới trong ca sẽ cập nhật: " + preview.soLichHen()
                + "\n- Mọi thay đổi thực hiện trong 1 transaction và ghi vào Nhật ký nghiệp vụ.",
                "reception-muted");
        DieuHanh_BUS.KetQuaThayCa[] result = { null };
        LeTanUI.form(getScene()==null?null:getScene().getWindow(),
                "Thay ca bác sĩ đột xuất · " + shift + " · " + util.FormatUtil.ngay(day),
                "Xác nhận thay ca", 720, 480, () -> {
                    result[0] = DieuHanh_BUS.thayCa(App.session, bsCu, ma(bsMoi), day, shift, lyDo.getText());
                    load();
                },
                "Bác sĩ hiện tại", new Label(bsCu + " - " + tenBsCu),
                "Ca & Phòng trực", new Label("Ca " + shift + " · " + util.FormatUtil.ngay(day) + " · " + phongInfo),
                "Phạm vi ảnh hưởng", impact,
                "Bác sĩ thay thế *", bsMoi,
                "Lý do thay ca *", lyDo);
        if (result[0] != null) {
            var kq = result[0];
            StringBuilder msg = new StringBuilder();
            msg.append("Đã thay ca thành công trong 1 giao dịch và ghi Nhật ký nghiệp vụ:\n");
            msg.append("- Ca trực: ").append(kq.ca()).append(" ngày ").append(util.FormatUtil.ngay(kq.ngay()))
               .append(kq.maPhong().isBlank() ? "" : " - Phòng " + kq.maPhong()).append("\n");
            msg.append("- Đổi bác sĩ: ").append(kq.tenBsCu()).append(" -> ").append(kq.tenBsMoi()).append("\n");
            msg.append("- Đã chuyển ").append(kq.soPhieuCho()).append(" phiếu Chờ khám và ")
               .append(kq.soPhieuDangKham()).append(" phiếu Đang khám (giữ nguyên STT).\n");
            if (!kq.lichHenCanXacNhan().isEmpty()) {
                msg.append("\nDanh sách lịch hẹn đã chuyển sang ").append(kq.tenBsMoi())
                   .append(" (Lễ tân gọi xác nhận với khách):\n");
                for (var h : kq.lichHenCanXacNhan()) msg.append("  - ").append(h).append("\n");
            }
            if (!kq.lichHenTrungGio().isEmpty()) {
                msg.append("\nLịch hẹn bị trùng giờ với bác sĩ thay thế (Lễ tân cần gọi đổi giờ):\n");
                for (var h : kq.lichHenTrungGio()) msg.append("  - ").append(h).append("\n");
            }
            util.AlertUtil.baoThongTin(msg.toString());
        }
    }
    private void xemNhatKy() {
        details("Nhật ký nghiệp vụ thay ca", DieuHanh_BUS.nhatKyNghiepVu(App.session));
    }
    private void assign(LocalDate day,String shift,boolean lockShift) {
        var nvRows = DieuHanh_BUS.nhanVien(App.session,false).rows();
        ComboBox<LuaChon> nv = new ComboBox<>();
        nv.setMaxWidth(Double.MAX_VALUE);
        Map<String, String> roleMap = new HashMap<>();
        for (var r : nvRows) {
            String role = r.size() > 3 ? r.get(3) : "";
            roleMap.put(r.get(0), role);
            String tag = "BAC_SI".equals(role) ? "[Bác sĩ] " : "LE_TAN".equals(role) ? "[Lễ tân] " : "";
            nv.getItems().add(new LuaChon(r.get(0), tag + r.get(1)));
        }
        nv.getSelectionModel().selectFirst();
        var phong=choices(TiepNhan_BUS.phong(App.session));phong.setValue(null);phong.setMaxWidth(Double.MAX_VALUE);
        var defaultRoom = new HashMap<String, String>();
        for (var r : dao.Sql.read("SELECT maBacSi, MIN(maPhong) FROM PhongKham WHERE maBacSi IS NOT NULL AND dangNhanBenh=1 GROUP BY maBacSi").rows())
            defaultRoom.put(r.get(0), r.get(1));
        Runnable syncPhong=()->{
            boolean bs=nv.getValue()!=null&&"BAC_SI".equals(roleMap.get(nv.getValue().ma()));
            phong.setDisable(!bs);
            if(!bs) { phong.setValue(null); }
            else {
                String def = defaultRoom.get(nv.getValue().ma());
                if (def != null) phong.getItems().stream().filter(p -> p.ma().equals(def)).findFirst().ifPresent(phong::setValue);
            }
        };
        nv.setOnAction(e->syncPhong.run());syncPhong.run();
        var ca=choice(List.of("Sáng","Chiều","Tối").stream().filter(c->!DieuHanh_BUS.caDaQua(day,c)).toArray(String[]::new));
        ca.setValue(ca.getItems().contains(shift)?shift:(ca.getItems().isEmpty()?null:ca.getItems().get(0)));
        ca.setMaxWidth(Double.MAX_VALUE);
        var note=field("Ghi chú phân ca");note.setMaxWidth(Double.MAX_VALUE);
        String title="Phân ca · "+(lockShift?shift+" · ":"")+util.FormatUtil.ngay(day);
        LeTanUI.form(getScene()==null?null:getScene().getWindow(),title,"Lưu phân ca",()->{
            DieuHanh_BUS.xepCa(App.session,ma(nv),day,lockShift?shift:ca.getValue(),note.getText(),phong.isDisable()||phong.getValue()==null?null:ma(phong));load();
        },"Nhân viên",nv,"Ca làm",lockShift?new Label(shift):ca,"Phòng trực bác sĩ",phong,"Ghi chú",note);
    }
    private static ComboBox<String> hours(String initial) {
        var box=new ComboBox<String>();
        for(int m=7*60;m<=21*60;m+=15)box.getItems().add(LocalTime.of(m/60,m%60).toString());
        if(initial!=null&&!initial.isBlank()&&!box.getItems().contains(initial))box.getItems().add(initial);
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
