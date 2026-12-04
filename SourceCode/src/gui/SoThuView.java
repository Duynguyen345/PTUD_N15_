package gui;

import bus.SoThu_BUS;
import dao.Sql;
import entity.ChucVu;
import entity.PhieuKham;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.print.PrinterJob;
import main.App;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class SoThuView extends BangNghiepVu {
    private final boolean congNo;
    private final boolean lichSu;
    private final TextField tim=field("Tên, SĐT, mã BN hoặc mã hóa đơn");
    private final Label[] thongKe={new Label(),new Label(),new Label(),new Label()};

    SoThuView(boolean congNo) {
        this(congNo,false);
    }
    SoThuView(boolean congNo,boolean lichSu) {
        super(lichSu?"Hóa đơn đã thanh toán":congNo?"Thanh toán chi phí còn nợ":"Hóa đơn cuối lượt");
        this.congNo=congNo;
        this.lichSu=lichSu;getStyleClass().add("reception-screen");
        LeTanUI.table(table,lichSu?"Chưa có hóa đơn đã thanh toán.":congNo?"Không có hóa đơn đã thu một phần còn nợ.":"Chưa có hóa đơn mới chờ thu từ bác sĩ.");
        {
            HBox cards=new HBox(10);
            String[] labels={lichSu?"Hóa đơn đã trả":congNo?"Hóa đơn còn nợ":"Hóa đơn chờ thu","Bệnh nhân",lichSu?"Tổng giá trị":"Còn phải thu","Đã thanh toán"};
            for(int i=0;i<labels.length;i++){
                VBox card=LeTanUI.card(labels[i],thongKe[i]);card.setMinWidth(0);
                if(i==2 && congNo)thongKe[i].setStyle("-fx-text-fill: #b91c1c;");cards.getChildren().add(card);
            }
            String help=lichSu?"Hóa đơn đã thu đủ hoặc không phát sinh tiền. Xem phiếu và các lần thu tại đây.":congNo?
                    "Hóa đơn đã thu một phần. Thu tiếp trên cùng mã hóa đơn; mỗi lần thu ghi vào ca đang mở.":
                    "Phiếu bác sĩ đã hoàn tất, chưa có lần thu. Thu một phần sẽ chuyển sang Còn nợ; thu đủ chuyển sang Đã thanh toán.";
            getChildren().add(1,new VBox(10,LeTanUI.label(help,"reception-muted"),cards));
        }
        tim.setPrefColumnCount(22);
        actions.getChildren().add(tim);
        action("Tìm kiếm",this::load);tim.setOnAction(e->run(this::load));
        action("Làm mới",()->{tim.clear();load();});
        FlowPane footer=new FlowPane(8,8);
        footer.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        footer.getChildren().add(LeTanUI.button("Xem phiếu",()->xemHoaDon(selected())));
        footer.getChildren().add(LeTanUI.button("Lịch sử thu",()->details("Các đợt thanh toán",SoThu_BUS.dot(App.session,selected().getFirst()))));
        if(!lichSu && App.session.getChucVu()==ChucVu.LE_TAN) footer.getChildren().add(LeTanUI.button(congNo?"Xem thông tin và thu nợ":"Xem thông tin và thu tiền",this::thu));
        else if(!lichSu && !congNo && App.session.getChucVu()==ChucVu.QUAN_LY) {
            footer.getChildren().add(LeTanUI.button("Duyệt giảm giá",()->{
                String hd=selected().getFirst();TextField g=field("Số tiền giảm");
                form("Duyệt giảm giá",()->{SoThu_BUS.giamGia(App.session,hd,new BigDecimal(g.getText().trim()));load();},"Số tiền",g);
            }));
            footer.getChildren().add(LeTanUI.button("Mở lại phiếu",()->{
                String hd=selected().getFirst();TextField reason=field("Lý do điều chỉnh");
                form("Mở lại phiếu chưa thu",()->{SoThu_BUS.moLai(App.session,hd,reason.getText());load();},"Lý do",reason);
            }));
        }
        footer.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        getChildren().add(footer);load();
    }

    private void thu() {
        var row=selected();
        BigDecimal no=new BigDecimal(row.get(6));
        if(no.signum()<=0) throw new IllegalArgumentException("Hóa đơn đã thu đủ.");
        TextField amount=new TextField(no.stripTrailingZeros().toPlainString());
        var ht=choice("Tiền mặt","Chuyển khoản");
        var dv=new BangNghiepVu("Chi tiết điều trị");dv.show(SoThu_BUS.dong(App.session,row.get(0)));dv.setPrefSize(560,190);
        TextField khachDua=field("Để trống nếu khách đưa vừa đủ");
        Label tienTra=new Label();
        Runnable capNhatTienThua=()->{
            khachDua.setDisable(!"Tiền mặt".equals(ht.getValue()));
            if(khachDua.isDisabled() || khachDua.getText().isBlank()){tienTra.setText("");return;}
            try{
                BigDecimal thua=new BigDecimal(khachDua.getText().trim()).subtract(new BigDecimal(amount.getText().trim()));
                tienTra.setText(thua.signum()<0?"Tiền khách đưa chưa đủ":"Trả lại "+util.FormatUtil.tien(thua));
            } catch(NumberFormatException ex){tienTra.setText("Nhập số tiền hợp lệ");}
        };
        ht.valueProperty().addListener((o,a,b)->capNhatTienThua.run());
        amount.textProperty().addListener((o,a,b)->capNhatTienThua.run());
        khachDua.textProperty().addListener((o,a,b)->capNhatTienThua.run());
        LeTanUI.form(getScene()==null?null:getScene().getWindow(),"Thu tiền · "+row.get(0),"Xác nhận thu",()->{
            BigDecimal thu=new BigDecimal(amount.getText().trim());
            if(!khachDua.isDisabled() && !khachDua.getText().isBlank()
                    && new BigDecimal(khachDua.getText().trim()).compareTo(thu)<0)
                throw new IllegalArgumentException("Tiền khách đưa chưa đủ cho đợt thu.");
            SoThu_BUS.thu(App.session,row.get(0),thu,
                    "Tiền mặt".equals(ht.getValue())?"TIEN_MAT":"CHUYEN_KHOAN",no);
        },"Bệnh nhân",new Label(row.get(3)+" · "+row.get(2)+" · "+row.get(11)),"Dịch vụ",dv,
          "Tổng hóa đơn",new Label(tien(row.get(4))),"Đã thanh toán",new Label(tien(row.get(5))),
          "Còn phải thu",new Label(tien(row.get(6))),"Số tiền thu đợt này",amount,"Hình thức",ht,"Tiền khách đưa",new VBox(4,khachDua,tienTra));
        load();
    }

    private static String tien(String so){return util.FormatUtil.tien(new BigDecimal(so));}

    void load() {
        Sql.Grid data=lichSu?SoThu_BUS.danhSach(App.session,tim.getText(),"Đã thanh toán",null,null):
                congNo?SoThu_BUS.conNo(App.session,tim.getText()):SoThu_BUS.choThu(App.session,tim.getText());
        var previous=table.getSelectionModel().getSelectedItem();
        show(data);
        if(previous!=null) table.getItems().stream().filter(r->r.getFirst().equals(previous.getFirst())).findFirst().ifPresent(table.getSelectionModel()::select);
        {
            thongKe[0].setText(data.rows().size()+" hóa đơn");
            thongKe[1].setText(data.rows().stream().map(r->r.get(2)).distinct().count()+" bệnh nhân");
            for(int i=0;i<2;i++){
                final int index=i==0?(lichSu?4:6):5;
                thongKe[2+i].setText(util.FormatUtil.tien(data.rows().stream().map(r->new BigDecimal(r.get(index))).reduce(BigDecimal.ZERO,BigDecimal::add)));
            }
        }
        var cols=List.copyOf(table.getColumns());
        table.getColumns().setAll(List.of(cols.get(0),cols.get(8),cols.get(2),cols.get(3),cols.get(11),
                cols.get(4),cols.get(5),cols.get(6),cols.get(7)));
        for(int i=5;i<=7;i++) {
            @SuppressWarnings("unchecked") var col=(TableColumn<List<String>,String>)table.getColumns().get(i);
            LeTanUI.money(col,i==7&&!lichSu);
        }
        double[] widths={145,100,100,180,115,135,135,135,130};
        for(int i=0;i<widths.length;i++)table.getColumns().get(i).setPrefWidth(widths[i]);
    }
    private void xemHoaDon(List<String> row) {
        var phieu=SoThu_BUS.phieuThu(App.session,row.getFirst());
        var h=phieu.hoaDon();
        List<String> lines=new ArrayList<>(List.of("HÓA ĐƠN ĐIỀU TRỊ",h.get(0)+" · "+h.get(1),
                h.get(2)+" · "+h.get(3)+" · "+h.get(4),""));
        for(var d:phieu.dichVu().rows())
            lines.add(d.get(0)+" "+d.get(1)+" · "+d.get(2)+" × "+tien(d.get(3))+" = "+tien(d.get(4)));
        lines.addAll(List.of("Giảm giá: "+tien(h.get(5)),"Tổng hóa đơn: "+tien(h.get(6)),
                "Đã thu: "+tien(h.get(7)),"Còn nợ: "+tien(h.get(8)),"","Các đợt thu"));
        for(var d:phieu.dotThu().rows()) lines.add(d.get(0)+" · "+d.get(2)+" · "+tien(d.get(1)));
        inPhieu("Hóa đơn "+row.get(0),lines);
    }
    static Optional<Map<String,BigDecimal>> giaRang(List<bus.SoThu_BUS.Dong> dong) {
        Map<String,TextField> fields=new LinkedHashMap<>();
        List<Object> input=new ArrayList<>();
        for(var d:dong) if(!d.rang().isEmpty()) {
            TextField amount=new TextField(d.gia().toPlainString());fields.put(d.dichVu()+"/"+d.rang(),amount);
            input.add(d.ten()+" · răng "+d.rang());input.add(amount);
        }
        if(fields.isEmpty()) return Optional.of(Map.of());
        Map<String,BigDecimal> values=new HashMap<>();
        boolean[] ok={false};
        form("Đơn giá điều trị từng răng",()->{
            for(var entry:fields.entrySet()) {
                BigDecimal v=new BigDecimal(entry.getValue().getText().trim());
                if(v.signum()<0 || v.scale()>2) throw new IllegalArgumentException("Đơn giá không hợp lệ.");
                values.put(entry.getKey(),v);
            }
            ok[0]=true;
        },input.toArray());
        return ok[0]?Optional.of(values):Optional.empty();
    }
    static void phieuDieuTri(PhieuKham pk) {
        String hd=SoThu_BUS.hoaDonCuaPhieu(App.session,pk.getMaPhieuKham());
        if(hd==null) throw new IllegalStateException("Chưa phát hành hóa đơn.");
        var data=SoThu_BUS.dong(App.session,hd);
        List<String> lines=new ArrayList<>(List.of("PHIẾU KHÁM VÀ ĐIỀU TRỊ",pk.getMaPhieuKham()+"   "+hd,
                pk.getMaBenhNhan()+"   "+pk.getTenBenhNhan(),"Nha sĩ: "+pk.getTenBacSi()+"   Ngày khám: "+pk.getNgayKham(),
                "Chẩn đoán: "+Objects.toString(pk.getChanDoan(),""),""));
        BigDecimal sum=BigDecimal.ZERO;
        for(var row:data.rows()) {lines.add(row.get(0)+(row.get(1).isBlank()?"":" · răng "+row.get(1))
                +"    "+row.get(2)+" × "+row.get(3)+" = "+row.get(4));sum=sum.add(new BigDecimal(row.get(4)));}
        lines.add("Tổng điều trị: "+util.FormatUtil.tien(sum));
        if(pk.getNgayHenTiep()!=null) lines.add("Ngày tái khám: "+pk.getNgayHenTiep());
        inPhieu("Phiếu điều trị",lines);
    }
    private static void inPhieu(String title,List<String> lines) {
        Dialog<Void> dlg=new Dialog<>();dlg.setTitle(title);
        TextArea preview=new TextArea(String.join("\n",lines));preview.setEditable(false);preview.setWrapText(true);
        Button print=button("In phiếu",()->{
            PrinterJob job=PrinterJob.createPrinterJob();
            if(job==null) throw new IllegalStateException("Chưa có máy in.");
            if(!job.showPrintDialog(dlg.getDialogPane().getScene().getWindow())) return;
            var layout=job.getJobSettings().getPageLayout();
            VBox page=new VBox(5);page.setPrefWidth(layout.getPrintableWidth());
            double height=0;
            for(String line:lines) {
                Label label=new Label(line); label.setWrapText(true);label.setPrefWidth(layout.getPrintableWidth());
                new javafx.scene.Scene(new VBox(label));label.applyCss();
                double h=label.prefHeight(layout.getPrintableWidth())+5;
                ((VBox)label.getParent()).getChildren().clear();
                if(height+h>layout.getPrintableHeight() && !page.getChildren().isEmpty()){
                    if(!job.printPage(layout,page)){job.cancelJob();return;}
                    page=new VBox(5);page.setPrefWidth(layout.getPrintableWidth());height=0;
                }
                page.getChildren().add(label);height+=h;
            }
            if(job.printPage(layout,page)) job.endJob();else job.cancelJob();
        });
        dlg.getDialogPane().setContent(new VBox(10,preview,print));dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);dlg.showAndWait();
    }
}
