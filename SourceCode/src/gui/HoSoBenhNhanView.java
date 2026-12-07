package gui;

import bus.BenhNhan_BUS;
import bus.PhieuKham_BUS;
import bus.TiepNhan_BUS;
import entity.BenhNhan;
import entity.PhieuKham;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import main.App;
import util.FormatUtil;
import java.util.List;

public final class HoSoBenhNhanView extends BangNghiepVu {
    private final TextField tim=field("Nhập tên, SĐT hoặc mã bệnh nhân");
    private final ComboBox<TiepNhan_BUS.TieuChiHoSo> tieuChi=new ComboBox<>();
    private final javafx.animation.PauseTransition delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(250));

    private final Label ketQua=new Label();

    public HoSoBenhNhanView() {
        super("Hồ sơ bệnh nhân");
        getStyleClass().add("reception-screen");setMinWidth(0);
        LeTanUI.table(table,"Nhập thông tin và bấm Tìm kiếm.");
        tim.setPrefColumnCount(28);
        tim.setId("patient-search");tieuChi.setId("patient-criterion");
        tieuChi.getItems().setAll(TiepNhan_BUS.TieuChiHoSo.values());tieuChi.setValue(TiepNhan_BUS.TieuChiHoSo.TAT_CA);
        var search=LeTanUI.button("Tìm kiếm",this::load);search.setId("patient-search-button");search.getStyleClass().add("btn-primary");
        var addBtn=LeTanUI.button("+ Thêm",()->suaHoSo(null));addBtn.getStyleClass().add("btn-primary");
        FlowPane bar=new FlowPane(10,10,tieuChi,tim,search,LeTanUI.button("Làm mới",()->{delay.stop();tim.clear();load();}),addBtn);
        getChildren().add(1,bar);
        getChildren().add(2,ketQua);
        action("Chi tiết và lịch sử",this::lichSu);
        action("Sửa hồ sơ",()->suaHoSo(benhNhanDaChon()));
        actions.getChildren().forEach(n->n.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull()));
        Button btnHuyCho = LeTanUI.button("Hủy lượt chờ", this::huyCho);
        btnHuyCho.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(() -> {
            var r = table.getSelectionModel().getSelectedItem();
            return r == null || !"Chờ khám".equals(r.get(5));
        }, table.getSelectionModel().selectedItemProperty()));
        actions.getChildren().add(btnHuyCho);
        tim.setOnAction(e->load());
        delay.setOnFinished(e->load());
        tim.textProperty().addListener((o,a,b)->{table.getItems().clear();ketQua.setText("Đang tìm…");delay.playFromStart();});
        tieuChi.setOnAction(e->{tim.setPromptText(switch(tieuChi.getValue()){
            case SDT -> "Nhập SĐT hoặc một phần SĐT";
            case HO_TEN -> "Nhập họ tên (có dấu hoặc không dấu)";
            case MA_BENH_NHAN -> "Nhập mã bệnh nhân, ví dụ BN000001";
            default -> "Nhập tên, SĐT hoặc mã bệnh nhân";
        });load();});
        load();
    }

    private BenhNhan benhNhanDaChon() {
        return BenhNhan_BUS.layBenhNhanTheoMa(selected().getFirst());
    }

    private void load() {
        delay.stop();
        var selected=table.getSelectionModel().getSelectedItem();
        String selectedId=selected==null?null:selected.getFirst();
        table.getItems().clear();
        ketQua.setManaged(true);ketQua.setStyle("");
        dao.Sql.Grid data;
        try {data=TiepNhan_BUS.hoSo(App.session,tieuChi.getValue(),tim.getText());}
        catch(RuntimeException ex) {
            ketQua.setText(ex.getMessage());ketQua.setStyle("-fx-text-fill: #b91c1c;");
            table.setPlaceholder(new Label("Kiểm tra tiêu chí và từ khóa tìm kiếm."));
            return;
        }
        show(data);
        ketQua.setText(tim.getText().isBlank()?"Chọn tiêu chí, nhập từ khóa rồi bấm Tìm kiếm hoặc Enter.":
            data.rows().isEmpty()?"Không tìm thấy bệnh nhân.":data.rows().size()==50?"Hiển thị 50 hồ sơ đầu tiên. Nhập thêm thông tin để thu hẹp kết quả.":"Tìm thấy "+data.rows().size()+" hồ sơ.");
        table.setPlaceholder(new Label(tim.getText().isBlank()?"Nhập thông tin để tìm hồ sơ bệnh nhân.":"Không có hồ sơ phù hợp."));
        double[] widths={110,195,118,108,78,125,170};
        for(int i=0;i<widths.length;i++)table.getColumns().get(i).setPrefWidth(widths[i]);
        @SuppressWarnings("unchecked")
        TableColumn<List<String>,String> trangThaiCol=(TableColumn<List<String>,String>)(TableColumn<?,?>)table.getColumns().get(5);
        trangThaiCol.setCellFactory(col->new TableCell<>() {
            protected void updateItem(String item,boolean empty) {
                super.updateItem(item,empty);
                setText(null);
                if(empty || item==null || item.isBlank()){setGraphic(null);return;}
                Label badge=new Label(item);
                badge.getStyleClass().addAll("status-pill","Đang khám".equals(item)?"badge-dang":"badge-cho");
                setGraphic(badge);
            }
        });
        @SuppressWarnings("unchecked")
        TableColumn<List<String>,String> hen=(TableColumn<List<String>,String>)(TableColumn<?,?>)table.getColumns().get(6);
        hen.setCellFactory(col->new TableCell<>() {
            protected void updateItem(String item,boolean empty) {
                super.updateItem(item,empty);
                setText(null);
                if(empty || item==null || item.isBlank()){setGraphic(null);return;}
                Label badge=new Label(item);
                badge.getStyleClass().addAll("status-pill","badge-hen");
                setGraphic(badge);
            }
        });
        var col=new TableColumn<List<String>,Void>("Thao tác");
        col.setPrefWidth(180);col.setMinWidth(175);
        col.setCellFactory(c->new TableCell<>() {
            final Button btn=button("+ Tiếp nhận khám",()->tiepNhan(BenhNhan_BUS.layBenhNhanTheoMa(getTableRow().getItem().getFirst())));
            { btn.getStyleClass().add("btn-primary"); }
            protected void updateItem(Void value,boolean empty) {
                super.updateItem(value,empty);
                var row=empty?null:getTableView().getItems().get(getIndex());
                btn.setDisable(row==null || !row.get(5).isEmpty());
                setGraphic(row==null?null:btn);
            }
        });
        table.getColumns().add(col);
        if(selectedId!=null)table.getItems().stream().filter(r->selectedId.equals(r.getFirst())).findFirst().ifPresent(table.getSelectionModel()::select);
        table.setVisible(true); table.setManaged(true);
        actions.setVisible(true); actions.setManaged(true);
    }

    private void huyCho() {
        var row = selected();
        if (!"Chờ khám".equals(row.get(5)))
            throw new IllegalStateException("Chỉ hủy được lượt đang ở trạng thái Chờ khám.");
        TextField lyDo = field("VD: Khách đổi ý về trước / lập nhầm bác sĩ");
        lyDo.setMaxWidth(Double.MAX_VALUE);
        LeTanUI.form(getScene() == null ? null : getScene().getWindow(),
                "Hủy lượt chờ khám · " + row.get(1), "Xác nhận hủy lượt chờ", 560, 290, () -> {
                    PhieuKham_BUS.huyChoKhamCuaBenhNhan(App.session, row.get(0), lyDo.getText());
                    load();
                },
                "Bệnh nhân", new Label(row.get(0) + " · " + row.get(1) + " · " + row.get(2)),
                "Lý do hủy *", lyDo,
                "Lưu ý", LeTanUI.label("Chỉ hủy được phiếu Chờ khám chưa vào ghế. Thao tác được ghi vào Nhật ký nghiệp vụ và mở khóa tiếp nhận lại.", "reception-muted"));
    }

    private void suaHoSo(BenhNhan cu) {
        boolean moi=cu==null;
        TextField ten=field("Họ tên"),sdt=field("Số điện thoại"),diaChi=field("Địa chỉ"),diUng=field("VD: Không, hoặc dị ứng Penicillin / thuốc tê");
        DatePicker sinh=new DatePicker();
        var gt=choice("Nam","Nữ","Khác");gt.setValue(null);
        if(!moi) {
            ten.setText(cu.getHoTen());sdt.setText(cu.getSoDienThoai());sinh.setValue(cu.getNgaySinh());
            gt.setValue(cu.getGioiTinh());diaChi.setText(cu.getDiaChi());
            diUng.setText(java.util.Objects.toString(cu.getTienSuDiUng(), ""));
        }
        Dialog<BenhNhan> dlg=new Dialog<>();
        if(getScene()!=null)dlg.initOwner(getScene().getWindow());
        dlg.setTitle(moi?"Thêm bệnh nhân":"Sửa hồ sơ");dlg.setResizable(true);
        dlg.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        dlg.getDialogPane().getStyleClass().add("reception-dialog");
        dlg.getDialogPane().setPrefWidth(640);

        GridPane grid=new GridPane();grid.setHgap(16);grid.setVgap(12);grid.setPadding(new javafx.geometry.Insets(8));
        var c1=new ColumnConstraints(135);var c2=new ColumnConstraints();c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1,c2);
        ten.setMaxWidth(Double.MAX_VALUE);sdt.setMaxWidth(Double.MAX_VALUE);sinh.setMaxWidth(Double.MAX_VALUE);gt.setMaxWidth(Double.MAX_VALUE);diaChi.setMaxWidth(Double.MAX_VALUE);diUng.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(diaChi,Priority.ALWAYS);
        grid.addRow(0,LeTanUI.label("Họ tên *","reception-muted"),ten);
        grid.addRow(1,LeTanUI.label("Số điện thoại *","reception-muted"),sdt);
        grid.addRow(2,LeTanUI.label("Ngày sinh","reception-muted"),sinh);
        grid.addRow(3,LeTanUI.label("Giới tính","reception-muted"),gt);
        grid.addRow(4,LeTanUI.label("Địa chỉ","reception-muted"),new HBox(8,diaChi,LeTanUI.button("Chọn địa chỉ",()->
                new ChonDiaChiDialog(diaChi.getScene().getWindow(),diaChi.getText()).showAndWait().ifPresent(diaChi::setText))));
        grid.addRow(5,LeTanUI.label("Tiền sử dị ứng","reception-muted"),diUng);
        Label trung=new Label();trung.getStyleClass().add("reception-error");trung.setWrapText(true);
        grid.add(trung,0,6,2,1);
        dlg.getDialogPane().setContent(new VBox(12,LeTanUI.label(moi?"Thêm hồ sơ bệnh nhân mới":"Cập nhật hồ sơ · "+cu.getMaBenhNhan(),"reception-title"),grid));
        ButtonType save=new ButtonType(moi?"Lưu & Tiếp nhận khám":"Lưu",ButtonBar.ButtonData.OK_DONE);
        ButtonType use=new ButtonType("Tiếp nhận hồ sơ cũ",ButtonBar.ButtonData.OTHER);
        dlg.getDialogPane().getButtonTypes().addAll(save,use,new ButtonType("Hủy",ButtonBar.ButtonData.CANCEL_CLOSE));
        var oldButton=dlg.getDialogPane().lookupButton(use);
        oldButton.setVisible(false);oldButton.managedProperty().bind(oldButton.visibleProperty());
        BenhNhan[] patient={cu},duplicate={null};
        Runnable check=()->{
            String phone=sdt.getText().trim();
            duplicate[0]=phone.matches("0[0-9]{9}")?BenhNhan_BUS.layBenhNhanTheoSDT(phone).stream()
                    .filter(b->!b.equals(cu) && phone.equals(b.getSoDienThoai())).findFirst().orElse(null):null;
            trung.setText(duplicate[0]==null?"":"SĐT đã có hồ sơ "+duplicate[0].getMaBenhNhan()+" · "+duplicate[0].getHoTen());
            oldButton.setVisible(moi && duplicate[0]!=null);
            dlg.getDialogPane().lookupButton(save).setDisable(duplicate[0]!=null);
        };
        sdt.textProperty().addListener((o,a,b)->run(check));
        dlg.getDialogPane().lookupButton(save).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            try {
                sinh.commitValue();
                String allergy = diUng.getText() == null || diUng.getText().isBlank() ? null : diUng.getText().trim();
                if(moi) patient[0]=BenhNhan_BUS.taoHoSo(App.session,ten.getText(),sinh.getValue(),sdt.getText(),null,diaChi.getText(),allergy,gt.getValue());
                else {
                    cu.setHoTen(ten.getText());cu.setSoDienThoai(sdt.getText());cu.setNgaySinh(sinh.getValue());
                    cu.setDiaChi(diaChi.getText());cu.setGioiTinh(gt.getValue());cu.setTienSuDiUng(allergy);
                    BenhNhan_BUS.capNhatHoSo(App.session,cu);
                }
            } catch(RuntimeException ex){e.consume();run(check);util.AlertUtil.baoLoi(ex.getMessage());}
        });
        dlg.setResultConverter(b->b==use?duplicate[0]:b==save?patient[0]:null);
        dlg.showAndWait().ifPresent(b->{
            tieuChi.setValue(TiepNhan_BUS.TieuChiHoSo.MA_BENH_NHAN);tim.setText(b.getMaBenhNhan());load();
            table.getItems().stream().filter(r->r.getFirst().equals(b.getMaBenhNhan())).findFirst().ifPresent(r->{
                table.getSelectionModel().select(r);
                if(moi && r.get(5).isBlank()) tiepNhan(b);
            });
        });
    }

    private record BacSiCa(String ma, String hoTen, String maPhong, String tenPhong, boolean dangKham, int cho, String ca) {
        String trangThaiText() { return dangKham ? "Đang khám" : "Đang trống"; }
        @Override public String toString() {
            String phongPart = (maPhong == null || maPhong.isBlank()) ? "Chưa gán phòng" : maPhong;
            return ma + " - " + hoTen + " - " + phongPart + " (" + trangThaiText() + " | Chờ: " + cho + ")";
        }
    }

    private static ListCell<BacSiCa> bacSiCell(boolean isButtonCell) {
        return new ListCell<>() {
            @Override protected void updateItem(BacSiCa item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(isButtonCell ? "Chọn bác sĩ đang trong ca trực..." : null);
                    setGraphic(null);
                    if (isButtonCell) setStyle("-fx-text-fill: #94A3B8;");
                    return;
                }
                setText(null);
                setStyle("");
                String phongPart = (item.maPhong() == null || item.maPhong().isBlank()) ? "Chưa gán phòng" : item.maPhong();
                Label ten = new Label(item.ma() + " - " + item.hoTen() + " - " + phongPart + " (");
                ten.setStyle("-fx-text-fill: #0F172A; -fx-font-weight: bold;");
                Label dot = new Label(item.dangKham() ? "Đang khám" : "Đang trống");
                dot.setStyle("-fx-font-weight: bold; -fx-text-fill: " + (item.dangKham() ? "#EA580C;" : "#16A34A;"));
                Label cho = new Label(" | Chờ: " + item.cho() + ")");
                cho.setStyle("-fx-text-fill: #475569;");
                HBox row = new HBox(2, ten, dot, cho);
                row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                setGraphic(row);
            }
        };
    }

    private void tiepNhan(BenhNhan bn) {
        moTiepNhan(getScene() == null ? null : getScene().getWindow(), bn, this::load);
    }

    static void moTiepNhan(javafx.stage.Window owner, BenhNhan bn, Runnable onDone) {
        var hen=TiepNhan_BUS.lichCuaKhach(App.session,bn.getMaBenhNhan()).rows();
        var lich=hen.isEmpty()?null:hen.getFirst();
        var bacSiRows=TiepNhan_BUS.bacSiTrongCa(App.session).rows();
        String caHienTai=TiepNhan_BUS.caLuc(java.time.LocalTime.now());
        ComboBox<BacSiCa> bs=new ComboBox<>();
        bs.setMaxWidth(Double.MAX_VALUE);
        bs.setPromptText("Chọn bác sĩ đang trong ca trực...");
        bs.setCellFactory(lv -> bacSiCell(false));
        bs.setButtonCell(bacSiCell(true));
        for(var r:bacSiRows) {
            bs.getItems().add(new BacSiCa(
                    r.get(0), r.get(1), r.get(2),
                    r.size() > 5 ? r.get(5) : "",
                    !"0".equals(r.get(3)),
                    Integer.parseInt(r.get(4)),
                    r.size() > 6 && !r.get(6).isBlank() ? r.get(6) : caHienTai));
        }
        Label so=new Label("Tự động cấp khi chọn bác sĩ");
        so.getStyleClass().add("readonly-auto-label");
        TextField phongAuto=new TextField();
        phongAuto.setEditable(false);
        phongAuto.setFocusTraversable(false);
        phongAuto.setMaxWidth(Double.MAX_VALUE);
        phongAuto.setPromptText("Tự động xác định theo ca trực của bác sĩ");
        phongAuto.getStyleClass().add("readonly-auto-field");
        String[] maPhongChon = { null };
        Runnable capNhatPhongVaSo = () -> {
            BacSiCa sel = bs.getValue();
            if (sel == null) {
                maPhongChon[0] = null;
                phongAuto.clear();
                so.setText("Tự động cấp khi chọn bác sĩ");
                return;
            }
            maPhongChon[0] = sel.maPhong();
            if (sel.maPhong() == null || sel.maPhong().isBlank()) {
                phongAuto.setText("Bác sĩ chưa được phân phòng trực ca " + sel.ca().toLowerCase());
                so.setText("Cần Quản lý gán phòng trực cho ca này");
                return;
            }
            String tenP = sel.tenPhong().isBlank() ? sel.maPhong() : sel.maPhong() + " - " + sel.tenPhong();
            phongAuto.setText(tenP + " (Theo lịch trực ca " + sel.ca().toLowerCase() + ")");
            var id = TiepNhan_BUS.soDuKien(App.session, sel.maPhong());
            so.setText(id.get(0) + "   ·   STT " + String.format("%03d", Integer.parseInt(id.get(1))) + " (dự kiến)");
        };
        bs.valueProperty().addListener((o,a,b)->capNhatPhongVaSo.run());
        if(lich!=null) bs.getItems().stream().filter(b->b.ma().equals(lich.get(1))).findFirst().ifPresent(bs::setValue);
        capNhatPhongVaSo.run();

        boolean bsHenNgoaiCa = lich != null && bs.getItems().stream().noneMatch(b -> b.ma().equals(lich.get(1)));
        CheckBox boLienKetHen = new CheckBox("Bác sĩ theo lịch hẹn hiện ngoài ca — tiếp nhận sang bác sĩ trực hiện tại (bỏ liên kết lịch hẹn cũ)");
        boLienKetHen.setWrapText(true);
        boLienKetHen.setSelected(bsHenNgoaiCa);
        boLienKetHen.setVisible(lich != null);
        boLienKetHen.setManaged(lich != null);

        var noInfo = TiepNhan_BUS.congNoBenhNhan(App.session, bn.getMaBenhNhan());
        int soHdNo = Integer.parseInt(noInfo.get(0));
        java.math.BigDecimal tongNo = new java.math.BigDecimal(noInfo.get(1));
        Label canhBaoNo = new Label();
        canhBaoNo.setWrapText(true);
        boolean coNo = soHdNo > 0 && tongNo.signum() > 0;
        if (coNo) {
            canhBaoNo.setText("Lưu ý: Bệnh nhân đang có " + soHdNo + " hóa đơn còn nợ (" + FormatUtil.tien(tongNo)
                    + "), thu tiếp tại mục Hóa đơn và thanh toán.");
            canhBaoNo.setStyle("-fx-text-fill: #B45309; -fx-font-weight: bold;");
        }
        canhBaoNo.setVisible(coNo);
        canhBaoNo.setManaged(coNo);

        TextField lyDo=field("Lý do khám (tùy chọn)");
        lyDo.setMaxWidth(Double.MAX_VALUE);
        Label nhac=new Label();
        nhac.setWrapText(true);
        if(bacSiRows.isEmpty()) {
            String khungCa=switch(caHienTai){case "Sáng"->"< 12:00";case "Chiều"->"12:00 – 17:59";default->"≥ 18:00";};
            nhac.setText("Chưa có bác sĩ trực ca "+caHienTai+" ("+khungCa+") hôm nay. Quản lý có thể xếp ca ở Lịch làm việc.");
            nhac.getStyleClass().add("info-banner");
        } else if(lich!=null) {
            nhac.setText("Khách có lịch hẹn hôm nay · "+lich.get(2)+(bsHenNgoaiCa?" · Bác sĩ đã hẹn hiện ngoài ca trực":""));
            nhac.getStyleClass().add("info-banner");
        } else {
            nhac.setText("Đang hiển thị "+bacSiRows.size()+" bác sĩ trực ca "+caHienTai.toLowerCase()+" (sắp xếp ưu tiên bác sĩ trống / ít chờ nhất).");
            nhac.getStyleClass().add("reception-muted");
        }

        Label trangThaiBadge = new Label("Chờ khám");
        trangThaiBadge.getStyleClass().addAll("status-pill", "badge-cho");

        PhieuKham[] pk={null};
        Dialog<Void> dlg=new Dialog<>();
        if(owner!=null)dlg.initOwner(owner);
        dlg.setTitle("Tiếp nhận khám");dlg.setResizable(true);
        var pane=dlg.getDialogPane();
        pane.getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        pane.getStyleClass().add("reception-dialog");
        pane.setPrefWidth(720);
        GridPane grid=new GridPane();grid.setHgap(18);grid.setVgap(12);grid.setPadding(new javafx.geometry.Insets(6));
        var c1=new ColumnConstraints(145);var c2=new ColumnConstraints();c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1,c2);
        Label bnInfo=new Label(bn.getMaBenhNhan()+" · "+bn.getHoTen()+" · "+bn.getSoDienThoai());
        bnInfo.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F172A; -fx-font-size: 14.5px;");
        grid.addRow(0,LeTanUI.label("Bệnh nhân","reception-muted"),bnInfo);
        grid.addRow(1,LeTanUI.label("Mã phiếu / STT","reception-muted"),so);
        grid.addRow(2,LeTanUI.label("Trạng thái","reception-muted"),trangThaiBadge);
        grid.add(new VBox(6, canhBaoNo, nhac, boLienKetHen),0,3,2,1);
        grid.addRow(4,LeTanUI.label("Bác sĩ phụ trách *","reception-muted"),bs);
        grid.addRow(5,LeTanUI.label("Phòng / Ghế","reception-muted"),phongAuto);
        grid.addRow(6,LeTanUI.label("Lý do khám","reception-muted"),lyDo);
        Label error=LeTanUI.label("","reception-error");error.setManaged(false);error.setVisible(false);
        pane.setContent(new VBox(14,LeTanUI.label("Tiếp nhận khám","reception-title"),grid,error));
        ButtonType ok=new ButtonType("Xác nhận tiếp nhận khám",ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel=new ButtonType("Hủy",ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().addAll(ok,cancel);
        pane.lookupButton(ok).getStyleClass().add("btn-primary");
        pane.lookupButton(ok).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            try {
                if(bs.getValue()==null) throw new IllegalArgumentException("Vui lòng chọn bác sĩ phụ trách trong ca trực.");
                String maHenTruyen = (lich == null || boLienKetHen.isSelected()) ? null : lich.getFirst();
                pk[0]=PhieuKham_BUS.lapPhieuKham(App.session,bn,bs.getValue().ma(),maPhongChon[0],lyDo.getText(),maHenTruyen);
            } catch(RuntimeException ex){
                e.consume();error.setText(ex.getMessage());error.setManaged(true);error.setVisible(true);
            }
        });
        dlg.showAndWait();
        if(onDone != null) onDone.run();
        if(pk[0]!=null) {
            Dialog<Void> previewDlg=new Dialog<>();
            if(owner!=null)previewDlg.initOwner(owner);
            previewDlg.setTitle("Phiếu tiếp nhận · "+pk[0].getMaPhieuKham());
            previewDlg.setResizable(true);
            previewDlg.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
            previewDlg.getDialogPane().getStyleClass().add("reception-dialog");
            var sheet=PhieuTiepNhanView.tao(pk[0],bn,App.session);
            var scroll=new ScrollPane(sheet);scroll.setPrefViewportWidth(800);scroll.setPrefViewportHeight(560);scroll.setFitToWidth(true);
            Button print=button("In phiếu",()->{
                var job=javafx.print.PrinterJob.createPrinterJob();
                if(job==null) throw new IllegalStateException("Chưa có máy in.");
                if(!job.showPrintDialog(owner)) return;
                var page=PhieuTiepNhanView.tao(pk[0],bn,App.session);
                var layout=job.getJobSettings().getPageLayout();
                double scale=Math.min(layout.getPrintableWidth()/760,layout.getPrintableHeight()/1075);
                page.getTransforms().add(new javafx.scene.transform.Scale(scale,scale));
                if(job.printPage(page)) job.endJob();else job.cancelJob();
            });
            print.getStyleClass().add("btn-primary");
            previewDlg.getDialogPane().setContent(new VBox(10,LeTanUI.label("STT "+String.format("%03d",pk[0].getSoThuTu())+" · "+pk[0].getPhong().getTenPhong(),"reception-section"),scroll,new HBox(print)));
            previewDlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);previewDlg.showAndWait();
        }
    }

    private void lichSu() {
        BenhNhan bn=benhNhanDaChon();
        StringBuilder text=new StringBuilder(bn.getHoTen()+" · "+bn.getMaBenhNhan()+"\nSĐT: "+bn.getSoDienThoai()+"\nĐịa chỉ: "+java.util.Objects.toString(bn.getDiaChi(),"")+"\n");
        for(var p:BenhNhan_BUS.layLichSuPhieuKham(App.session,bn.getMaBenhNhan()))
            text.append("\n").append(FormatUtil.ngay(p.getNgayKham())).append(" · ").append(p.getMaPhieuKham())
                .append(" · ").append(p.getTenBacSi()).append(" · ").append(p.getTrangThai()).append("\n")
                .append(java.util.Objects.toString(p.getChanDoan(),p.getLyDoKham())).append("\n");
        var area=new TextArea(text.toString());area.setEditable(false);area.setWrapText(true);area.setPrefSize(720,460);
        Dialog<Void> dlg=new Dialog<>();
        if(getScene()!=null)dlg.initOwner(getScene().getWindow());
        dlg.setTitle("Chi tiết và lịch sử khám · "+bn.getHoTen());dlg.setResizable(true);
        dlg.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        dlg.getDialogPane().getStyleClass().add("reception-dialog");
        dlg.getDialogPane().setContent(new VBox(10,LeTanUI.label(bn.getHoTen()+" · "+bn.getMaBenhNhan(),"reception-title"),area));
        dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);dlg.showAndWait();
    }
}
