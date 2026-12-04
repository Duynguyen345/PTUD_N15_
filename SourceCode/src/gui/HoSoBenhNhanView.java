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
        var search=LeTanUI.button("Tìm kiếm",this::load);search.setId("patient-search-button");
        FlowPane bar=new FlowPane(10,10,tieuChi,tim,search,LeTanUI.button("Làm mới",()->{delay.stop();tim.clear();load();}),LeTanUI.button("+ Thêm",()->suaHoSo(null)));
        getChildren().add(1,bar);
        getChildren().add(2,ketQua);
        action("Chi tiết và lịch sử",this::lichSu);
        action("Sửa hồ sơ",()->suaHoSo(benhNhanDaChon()));
        actions.getChildren().forEach(n->n.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull()));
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
        double[] widths={110,190,115,105,75,100,170};
        for(int i=0;i<widths.length;i++)table.getColumns().get(i).setPrefWidth(widths[i]);
        TableColumn<List<String>,String> hen=(TableColumn<List<String>,String>)(TableColumn<?,?>)table.getColumns().get(6);
        hen.setCellFactory(col->new TableCell<>() {
            protected void updateItem(String item,boolean empty) {
                super.updateItem(item,empty);
                Label badge=new Label(item);
                badge.setStyle("-fx-background-color: #fff0ad; -fx-text-fill: #704800; -fx-padding: 3 7;");
                setGraphic(empty || item==null || item.isBlank()?null:badge);
            }
        });
        var col=new TableColumn<List<String>,Void>("Thao tác");
        col.setPrefWidth(180);col.setMinWidth(175);
        col.setCellFactory(c->new TableCell<>() {
            final Button btn=button("+ Tiếp nhận khám",()->tiepNhan(BenhNhan_BUS.layBenhNhanTheoMa(getTableRow().getItem().getFirst())));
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

    private void suaHoSo(BenhNhan cu) {
        boolean moi=cu==null;
        TextField ten=field("Họ tên"),sdt=field("Số điện thoại"),diaChi=field("Địa chỉ");
        DatePicker sinh=new DatePicker();
        var gt=choice("Nam","Nữ","Khác");gt.setValue(null);
        if(!moi) {
            ten.setText(cu.getHoTen());sdt.setText(cu.getSoDienThoai());sinh.setValue(cu.getNgaySinh());
            gt.setValue(cu.getGioiTinh());diaChi.setText(cu.getDiaChi());
        }
        Dialog<BenhNhan> dlg=new Dialog<>();dlg.setTitle(moi?"Thêm bệnh nhân":"Sửa hồ sơ");

        GridPane grid=new GridPane();grid.setHgap(12);grid.setVgap(10);
        grid.addRow(0,new Label("Họ tên"),ten);grid.addRow(1,new Label("SĐT"),sdt);
        grid.addRow(2,new Label("Ngày sinh"),sinh);grid.addRow(3,new Label("Giới tính"),gt);
        grid.addRow(4,new Label("Địa chỉ"),new HBox(6,diaChi,button("Chọn địa chỉ",()->
                new ChonDiaChiDialog(diaChi.getScene().getWindow(),diaChi.getText()).showAndWait().ifPresent(diaChi::setText))));
        Label trung=new Label();grid.add(trung,0,5,2,1);
        dlg.getDialogPane().setContent(grid);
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
                if(moi) patient[0]=BenhNhan_BUS.taoHoSo(App.session,ten.getText(),sinh.getValue(),sdt.getText(),null,diaChi.getText(),null,gt.getValue());
                else {
                    cu.setHoTen(ten.getText());cu.setSoDienThoai(sdt.getText());cu.setNgaySinh(sinh.getValue());
                    cu.setDiaChi(diaChi.getText());cu.setGioiTinh(gt.getValue());BenhNhan_BUS.capNhatHoSo(App.session,cu);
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

    private void tiepNhan(BenhNhan bn) {
        var hen=TiepNhan_BUS.lichCuaKhach(App.session,bn.getMaBenhNhan()).rows();
        var lich=hen.isEmpty()?null:hen.getFirst();
        var bacSi=TiepNhan_BUS.bacSiTrongCa(App.session).rows();
        ComboBox<LuaChon> bs=new ComboBox<>();
        var phong=choices(TiepNhan_BUS.phong(App.session));phong.setValue(null);
        for(var r:bacSi) bs.getItems().add(new LuaChon(r.get(0),r.get(1)+" — "+("0".equals(r.get(3))?"🟢 Đang trống":"🟠 Đang khám")+" (Chờ: "+r.get(4)+")"));
        Label so=new Label("Chọn phòng để xem số dự kiến");
        phong.valueProperty().addListener((o,a,b)->{
            if(b==null){so.setText("Chọn phòng để xem số dự kiến");return;}
            var id=TiepNhan_BUS.soDuKien(App.session,b.ma());
            so.setText(id.get(0)+"   ·   STT "+id.get(1)+" (dự kiến)");
        });
        bs.valueProperty().addListener((o,a,b)->{
            if(b==null)return;
            String id=bacSi.stream().filter(r->r.get(0).equals(b.ma())).findFirst().orElseThrow().get(2);
            phong.setValue(phong.getItems().stream().filter(p->p.ma().equals(id)).findFirst().orElse(null));
        });
        if(lich!=null) bs.getItems().stream().filter(b->b.ma().equals(lich.get(1))).findFirst().ifPresent(bs::setValue);
        else bs.getSelectionModel().selectFirst();
        TextField lyDo=field("Lý do khám (tùy chọn)");
        Label nhac=new Label(lich==null?"": "Khách có lịch hẹn hôm nay · "+lich.get(2)+(bs.getValue()==null?" · Bác sĩ đã hẹn ngoài ca":""));
        if(bacSi.isEmpty()) nhac.setText("Chưa có bác sĩ trực ca. Quản lý có thể xếp ca ở Lịch làm việc.");
        PhieuKham[] pk={null};
        form("Tiếp nhận khám","Xác nhận tiếp nhận khám",()->{
            pk[0]=PhieuKham_BUS.lapPhieuKham(App.session,bn,ma(bs),ma(phong),lyDo.getText(),lich==null?null:lich.getFirst());
        },"Bệnh nhân",new Label(bn.getMaBenhNhan()+" · "+bn.getHoTen()+" · "+bn.getSoDienThoai()),
          "Mã phiếu / STT",so,"Trạng thái",new Label("Chờ khám"),"",nhac,"Bác sĩ phụ trách *",bs,
          "Phòng / Ghế *",phong,"Lý do khám",lyDo);
        load();
        if(pk[0]!=null) {
            Dialog<Void> dlg=new Dialog<>();dlg.setTitle("Phiếu tiếp nhận · "+pk[0].getMaPhieuKham());
            var sheet=PhieuTiepNhanView.tao(pk[0],bn,App.session);
            var scroll=new ScrollPane(sheet);scroll.setPrefViewportWidth(780);scroll.setPrefViewportHeight(450);
            Button print=button("In phiếu",()->{
                var job=javafx.print.PrinterJob.createPrinterJob();
                if(job==null) throw new IllegalStateException("Chưa có máy in.");
                if(!job.showPrintDialog(getScene().getWindow())) return;
                var page=PhieuTiepNhanView.tao(pk[0],bn,App.session);
                var layout=job.getJobSettings().getPageLayout();
                double scale=Math.min(layout.getPrintableWidth()/760,layout.getPrintableHeight()/1075);
                page.getTransforms().add(new javafx.scene.transform.Scale(scale,scale));
                if(job.printPage(page)) job.endJob();else job.cancelJob();
            });
            dlg.getDialogPane().setContent(new VBox(8,new Label("STT "+pk[0].getSoThuTu()+" · "+pk[0].getPhong().getTenPhong()),scroll,print));
            dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);dlg.showAndWait();
        }
    }

    private void lichSu() {
        BenhNhan bn=benhNhanDaChon();
        StringBuilder text=new StringBuilder(bn.getHoTen()+" · "+bn.getMaBenhNhan()+"\nSĐT: "+bn.getSoDienThoai()+"\nĐịa chỉ: "+java.util.Objects.toString(bn.getDiaChi(),"")+"\n");
        for(var p:BenhNhan_BUS.layLichSuPhieuKham(App.session,bn.getMaBenhNhan()))
            text.append("\n").append(FormatUtil.ngay(p.getNgayKham())).append(" · ").append(p.getMaPhieuKham())
                .append(" · ").append(p.getTenBacSi()).append(" · ").append(p.getTrangThai()).append("\n")
                .append(java.util.Objects.toString(p.getChanDoan(),p.getLyDoKham())).append("\n");
        var area=new TextArea(text.toString());area.setEditable(false);area.setWrapText(true);
        Dialog<Void> dlg=new Dialog<>();dlg.setTitle("Chi tiết và lịch sử khám");dlg.getDialogPane().setContent(area);
        dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);dlg.showAndWait();
    }
}
