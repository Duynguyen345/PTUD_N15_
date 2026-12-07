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
    private final HBox lastReceiptBar = new HBox(10);
    private final Label lastReceiptLabel = new Label();
    private String lastReceiptHd;
    private BigDecimal lastReceiptCash, lastReceiptChange;

    SoThuView(boolean congNo) {
        this(congNo,false);
    }
    SoThuView(boolean congNo,boolean lichSu) {
        super(lichSu?"Hóa đơn đã thanh toán":congNo?"Thanh toán chi phí còn nợ":"Hóa đơn cuối lượt");
        this.congNo=congNo;
        this.lichSu=lichSu;getStyleClass().add("reception-screen");setMinHeight(0);
        LeTanUI.table(table,lichSu?"Nhập mã hóa đơn, tên bệnh nhân hoặc SĐT rồi bấm Tìm kiếm để tra cứu.":congNo?"Không có hóa đơn đã thu một phần còn nợ.":"Chưa có hóa đơn mới chờ thu từ bác sĩ.");
        table.setMinHeight(120);table.setPrefHeight(260);
        {
            HBox cards=new HBox(10);
            String[] labels={lichSu?"Hóa đơn đã trả":congNo?"Hóa đơn còn nợ":"Hóa đơn chờ thu","Bệnh nhân",lichSu?"Tổng giá trị":"Còn phải thu","Đã thanh toán"};
            for(int i=0;i<labels.length;i++){
                VBox card=LeTanUI.card(labels[i],thongKe[i]);card.setMinWidth(0);
                if(i==2 && congNo)thongKe[i].setStyle("-fx-text-fill: #b91c1c;");cards.getChildren().add(card);
            }
            String help=lichSu?"Hóa đơn đã thanh toán đủ. Chọn một hóa đơn để xem / in lại hóa đơn thanh toán.":congNo?
                    "Hóa đơn liệu trình đang điều trị (đã đặt cọc / trả một phần). Thu tiếp các đợt còn lại trên cùng mã hóa đơn ở các buổi tái khám.":
                    "Thủ thuật đã Hoàn thành bắt buộc thu đủ 100%. Chỉ liệu trình Đang điều trị nhiều buổi (vd: Niềng răng, Implant) mới được đặt cọc / trả theo đợt.";
            lastReceiptBar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            lastReceiptBar.setStyle("-fx-background-color: #ECFDF5; -fx-border-color: #A7F3D0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 14;");
            lastReceiptLabel.setStyle("-fx-text-fill: #065F46; -fx-font-weight: bold;");
            var btnXemVuaThu = LeTanUI.button("Xem & In hóa đơn vừa thu", () -> {
                if (lastReceiptHd != null) {
                    var phieu = SoThu_BUS.phieuThu(App.session, lastReceiptHd);
                    HoaDonBillView.hienThi(getScene() == null ? null : getScene().getWindow(), phieu, lastReceiptCash, lastReceiptChange);
                }
            });
            btnXemVuaThu.getStyleClass().add("btn-primary");
            var sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
            lastReceiptBar.getChildren().addAll(lastReceiptLabel, sp, btnXemVuaThu);
            lastReceiptBar.setVisible(false); lastReceiptBar.setManaged(false);
            getChildren().add(1,new VBox(10,LeTanUI.label(help,"reception-muted"),cards,lastReceiptBar));
        }
        tim.setPrefColumnCount(22);
        var searchBtn = button("Tìm kiếm", this::load); searchBtn.getStyleClass().add("btn-primary");
        actions.getChildren().addAll(tim, searchBtn, button("Làm mới", ()->{tim.clear();load();}));
        tim.setOnAction(e->run(this::load));
        FlowPane footer=new FlowPane(8,8);
        footer.setMinHeight(Region.USE_PREF_SIZE);
        footer.setPadding(new javafx.geometry.Insets(4,0,4,0));
        footer.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        footer.getChildren().add(LeTanUI.button("Xem phiếu",()->xemHoaDon(selected())));
        footer.getChildren().add(LeTanUI.button("Lịch sử thu",()->details("Các đợt thanh toán",SoThu_BUS.dot(App.session,selected().getFirst()))));
        if(!lichSu && App.session.getChucVu()==ChucVu.LE_TAN) {
            var collectBtn = LeTanUI.button(congNo?"Xem thông tin và thu nợ":"Xem thông tin và thu tiền",this::thu);
            collectBtn.getStyleClass().add("btn-primary");
            footer.getChildren().add(collectBtn);
        }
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

    /** Mệnh giá tiền VNĐ dùng Math.ceil để gợi ý các mốc tiền mặt khách hay đưa cho lễ tân bấm 1 chạm. */
    private enum MenhGiaVND {
        M50K(50_000), M100K(100_000), M200K(200_000), M500K(500_000);
        final long giaTri;
        MenhGiaVND(long giaTri) { this.giaTri = giaTri; }
        static List<BigDecimal> goiY(BigDecimal canThu) {
            var set = new LinkedHashSet<BigDecimal>();
            if (canThu == null || canThu.signum() <= 0) return List.of();
            BigDecimal exact = canThu.stripTrailingZeros();
            set.add(exact);
            double v = canThu.doubleValue();
            for (MenhGiaVND m : values()) {
                long rounded = (long) (Math.ceil(v / m.giaTri) * m.giaTri);
                if (rounded > v) set.add(BigDecimal.valueOf(rounded));
            }
            long nextHalfMil = ((long) Math.floor(v / 500_000.0) + 1) * 500_000L;
            if (nextHalfMil > v) set.add(BigDecimal.valueOf(nextHalfMil));
            long nextMil = ((long) Math.floor(v / 1_000_000.0) + 1) * 1_000_000L;
            if (nextMil > v) set.add(BigDecimal.valueOf(nextMil));
            return set.stream().sorted().limit(5).toList();
        }
    }

    private void thu() {
        var row=selected();
        BigDecimal no=new BigDecimal(row.get(6));
        if(no.signum()<=0) throw new IllegalArgumentException("Hóa đơn đã thu đủ.");
        boolean choPhepTraDot = SoThu_BUS.choPhepTraTheoDot(App.session, row.get(0));

        TextField amount=new TextField(no.stripTrailingZeros().toPlainString());
        amount.setMaxWidth(Double.MAX_VALUE);
        if (!choPhepTraDot) {
            amount.setEditable(false);
            amount.getStyleClass().add("readonly-auto-field");
        }
        var ht=choice("Tiền mặt","Chuyển khoản");
        ht.setMaxWidth(Double.MAX_VALUE);
        var dv=new BangNghiepVu("");dv.setPadding(javafx.geometry.Insets.EMPTY);
        dv.getChildren().getFirst().setVisible(false);dv.getChildren().getFirst().setManaged(false);
        dv.actions.setManaged(false);dv.actions.setVisible(false);
        dv.show(SoThu_BUS.dong(App.session,row.get(0)));dv.setPrefSize(560,150);dv.setMaxHeight(170);
        LeTanUI.table(dv.table,"Không có dịch vụ.");dv.table.setFixedCellSize(36);
        dv.table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        if (dv.table.getColumns().size() >= 5) {
            double[] dw = {200, 56, 44, 115, 120};
            for (int i = 0; i < dw.length; i++) dv.table.getColumns().get(i).setPrefWidth(dw[i]);
            @SuppressWarnings("unchecked") var cGia = (TableColumn<List<String>,String>)dv.table.getColumns().get(3);
            @SuppressWarnings("unchecked") var cTT  = (TableColumn<List<String>,String>)dv.table.getColumns().get(4);
            LeTanUI.money(cGia, false); LeTanUI.money(cTT, false);
        }
        TextField khachDua=field("Nhập hoặc bấm mệnh giá khách đưa (để trống nếu vừa đủ)");
        khachDua.setMaxWidth(Double.MAX_VALUE);
        Label tienTra=new Label();
        Label duNoSauThu=new Label();
        duNoSauThu.setWrapText(true);
        FlowPane goiYKhachDua = new FlowPane(8, 6);

        Runnable napGoiYMenhGia = () -> {
            goiYKhachDua.getChildren().clear();
            boolean tienMat = "Tiền mặt".equals(ht.getValue());
            goiYKhachDua.setVisible(tienMat);
            goiYKhachDua.setManaged(tienMat);
            if (!tienMat) return;
            BigDecimal mucThu;
            try { mucThu = new BigDecimal(amount.getText().trim()); }
            catch (NumberFormatException ex) { return; }
            if (mucThu.signum() <= 0) return;
            for (BigDecimal mg : MenhGiaVND.goiY(mucThu)) {
                boolean exact = mg.compareTo(mucThu) == 0;
                String lbl = exact ? "Vừa đủ (" + util.FormatUtil.tien(mg) + ")" : util.FormatUtil.tien(mg);
                Button b = LeTanUI.button(lbl, () -> khachDua.setText(mg.stripTrailingZeros().toPlainString()));
                b.setStyle("-fx-padding: 5 10; -fx-font-size: 12px;");
                goiYKhachDua.getChildren().add(b);
            }
        };

        Runnable capNhatTienThua=()->{
            boolean tienMat = "Tiền mặt".equals(ht.getValue());
            khachDua.setDisable(!tienMat);
            napGoiYMenhGia.run();
            try {
                BigDecimal thuVal = new BigDecimal(amount.getText().trim());
                if (thuVal.signum() <= 0) {
                    duNoSauThu.setText("Nhập số tiền thu lớn hơn 0.");
                    duNoSauThu.setStyle("-fx-text-fill: #B91C1C; -fx-font-weight: bold;");
                } else if (thuVal.compareTo(no) > 0) {
                    duNoSauThu.setText("Số tiền thu vượt quá dư nợ hiện tại (" + util.FormatUtil.tien(no) + ").");
                    duNoSauThu.setStyle("-fx-text-fill: #B91C1C; -fx-font-weight: bold;");
                } else if (!choPhepTraDot) {
                    duNoSauThu.setText("Dịch vụ đã hoàn thành, cần thanh toán đủ 100%.");
                    duNoSauThu.setStyle("-fx-text-fill: #15803D; -fx-font-weight: bold;");
                } else if (thuVal.compareTo(no) == 0) {
                    duNoSauThu.setText("Thanh toán đủ 100%, không còn công nợ.");
                    duNoSauThu.setStyle("-fx-text-fill: #15803D; -fx-font-weight: bold;");
                } else {
                    BigDecimal conLai = no.subtract(thuVal);
                    duNoSauThu.setText("Thu theo đợt liệu trình, còn nợ lại " + util.FormatUtil.tien(conLai) + ".");
                    duNoSauThu.setStyle("-fx-text-fill: #B45309; -fx-font-weight: bold;");
                }
            } catch (NumberFormatException ex) {
                duNoSauThu.setText("Nhập số tiền hợp lệ.");
                duNoSauThu.setStyle("-fx-text-fill: #B91C1C;");
            }
            if(!tienMat || khachDua.getText().isBlank()){tienTra.setText("");return;}
            try{
                BigDecimal canThu = new BigDecimal(amount.getText().trim());
                BigDecimal duaVal = new BigDecimal(khachDua.getText().trim());
                BigDecimal thua = duaVal.subtract(canThu);
                if (thua.signum() < 0) {
                    tienTra.setText("Còn thiếu " + util.FormatUtil.tien(thua.abs()) + " (tiền khách đưa chưa đủ)");
                    tienTra.setStyle("-fx-text-fill: #B91C1C; -fx-font-weight: bold;");
                } else if (thua.signum() == 0) {
                    tienTra.setText("Khách đưa vừa đủ, tiền thừa: 0 đ");
                    tienTra.setStyle("-fx-text-fill: #15803D; -fx-font-weight: bold;");
                } else {
                    tienTra.setText("Trả lại " + util.FormatUtil.tien(thua));
                    tienTra.setStyle("-fx-text-fill: #0369A1; -fx-font-weight: bold; -fx-font-size: 14px;");
                }
            } catch(NumberFormatException ex){
                tienTra.setText("Nhập số tiền hợp lệ");
                tienTra.setStyle("-fx-text-fill: #B91C1C;");
            }
        };
        ht.valueProperty().addListener((o,a,b)->capNhatTienThua.run());
        amount.textProperty().addListener((o,a,b)->capNhatTienThua.run());
        khachDua.textProperty().addListener((o,a,b)->capNhatTienThua.run());
        capNhatTienThua.run();

        BigDecimal[] paidSnapshot = { null, null, null };
        HBox tongQuanTien = new HBox(16,
                new VBox(2, LeTanUI.label("Tổng hóa đơn", "reception-muted"), new Label(tien(row.get(4)))),
                new VBox(2, LeTanUI.label("Đã thanh toán", "reception-muted"), new Label(tien(row.get(5)))),
                new VBox(2, LeTanUI.label("Còn phải thu", "reception-muted"), new Label(tien(row.get(6)))));
        tongQuanTien.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 14;");
        ((Label)((VBox)tongQuanTien.getChildren().get(0)).getChildren().get(1)).setStyle("-fx-font-weight: bold; -fx-font-size: 14.5px;");
        ((Label)((VBox)tongQuanTien.getChildren().get(1)).getChildren().get(1)).setStyle("-fx-font-weight: bold; -fx-font-size: 14.5px; -fx-text-fill: #15803D;");
        ((Label)((VBox)tongQuanTien.getChildren().get(2)).getChildren().get(1)).setStyle("-fx-font-weight: bold; -fx-font-size: 15px; -fx-text-fill: #B91C1C;");

        List<Object> formFields = new ArrayList<>();
        formFields.add("Bệnh nhân"); formFields.add(new Label(row.get(3)+" · "+row.get(2)+" · "+row.get(11)));
        formFields.add("Chi tiết dịch vụ"); formFields.add(dv);
        formFields.add("Tổng hợp công nợ"); formFields.add(tongQuanTien);
        if (choPhepTraDot) {
            java.util.function.Function<BigDecimal, String> lamTronNghin = v ->
                    v.divide(new BigDecimal("1000"), 0, java.math.RoundingMode.HALF_UP)
                            .multiply(new BigDecimal("1000")).stripTrailingZeros().toPlainString();
            BigDecimal half = no.multiply(new BigDecimal("0.5"));
            BigDecimal dep = no.multiply(new BigDecimal("0.3"));
            String sFull = no.stripTrailingZeros().toPlainString();
            String sHalf = half.compareTo(new BigDecimal("1000")) >= 0 ? lamTronNghin.apply(half) : half.setScale(0, java.math.RoundingMode.HALF_UP).toPlainString();
            String sDep = dep.compareTo(new BigDecimal("1000")) >= 0 ? lamTronNghin.apply(dep) : dep.setScale(0, java.math.RoundingMode.HALF_UP).toPlainString();
            Button bFull = LeTanUI.button("Thu đủ (" + util.FormatUtil.tien(no) + ")", () -> amount.setText(sFull));
            Button bHalf = LeTanUI.button("Thu đợt 50% (" + util.FormatUtil.tien(new BigDecimal(sHalf)) + ")", () -> amount.setText(sHalf));
            Button bDep  = LeTanUI.button("Đặt cọc 30% (" + util.FormatUtil.tien(new BigDecimal(sDep)) + ")", () -> amount.setText(sDep));
            for (var b : List.of(bFull, bHalf, bDep)) b.setStyle("-fx-padding: 5 10; -fx-font-size: 12px;");
            Label noteDot = LeTanUI.label("Liệu trình đang điều trị: chọn hoặc nhập số tiền thu đợt này, phần còn lại chuyển sang mục Còn nợ.", "reception-muted");
            formFields.add("Số tiền thu đợt này");
            formFields.add(new VBox(6, noteDot, new FlowPane(8, 6, bFull, bHalf, bDep), amount, duNoSauThu));
        } else {
            formFields.add("Số tiền thanh toán");
            formFields.add(new VBox(6, amount, duNoSauThu));
        }
        formFields.add("Hình thức"); formFields.add(ht);
        formFields.add("Tiền khách đưa"); formFields.add(new VBox(6, khachDua, goiYKhachDua, tienTra));

        LeTanUI.form(getScene()==null?null:getScene().getWindow(),
                (congNo?"Thu nợ liệu trình · ":"Thu tiền · ")+row.get(0),"Xác nhận thu",760,590,()->{
            BigDecimal thu=new BigDecimal(amount.getText().trim());
            BigDecimal dua = null, thua = null;
            if(!khachDua.isDisabled() && !khachDua.getText().isBlank()) {
                dua = new BigDecimal(khachDua.getText().trim());
                if (dua.compareTo(thu) < 0)
                    throw new IllegalArgumentException("Tiền khách đưa chưa đủ (còn thiếu " + util.FormatUtil.tien(thu.subtract(dua)) + ").");
                thua = dua.subtract(thu);
            }
            SoThu_BUS.thu(App.session,row.get(0),thu,
                    "Tiền mặt".equals(ht.getValue())?"TIEN_MAT":"CHUYEN_KHOAN",no);
            paidSnapshot[0] = thu; paidSnapshot[1] = dua; paidSnapshot[2] = thua;
        }, formFields.toArray());
        if (paidSnapshot[0] != null) {
            lastReceiptHd = row.get(0);
            lastReceiptCash = paidSnapshot[1];
            lastReceiptChange = paidSnapshot[2];
            BigDecimal conLai = no.subtract(paidSnapshot[0]);
            lastReceiptLabel.setText("Đã thu " + util.FormatUtil.tien(paidSnapshot[0]) + " cho HĐ " + lastReceiptHd
                    + (conLai.signum() > 0 ? " (Còn nợ: " + util.FormatUtil.tien(conLai) + ")" : " (Đã thanh toán đủ)"));
            lastReceiptBar.setVisible(true); lastReceiptBar.setManaged(true);
        }
        load();
    }

    private static String tien(String so){return util.FormatUtil.tien(new BigDecimal(so));}

    void load() {
        Sql.Grid data;
        if (lichSu && tim.getText().isBlank()) {
            data = new Sql.Grid(
                    List.of("Mã HĐ","Phiếu","Mã BN","Bệnh nhân","Tổng tiền","Đã thu","Còn nợ","Trạng thái","Ngày lập","Tái khám","Giảm giá","SĐT"),
                    List.of());
            table.setPlaceholder(new Label("Nhập mã hóa đơn, tên bệnh nhân hoặc SĐT rồi bấm Tìm kiếm để tra cứu."));
        } else {
            data = lichSu ? SoThu_BUS.danhSach(App.session, tim.getText(), "Đã thanh toán", null, null)
                    : congNo ? SoThu_BUS.conNo(App.session, tim.getText())
                    : SoThu_BUS.choThu(App.session, tim.getText());
            table.setPlaceholder(new Label(lichSu ? "Không tìm thấy hóa đơn đã thanh toán phù hợp."
                    : congNo ? "Không có hóa đơn đã thu một phần còn nợ."
                    : "Chưa có hóa đơn mới chờ thu từ bác sĩ."));
        }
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
        double[] widths={145,95,100,175,110,120,115,120,135};
        for(int i=0;i<widths.length;i++)table.getColumns().get(i).setPrefWidth(widths[i]);
    }
    private void xemHoaDon(List<String> row) {
        var phieu=SoThu_BUS.phieuThu(App.session,row.getFirst());
        HoaDonBillView.hienThi(getScene()==null?null:getScene().getWindow(),phieu);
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
