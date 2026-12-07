package gui;

import bus.KhamBenh_BUS;
import entity.*;
import javafx.collections.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import main.App;
import util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/** One plan row is one procedure on one tooth; progress is append-only. */
final class DieuTriView extends VBox {
    private record Dong(ChiDinhDichVu dichVu, DieuTriRang rang, GhiNhanKham chanDoan) {}
    private record Buoc(Dong dong, DieuTriRang.TienTrinh lan) {}
    private static final class Nhap {
        DichVu dv; String rang, tinhTrang, gia;
        Nhap(DichVu dv,String rang,String tinhTrang,BigDecimal gia) {this.dv=dv;this.rang=rang;this.tinhTrang=tinhTrang;this.gia=gia.toPlainString();}
    }
    static final List<String> TINH_TRANG=List.of("Sâu răng","Viêm tủy","Viêm nướu","Vôi răng","Mòn cổ răng","Mẻ răng","Răng lung lay","Mất răng","Miếng trám hỏng","Răng khấp khểnh","Kiểm tra định kỳ");
    private final ObservableList<ChiDinhDichVu> dichVu;
    private final List<GhiNhanKham> ghiNhan;
    private final Runnable thayDoi;
    private final SoDoRang soDo=new SoDoRang();
    private final TableView<Dong> keHoach=new TableView<>();
    private final VBox tienTrinh=new VBox(10);
    private final Label tong=new Label();
    private final List<Button> buttons=new ArrayList<>();
    private final Map<String,String> tenBacSi=new LinkedHashMap<>();
    private PhieuKham phieu;
    private boolean dangSoanTienTrinh;
    DieuTriView(ObservableList<ChiDinhDichVu> ds,Runnable changed) {this(ds,new ArrayList<>(),changed);}
    DieuTriView(ObservableList<ChiDinhDichVu> ds,List<GhiNhanKham> ghiNhan,Runnable changed) {
        this.dichVu=ds;this.ghiNhan=ghiNhan;this.thayDoi=changed;
        getStyleClass().add("doctor-treatment");setSpacing(18);
        var condition=action("Tình trạng răng đã chọn",this::chanDoanRang);
        var legend=new FlowPane(18,8);
        for(var item:List.of(new String[]{"● Chờ điều trị","#b99116"},new String[]{"● Đang điều trị","#c57433"},new String[]{"● Hoàn thành","#24814c"})){
            var label=BacSiUI.label(item[0],"doctor-legend");label.setStyle("-fx-text-fill: "+item[1]+";");legend.getChildren().add(label);
        }
        var chart=new TitledPane("CHẨN ĐOÁN VÀ SƠ ĐỒ RĂNG",new VBox(12,soDo,new FlowPane(8,8,condition),legend));
        chart.setAnimated(false);chart.setExpanded(false);
        BacSiUI.table(keHoach,"Chọn răng để ghi nhận tình trạng, hoặc thêm kế hoạch điều trị.");
        BacSiDialog.cot(keHoach,"Răng số",d->viTri(d.rang),85);
        BacSiUI.actions(keHoach,"Tình trạng răng",175,d->BacSiUI.link(d.rang.getTinhTrang().isBlank()?"Chọn tình trạng":d.rang.getTinhTrang(),()->suaTinhTrang(d)));
        BacSiUI.actions(keHoach,"Tên thủ thuật",230,d->BacSiUI.link(d.dichVu==null?"Chọn thủ thuật…":d.dichVu.getTenDichVu(),()->doiThuThuat(d)));
        BacSiDialog.cot(keHoach,"Đơn giá",d->d.dichVu==null?"—":FormatUtil.tien(d.rang.getGia()),120);
        BacSiDialog.cot(keHoach,"Thành tiền",d->d.dichVu==null?"—":FormatUtil.tien(d.rang.getGia()),120);
        BacSiUI.actions(keHoach,"Tình trạng",155,d->{
            var b=BacSiUI.link(d.dichVu==null?"Chờ chỉ định":d.rang.getTrangThai()+" ▾",()->themNgay(d));
            b.setDisable(!editable()||d.dichVu==null||d.rang.getTrangThai()==DieuTriRang.TrangThai.XONG||d.rang.getTrangThai()==DieuTriRang.TrangThai.HUY);b.getStyleClass().add("status-"+d.rang.getTrangThai().name().toLowerCase());return b;
        });
        BacSiUI.actions(keHoach,"Thao tác",130,d->{
            var edit=BacSiUI.link("Sửa",()->sua(d));var remove=BacSiUI.link("Bỏ",()->bo(d));
            edit.setDisable(!editable());remove.setDisable(!editable());return new HBox(4,edit,remove);
        });
        keHoach.setPrefHeight(280);keHoach.setMinHeight(230);
        tong.getStyleClass().add("doctor-totals");tong.setWrapText(true);
        getChildren().addAll(chart,BacSiUI.heading("KẾ HOẠCH ĐIỀU TRỊ",action("Tiếp tục kế hoạch cũ",this::tiepTuc),action("+ Thêm kế hoạch điều trị",()->them(false))),keHoach,tong,
            new Separator(),BacSiUI.heading("TIẾN TRÌNH ĐIỀU TRỊ",action("+ Thêm ngày điều trị",()->themNgay(null))),tienTrinh);
    }
    private Button action(String text,Runnable run) {var b=BacSiUI.button(text,run);buttons.add(b);return b;}
    private boolean editable(){return phieu!=null&&phieu.getTrangThai()==TrangThaiPhieuKham.DANG_KHAM&&LocalDate.now().equals(phieu.getNgayKham());}
    private void check(){if(!editable())throw new IllegalStateException("Mời bệnh nhân vào khám trước khi chỉnh sửa.");}
    private javafx.stage.Window owner(){return getScene().getWindow();}
    private static String viTri(DieuTriRang r){return r.getRang().isBlank()?"Toàn hàm":r.getRang();}
    void nap(PhieuKham p) {
        phieu=p;tenBacSi.clear();soDo.setDsChon(List.of());
        for(var row:dao.Sql.read("SELECT maNhanVien,hoTen FROM NhanVien WHERE chucVu='BAC_SI'").rows())tenBacSi.put(row.get(0),row.get(1));
        for(var d:dichVu) if(d.getChiTietRang().isEmpty()) {
            var codes=d.getSoRang()==null||d.getSoRang().isBlank()?List.of(""):Arrays.asList(d.getSoRang().split(","));
            for(var code:codes){var r=new DieuTriRang(code.trim(),code.isBlank()?d.getThanhTien():d.getDonGia());r.setTrangThai(DieuTriRang.TrangThai.XONG);
                r.setTinhTrang(d.getDsGhiNhan().stream().map(GhiNhanKham::getChanDoan).filter(Objects::nonNull).distinct().collect(java.util.stream.Collectors.joining("; ")));d.getChiTietRang().put(r.getRang(),r);}
        }
        buttons.forEach(b->b.setDisable(!editable()));soDo.setDisable(!editable());hien();
    }
    private List<Dong> rows(){
        var rows=new ArrayList<Dong>();
        for(var d:dichVu)for(var r:d.getChiTietRang().values())rows.add(new Dong(d,r,null));
        for(var g:ghiNhan)if(g.getPhamVi()==GhiNhanKham.PhamVi.THEO_RANG&&dichVu.stream().noneMatch(d->d.getDsGhiNhan().contains(g)))
            for(var code:g.getDsRang()){var r=new DieuTriRang(code,BigDecimal.ZERO);r.setTinhTrang(Objects.toString(g.getChanDoan(),""));rows.add(new Dong(null,r,g));}
        return rows;
    }
    private void hien(){
        var rows=rows();keHoach.getItems().setAll(rows);
        var marks=new ArrayList<GhiNhanKham>();
        for(var d:rows){var g=new GhiNhanKham("chart-"+d.rang.getRang());g.setDsRang(d.rang.getRang().isBlank()?List.of():List.of(d.rang.getRang()));
            g.setTrangThai(switch(d.rang.getTrangThai()){case CHO->GhiNhanKham.TrangThai.CHO_THUC_HIEN;case DANG->GhiNhanKham.TrangThai.DANG_THUC_HIEN;case XONG->GhiNhanKham.TrangThai.DA_THUC_HIEN;case HUY->GhiNhanKham.TrangThai.HUY;});marks.add(g);}
        marks.sort(Comparator.comparingInt(g->switch(g.getTrangThai()){case DANG_THUC_HIEN->3;case CHO_THUC_HIEN->2;case DA_THUC_HIEN->1;default->0;}));soDo.hienThiGhiNhan(marks);
        BigDecimal all=BigDecimal.ZERO,done=BigDecimal.ZERO,inProg=BigDecimal.ZERO;
        for(var d:rows)if(d.dichVu!=null&&d.rang.getTrangThai()!=DieuTriRang.TrangThai.HUY){
            all=all.add(d.rang.getGia());
            if(d.rang.getTrangThai()==DieuTriRang.TrangThai.XONG) done=done.add(d.rang.getGia());
            else if(d.rang.getTrangThai()==DieuTriRang.TrangThai.DANG) inProg=inProg.add(d.rang.getGia());
        }
        tong.setText("Chi phí dự kiến: "+FormatUtil.tien(all)+"     Đã hoàn thành: "+FormatUtil.tien(done)
                +"     Đang điều trị (liệu trình): "+FormatUtil.tien(inProg)
                +"     Chờ thực hiện: "+FormatUtil.tien(all.subtract(done).subtract(inProg)));
        tienTrinh.getChildren().clear();var groups=new TreeMap<LocalDate,List<Buoc>>(Comparator.reverseOrder());
        for(var d:rows)for(var step:d.rang.getTienTrinh())groups.computeIfAbsent(step.ngay(),k->new ArrayList<>()).add(new Buoc(d,step));
        for(var entry:groups.entrySet()){
            var table=new TableView<Buoc>();BacSiUI.table(table,"");
            BacSiDialog.cot(table,"Răng số",b->viTri(b.dong.rang),80);
            BacSiDialog.cot(table,"Tình trạng răng",b->b.dong.rang.getTinhTrang(),160);
            BacSiDialog.cot(table,"Tên thủ thuật",b->b.dong.dichVu.getTenDichVu(),220);
            BacSiDialog.cot(table,"Ghi chú",b->b.lan.ghiChu(),210);
            BacSiDialog.cot(table,"Bác sĩ",b->tenBacSi.getOrDefault(b.lan.bacSi(),b.lan.bacSi()),160);
            BacSiDialog.cot(table,"Tình trạng",b->b.lan.trangThai().toString(),140);
            BacSiDialog.cot(table,"Đơn giá",b->FormatUtil.tien(b.dong.rang.getGia()),120);
            table.getItems().setAll(entry.getValue());table.setPrefHeight(Math.min(380,50+54*entry.getValue().size()));
            var date=BacSiUI.label("Ngày điều trị: "+FormatUtil.ngay(entry.getKey()),"doctor-date-band");
            tienTrinh.getChildren().add(new VBox(date,table));
        }
        if(groups.isEmpty())tienTrinh.getChildren().add(BacSiUI.label("Chưa có tiến trình. Chọn tình trạng trong kế hoạch hoặc thêm ngày điều trị.","doctor-empty"));
    }
    private void changed(){hien();if(!dangSoanTienTrinh)thayDoi.run();}
    static Optional<String> chonTinhTrang(javafx.stage.Window owner,String initial){
        var search=new TextField();search.setPromptText("Tìm tình trạng răng…");var grid=new TilePane(18,12);grid.setPrefColumns(2);grid.setPrefTileWidth(280);
        var selected=new LinkedHashSet<String>(Arrays.asList(Objects.toString(initial,"").split(";\\s*")));
        var extra=new TextArea(selected.stream().filter(s->!TINH_TRANG.contains(s)&&!s.isBlank()).collect(java.util.stream.Collectors.joining("; ")));extra.setPrefRowCount(2);extra.setPromptText("Tình trạng khác (nếu có)");
        Runnable filter=()->{grid.getChildren().clear();for(var value:TINH_TRANG)if(GoiTuKhoa.chuanHoa(value).contains(GoiTuKhoa.chuanHoa(search.getText()))){var c=new CheckBox(value);c.setSelected(selected.contains(value));c.setOnAction(e->{if(c.isSelected())selected.add(value);else selected.remove(value);});grid.getChildren().add(c);}};
        search.textProperty().addListener((o,a,b)->filter.run());filter.run();
        return BacSiUI.dialog(owner,"CHỌN TÌNH TRẠNG RĂNG",new VBox(16,search,grid,new Label("Thông tin bổ sung"),extra),620,"Lưu tình trạng",()->{
            var result=new LinkedHashSet<String>();TINH_TRANG.stream().filter(selected::contains).forEach(result::add);if(!extra.getText().isBlank())result.add(extra.getText().trim());
            if(result.isEmpty())throw new IllegalArgumentException("Chọn hoặc nhập tình trạng răng.");return String.join("; ",result);
        }).showAndWait();
    }
    private void chanDoanRang(){
        check();if(soDo.getDsChon().isEmpty())throw new IllegalArgumentException("Chọn răng trên sơ đồ trước.");
        var codes=List.copyOf(soDo.getDsChon());chonTinhTrang(owner(),"").ifPresent(text->{
            for(var code:codes){var existing=rows().stream().filter(d->d.dichVu==null&&d.rang.getRang().equals(code)).findFirst();
                if(existing.isPresent()){existing.get().chanDoan.setChanDoan(text);continue;}
                var g=new GhiNhanKham();g.setPhamVi(GhiNhanKham.PhamVi.THEO_RANG);g.setDsRang(List.of(code));g.setChanDoan(text);g.setTrangThai(GhiNhanKham.TrangThai.GHI_NHAN);ghiNhan.add(g);}changed();
        });
    }
    private void suaTinhTrang(Dong d){check();chonTinhTrang(owner(),d.rang.getTinhTrang()).ifPresent(text->{if(d.chanDoan!=null)d.chanDoan.setChanDoan(text);else d.rang.setTinhTrang(text);changed();});}
    private Optional<List<DichVu>> chonThuThuat(javafx.stage.Window owner,boolean single){
        var search=new TextField();search.setPromptText("Nhập tên hoặc mã thủ thuật để tìm kiếm");var group=new ListView<String>();group.getItems().add("Tất cả");group.getItems().addAll(KhamBenh_BUS.nhomDichVu(App.session));group.getSelectionModel().selectFirst();group.setPrefWidth(215);
        var table=new TableView<DichVu>();BacSiUI.table(table,"Không có thủ thuật phù hợp");var chosen=new LinkedHashMap<String,DichVu>();
        BacSiUI.actions(table,"Chọn",65,d->{var c=new CheckBox();c.setSelected(chosen.containsKey(d.getMaDichVu()));c.setOnAction(e->{if(c.isSelected()){if(single)chosen.clear();chosen.put(d.getMaDichVu(),d);}else chosen.remove(d.getMaDichVu());table.refresh();});return c;});
        BacSiDialog.cot(table,"Tên thủ thuật",DichVu::getTenDichVu,360);BacSiDialog.cot(table,"Đơn giá",d->FormatUtil.tien(d.getDonGiaNiemYet()),140);BacSiDialog.cot(table,"Phạm vi",d->switch(d.getPhamViApDung()){case THEO_RANG->"Theo răng";case TOAN_CANH->"Toàn hàm";case LINH_HOAT->"Tùy thủ thuật";},150);
        var all=bus.DichVu_BUS.danhSachDichVuDangPhucVu(App.session);
        Runnable filter=()->{var g=group.getSelectionModel().getSelectedItem();table.getItems().setAll(all.stream().filter(d->("Tất cả".equals(g)||Objects.equals(g,d.getNhomDichVu()))&&GoiTuKhoa.chuanHoa(d.getMaDichVu()+" "+d.getTenDichVu()).contains(GoiTuKhoa.chuanHoa(search.getText()))).toList());};
        search.textProperty().addListener((o,a,b)->filter.run());group.getSelectionModel().selectedItemProperty().addListener((o,a,b)->filter.run());filter.run();
        var quick=new FlowPane(6,6);for(var term:List.of("Khám","Trám","Tủy","Vôi","Bóng","Niềng","Implant"))quick.getChildren().add(BacSiUI.link(term,()->{group.getSelectionModel().selectFirst();search.setText(term);}));
        var groups=new VBox(8,BacSiUI.label("NHÓM THỦ THUẬT","doctor-section"),group);groups.setMinWidth(180);groups.setPrefWidth(220);groups.setMaxWidth(250);
        var split=new SplitPane(groups,table);split.setDividerPositions(.22);split.setPrefHeight(420);VBox.setVgrow(group,Priority.ALWAYS);
        return BacSiUI.dialog(owner,"CHỌN THỦ THUẬT ĐIỀU TRỊ",new VBox(12,search,quick,split),1020,"Chọn thủ thuật",()->{if(chosen.isEmpty())throw new IllegalArgumentException("Tích chọn ít nhất một thủ thuật.");return List.copyOf(chosen.values());}).showAndWait();
    }
    private void them(boolean toothFirst){check();if(toothFirst){chanDoanRang();return;}chonThuThuat(owner(),false).ifPresent(ds->keHoachMoi(ds,null));}
    private void doiThuThuat(Dong d){check();if(d.dichVu!=null&&!d.rang.getTienTrinh().isEmpty())throw new IllegalArgumentException("Thủ thuật đã có tiến trình. Thêm thủ thuật mới nếu cần.");chonThuThuat(owner(),d.dichVu!=null).ifPresent(ds->keHoachMoi(ds,d));}
    private void keHoachMoi(List<DichVu> services,Dong origin){
        var drafts=FXCollections.<Nhap>observableArrayList();
        for(var dv:services)drafts.add(new Nhap(dv,origin==null||dv.getPhamViApDung()==DichVu.PhamViApDung.TOAN_CANH?"":origin.rang.getRang(),origin==null?"":origin.rang.getTinhTrang(),origin!=null&&origin.dichVu!=null&&origin.dichVu.getMaDichVu().equals(dv.getMaDichVu())?origin.rang.getGia():KhamBenh_BUS.donGiaTrongLuot(phieu,dv)));
        var table=new TableView<Nhap>(drafts);BacSiUI.table(table,"Thêm thủ thuật vào kế hoạch");
        BacSiUI.actions(table,"Răng số",125,n->{var b=BacSiUI.link(n.dv.getPhamViApDung()==DichVu.PhamViApDung.TOAN_CANH?"Toàn hàm":n.rang.isBlank()?"Chọn răng":n.rang,()->{
            var price=gia(n.gia);
            var chart=new SoDoRang();chart.setDsChon(n.rang.isBlank()?List.of():List.of(n.rang));
            BacSiUI.dialog(table.getScene().getWindow(),"CHỌN RĂNG",chart,760,"Chọn răng",()->{if(chart.getDsChon().isEmpty()&&n.dv.getPhamViApDung()==DichVu.PhamViApDung.THEO_RANG)throw new IllegalArgumentException("Chọn ít nhất một răng.");return chart.getDsChon().isEmpty()?List.of(""):List.copyOf(chart.getDsChon());}).showAndWait().ifPresent(codes->{int idx=drafts.indexOf(n);drafts.remove(n);for(String code:codes)drafts.add(idx++,new Nhap(n.dv,code,n.tinhTrang,price));});
        });b.setDisable(n.dv.getPhamViApDung()==DichVu.PhamViApDung.TOAN_CANH);return b;});
        BacSiUI.actions(table,"Tình trạng răng",210,n->BacSiUI.link(n.tinhTrang.isBlank()?"Chọn tình trạng":n.tinhTrang,()->chonTinhTrang(table.getScene().getWindow(),n.tinhTrang).ifPresent(t->{n.tinhTrang=t;table.refresh();})));
        BacSiDialog.cot(table,"Tên thủ thuật",n->n.dv.getTenDichVu(),270);
        BacSiUI.actions(table,"Đơn giá từng răng",160,n->{var f=new TextField(n.gia);f.setPromptText("Đơn giá");f.textProperty().addListener((o,a,b)->n.gia=b);return f;});
        BacSiUI.actions(table,"Thao tác",80,n->BacSiUI.link("Bỏ",()->drafts.remove(n)));table.setPrefHeight(320);
        var add=BacSiUI.button("+ Thêm thủ thuật",()->chonThuThuat(table.getScene().getWindow(),false).ifPresent(ds->{for(var dv:ds)drafts.add(new Nhap(dv,"","",KhamBenh_BUS.donGiaTrongLuot(phieu,dv)));}));
        BacSiUI.dialog(owner(),"THÊM KẾ HOẠCH ĐIỀU TRỊ",new VBox(14,BacSiUI.heading("THỦ THUẬT THỰC HIỆN",add),table,BacSiUI.label("Mỗi dòng là một răng và một thủ thuật. Nhập đơn giá riêng trên từng dòng.","doctor-help")),1040,"Lưu kế hoạch",()->{
            if(drafts.isEmpty())throw new IllegalArgumentException("Thêm ít nhất một thủ thuật.");var seen=new HashSet<String>();var prices=new ArrayList<BigDecimal>();
            for(var n:drafts){boolean tooth=n.dv.getPhamViApDung()==DichVu.PhamViApDung.THEO_RANG;if((tooth||!n.rang.isBlank())&&!KhamBenh_BUS.laRangHopLe(n.rang))throw new IllegalArgumentException("Chọn răng cho "+n.dv.getTenDichVu());
                var key=n.dv.getMaDichVu()+":"+n.rang;if(!seen.add(key))throw new IllegalArgumentException("Răng và thủ thuật bị trùng trong kế hoạch.");
                for(var d:dichVu)if(d.getMaDichVu().equals(n.dv.getMaDichVu())&&d.getChiTietRang().containsKey(n.rang)&&!(origin!=null&&d==origin.dichVu&&n.rang.equals(origin.rang.getRang())))throw new IllegalArgumentException("Đã có thủ thuật này cho răng "+n.rang);
                prices.add(gia(n.gia));}
            boolean keepOrigin=origin!=null&&origin.dichVu!=null&&drafts.stream().anyMatch(n->n.dv.getMaDichVu().equals(origin.dichVu.getMaDichVu())&&n.rang.equals(origin.rang.getRang()));
            if(origin!=null&&origin.dichVu!=null&&!keepOrigin)removeLine(origin);
            for(int i=0;i<drafts.size();i++){var n=drafts.get(i);var service=dichVu.stream().filter(d->d.getMaDichVu().equals(n.dv.getMaDichVu())).findFirst().orElse(null);
                if(service==null){service=new ChiDinhDichVu(phieu.getMaPhieuKham(),n.dv.getMaDichVu());service.setDichVu(n.dv);service.setDonGia(KhamBenh_BUS.donGiaTrongLuot(phieu,n.dv));service.setDonViTinh(n.dv.getDonViTinh());dichVu.add(service);}
                boolean same=origin!=null&&origin.dichVu!=null&&origin.dichVu.getMaDichVu().equals(n.dv.getMaDichVu())&&origin.rang.getRang().equals(n.rang);
                var tooth=same?origin.rang.saoChep():new DieuTriRang(n.rang,prices.get(i));tooth.setGia(prices.get(i));tooth.setTinhTrang(n.tinhTrang);service.getChiTietRang().put(n.rang,tooth);sync(service);
                if(origin!=null&&origin.chanDoan!=null&&n.dv.getPhamViApDung()!=DichVu.PhamViApDung.TOAN_CANH&&origin.chanDoan.getDsRang().contains(n.rang)){var links=new ArrayList<>(service.getDsGhiNhan());if(!links.contains(origin.chanDoan))links.add(origin.chanDoan);service.setDsGhiNhan(links);}
            }changed();return Boolean.TRUE;
        }).showAndWait();
    }
    private static BigDecimal gia(String text){try{var v=new BigDecimal(text.trim());if(v.signum()<0||v.scale()>2||v.precision()>18)throw new NumberFormatException();return v;}catch(NumberFormatException e){throw new IllegalArgumentException("Đơn giá phải là số không âm, tối đa hai chữ số thập phân.");}}
    private static void sync(ChiDinhDichVu d){d.setSoRang(String.join(",",d.getChiTietRang().keySet()));d.setSoLuong(d.getChiTietRang().size());}
    private void removeLine(Dong d){d.dichVu.getChiTietRang().remove(d.rang.getRang());if(d.dichVu.getChiTietRang().isEmpty())dichVu.remove(d.dichVu);else sync(d.dichVu);}
    private void bo(Dong d){check();if(!d.rang.getTienTrinh().isEmpty())throw new IllegalArgumentException("Dòng đã có tiến trình. Chọn trạng thái Đã hủy để ghi lại thay đổi.");if(!AlertUtil.xacNhan("Bỏ mục chưa thực hiện này khỏi kế hoạch?"))return;if(d.dichVu==null)ghiNhan.remove(d.chanDoan);else removeLine(d);changed();}
    private void sua(Dong d){check();if(d.dichVu==null){suaTinhTrang(d);return;}var price=new TextField(d.rang.getGia().toPlainString());var condition=new TextArea(d.rang.getTinhTrang());condition.setPrefRowCount(2);
        BacSiUI.dialog(owner(),"CẬP NHẬT · "+d.dichVu.getTenDichVu()+" · "+viTri(d.rang),new VBox(10,new Label("Đơn giá"),price,new Label("Tình trạng răng"),condition,BacSiUI.link("Chọn tình trạng có sẵn",()->chonTinhTrang(owner(),condition.getText()).ifPresent(condition::setText))),650,"Lưu thay đổi",()->{var value=gia(price.getText());d.rang.setGia(value);d.rang.setTinhTrang(condition.getText());changed();return Boolean.TRUE;}).showAndWait();}
    private void tiepTuc(){check();var pending=KhamBenh_BUS.keHoachConLai(App.session,phieu.getMaPhieuKham());if(pending.isEmpty())throw new IllegalArgumentException("Không có kế hoạch chưa hoàn thành ở lượt trước.");for(var d:pending){var current=dichVu.stream().filter(x->x.getMaDichVu().equals(d.getMaDichVu())).findFirst().orElse(null);if(current==null)dichVu.add(d);else{d.getChiTietRang().forEach(current.getChiTietRang()::putIfAbsent);sync(current);}}changed();}
    private void themNgay(){themNgay(keHoach.getSelectionModel().getSelectedItem());}
    private void themNgay(Dong preset){
        check();var date=new DatePicker(LocalDate.now());BacSiDialog.dinhDangNgay(date);
        var doctor=BangNghiepVu.choices(dao.Sql.read("SELECT n.maNhanVien,n.hoTen FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.chucVu='BAC_SI' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG' ORDER BY n.hoTen"));doctor.getItems().stream().filter(n->n.ma().equals(App.session.getMaNhanVien())).findFirst().ifPresent(doctor::setValue);
        var status=new ComboBox<DieuTriRang.TrangThai>(FXCollections.observableArrayList(DieuTriRang.TrangThai.values()));status.setValue(DieuTriRang.TrangThai.XONG);
        var note=new TextArea();note.setWrapText(true);note.setPrefRowCount(2);note.setPromptText("Ghi chú (không bắt buộc)");var selected=new LinkedHashSet<Dong>();
        var table=new TableView<Dong>();BacSiUI.table(table,"Thêm thủ thuật nếu phát sinh ngoài kế hoạch");
        BacSiUI.actions(table,"Chọn",65,d->{var c=new CheckBox();c.setSelected(selected.contains(d));c.setOnAction(e->{if(c.isSelected())selected.add(d);else selected.remove(d);});return c;});
        BacSiDialog.cot(table,"Răng số",d->viTri(d.rang),85);BacSiDialog.cot(table,"Tình trạng răng",d->d.rang.getTinhTrang(),170);BacSiDialog.cot(table,"Tên thủ thuật",d->d.dichVu.getTenDichVu(),260);BacSiDialog.cot(table,"Đơn giá",d->FormatUtil.tien(d.rang.getGia()),140);table.setPrefHeight(260);
        Runnable load=()->{table.getItems().setAll(rows().stream().filter(d->d.dichVu!=null&&d.rang.getTrangThai()!=DieuTriRang.TrangThai.XONG&&d.rang.getTrangThai()!=DieuTriRang.TrangThai.HUY).toList());selected.clear();if(preset!=null)table.getItems().stream().filter(d->d.rang==preset.rang).findFirst().ifPresent(selected::add);table.refresh();};load.run();
        var more=BacSiUI.button("+ Thêm thủ thuật",()->{them(false);load.run();});
        var original=List.copyOf(dichVu);var toothMaps=new IdentityHashMap<ChiDinhDichVu,Map<String,DieuTriRang>>();
        original.forEach(d->toothMaps.put(d,new LinkedHashMap<>(d.getChiTietRang())));dangSoanTienTrinh=true;
        Optional<Boolean> accepted=Optional.empty();
        try { accepted=BacSiUI.dialog(owner(),"THÊM NGÀY ĐIỀU TRỊ",new VBox(14,new HBox(10,new Label("Ngày điều trị"),date,new Label("Bác sĩ thực hiện"),doctor),BacSiUI.heading("THỦ THUẬT THỰC HIỆN",more),table,new HBox(12,new Label("Tình trạng"),status),note),1020,"Lưu tiến trình",()->{
            var day=BangNghiepVu.date(date);if(day.isAfter(LocalDate.now())||day.isBefore(phieu.getNgayKham()))throw new IllegalArgumentException("Ngày điều trị phải từ ngày khám đến hôm nay. Dùng Đặt lịch tái khám cho ngày tương lai.");
            if(selected.isEmpty())throw new IllegalArgumentException("Tích chọn thủ thuật đã thực hiện.");String bs=BangNghiepVu.ma(doctor);var state=Objects.requireNonNull(status.getValue(),"Chọn trạng thái điều trị.");
            for(var d:selected)if(d.rang.getTienTrinh().stream().anyMatch(t->t.ngay().isAfter(day)))throw new IllegalArgumentException("Không thêm tiến trình trước mốc đã ghi nhận.");
            for(var d:selected){d.rang.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(),day,bs,App.session.getMaNhanVien(),note.getText(),state));d.rang.setTrangThai(state);}changed();return Boolean.TRUE;
        }).showAndWait();
        } finally {dangSoanTienTrinh=false;}
        if(accepted.isEmpty()){dichVu.setAll(original);original.forEach(d->{d.getChiTietRang().clear();d.getChiTietRang().putAll(toothMaps.get(d));sync(d);});hien();}
        else changed();
    }
}
