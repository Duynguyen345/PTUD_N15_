package gui;

import bus.KhamBenh_BUS;
import bus.LieuTrinh_BUS;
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

/** Cho bác sĩ lập thủ thuật theo răng và ghi tiến trình qua từng buổi điều trị. */
final class DieuTriView extends VBox {
    /**
     * Một dòng thủ thuật trên răng trong bảng điều trị.
     * @param dichVu dịch vụ
     * @param rang mã răng hoặc vị trí điều trị
     * @param chanDoan chẩn đoán
     */
    private record Dong(ChiDinhDichVu dichVu, DieuTriRang rang, GhiNhanKham chanDoan) {}
    /**
     * Gắn một dòng điều trị với lần cập nhật tiến trình.
     * @param dong dòng
     * @param lan lần
     */
    private record Buoc(Dong dong, DieuTriRang.TienTrinh lan) {}
    /** Giữ dữ liệu nhập tạm khi bác sĩ soạn tiến trình điều trị. */
    private static final class Nhap {
        /** Dịch vụ. */
        DichVu dv; 
            /** Răng và tình trạng. */
            String rang, tinhTrang; 
            /** Đơn giá điều trị tại vị trí đã chọn. */
            BigDecimal gia;
        /**
         * Lưu dịch vụ, vị trí răng, tình trạng và giá vừa nhập.
         * @param dv dịch vụ
         * @param rang mã răng hoặc vị trí điều trị
         * @param tinhTrang tình trạng
         * @param gia giá
         */
        Nhap(DichVu dv,String rang,String tinhTrang,BigDecimal gia) {this.dv=dv;this.rang=rang;this.tinhTrang=tinhTrang;this.gia=gia;}
    }
    /** Tình trạng. */
    static final List<String> TINH_TRANG=List.of("Sâu răng","Viêm tủy","Viêm nướu","Vôi răng","Mòn cổ răng","Mẻ răng","Răng lung lay","Mất răng","Miếng trám hỏng","Răng khấp khểnh","Kiểm tra định kỳ");
    /** Thông tin dịch vụ liên quan đến nghiệp vụ. */
    private final ObservableList<ChiDinhDichVu> dichVu;
    /** Ghi nhận. */
    private final List<GhiNhanKham> ghiNhan;
    /** Thay đổi. */
    private final Runnable thayDoi;
    /** Sơ đồ dùng để chọn răng điều trị. */
    private final SoDoRang soDo=new SoDoRang();
    /** Bảng kế hoạch. */
    private final TableView<Dong> keHoach=new TableView<>();
    /** Khung tiến trình. */
    private final VBox tienTrinh=new VBox(10);
    /** Khung tổng. */
    private final FlowPane tong=new FlowPane(10,8);
    /** Các nút. */
    private final List<Button> buttons=new ArrayList<>();
    /** Tên bác sĩ. */
    private final Map<String,String> tenBacSi=new LinkedHashMap<>();
    /** Các buổi mẫu được lưu theo mã dịch vụ. */
    private final Map<String,List<LieuTrinh_BUS.Buoi>> mau = new HashMap<>();
    /**
     * Tra các buổi mẫu của dịch vụ liệu trình đã chọn.
     * @param ma mã định danh cần xử lý
     * @return danh sách buổi
     */
    private List<LieuTrinh_BUS.Buoi> lich(String ma) {
        return mau.computeIfAbsent(ma,LieuTrinh_BUS::cacBuoi);
    }
    /**
     * Kiểm tra liệu trình còn cần hẹn thêm buổi.
     * @return true nếu còn buổi điều trị cần hẹn
     */
    boolean canHenBuoiSau() {
        return rows().stream().anyMatch(d -> d.rang.getBuoiLieuTrinh()>0 && d.rang.getTrangThai()==DieuTriRang.TrangThai.DANG);
    }
    /** Chọn liệu trình. */
    private void chonLieuTrinh() {
        check();
        var codes=LieuTrinh_BUS.maCoMau();
        var templates=bus.DichVu_BUS.danhSachDichVuDangPhucVu(App.session).stream()
                .filter(d->codes.contains(d.getMaDichVu())).toList();
        var select=new ComboBox<DichVu>(FXCollections.observableArrayList(templates));
        select.setConverter(new javafx.util.StringConverter<>() {
            /**
             * Tạo chuỗi hiển thị cho dịch vụ.
             * @param d dịch vụ
             * @return chuỗi biểu diễn dùng để hiển thị
             */
            public String toString(DichVu d){return d==null?"":d.getTenDichVu();}
            /**
             * Chuyển văn bản hiển thị về giá trị của bộ chọn.
             * @param text nội dung văn bản
             * @return dịch vụ
             */
            public DichVu fromString(String text){return null;}
        });
        select.setPromptText("Chọn liệu trình");
        select.setMaxWidth(Double.MAX_VALUE);
        var details = new VBox(8);
        select.valueProperty().addListener((obs,old,d) -> {
            details.getChildren().clear();
            if (d == null) return;
            for (var buoi : lich(d.getMaDichVu())) {
                var name = BacSiUI.label(buoi.noiDung(),"course-step-name");
                name.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(name,Priority.ALWAYS);
                var price = new Label(FormatUtil.tien(buoi.chiPhi(d.getDonGiaNiemYet())));
                price.setMinWidth(Region.USE_PREF_SIZE);
                var row = new HBox(12,new Label("Buổi "+buoi.so()),name,price);
                row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                row.getStyleClass().add("course-step");
                details.getChildren().add(row);
            }
            details.getChildren().addAll(chiPhi("Tổng gói",d.getDonGiaNiemYet(),"estimate"),
                    BacSiUI.label("Lập hóa đơn gói một lần khi bắt đầu điều trị.","doctor-help"));
        });
        select.getSelectionModel().selectFirst();
        BacSiUI.dialog(owner(),"Chọn liệu trình",new VBox(12,select,details),610,"Thêm vào kế hoạch",()->{
            if(select.getValue()==null)throw new IllegalArgumentException("Chọn liệu trình.");
            return select.getValue();
        }).showAndWait().ifPresent(d->keHoachMoi(List.of(d),null,true));
    }
    /** Nút tiếp kế hoạch. */
    private final Button tiepKeHoach;
    /**
     * Khóa nhận diện vị trí điều trị ở lượt khám trước.
     * @param dichVu mã dịch vụ
     * @param rang mã răng hoặc vị trí điều trị
     */
    private record ViTriCu(String dichVu,String rang) {}
    /** Vị trí cũ. */
    private final Set<ViTriCu> viTriCu = new HashSet<>();
    /**
     * Cập nhật kế hoạch cũ.
     * @param ds danh sách chỉ định dịch vụ
     */
    private void capNhatKeHoachCu(List<ChiDinhDichVu> ds) {
        viTriCu.clear();
        for (var old : ds)
            for (var tooth : old.getChiTietRang().keySet()) viTriCu.add(new ViTriCu(old.getMaDichVu(),tooth));
    }
    /** kế hoạch từ lượt trước. */
    private final Set<String> keHoachTuLuotTruoc = new HashSet<>();
    /** Phiếu. */
    private PhieuKham phieu;
    /** Đánh dấu tiến trình đang soạn để tránh báo thay đổi giữa chừng. */
    private boolean dangSoanTienTrinh;
    /**
     * Khởi tạo điều trị và gắn các điều khiển.
     * @param ds observable danh sách
     * @param changed thao tác báo dữ liệu đã thay đổi
     */
    DieuTriView(ObservableList<ChiDinhDichVu> ds,Runnable changed) {this(ds,new ArrayList<>(),changed);}
    /**
     * Khởi tạo điều trị và gắn các điều khiển.
     * @param ds observable danh sách
     * @param ghiNhan ghi nhận
     * @param changed thao tác báo dữ liệu đã thay đổi
     */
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
        BacSiUI.actions(keHoach,"Răng số",92,d->{
            if (d.dichVu==null) return editLink(viTri(d.rang)+" ▾",()->doiRangGhiNhan(d));
            if(d.dichVu.getDichVu().getPhamViApDung()==DichVu.PhamViApDung.TOAN_CANH
                    || !editable() || keHoachTuLuotTruoc.contains(d.rang.getMaKeHoach())) return new Label(viTri(d.rang));
            return BacSiUI.link((d.rang.getRang().isBlank()?"Chọn răng":viTri(d.rang))+" ▾",()->keHoachMoi(List.of(d.dichVu.getDichVu()),d,d.rang.getBuoiLieuTrinh()>0));
        });
        BacSiUI.actions(keHoach,"Tình trạng răng",175,d->editLink(d.rang.getTinhTrang().isBlank()?"Chọn tình trạng":d.rang.getTinhTrang(),()->suaTinhTrang(d)));
        BacSiUI.actions(keHoach,"Tên thủ thuật",230,d->{
            String title=d.dichVu==null?"Chọn thủ thuật…":tenBuoc(d);
            if (!editable() || d.rang.getBuoiLieuTrinh()>0 || keHoachTuLuotTruoc.contains(d.rang.getMaKeHoach()))
                return BacSiUI.label(title,"procedure-name");
            return editLink(title,()->doiThuThuat(d));
        });
        BacSiDialog.cot(keHoach,"Đơn giá",d->d.dichVu==null?"—":FormatUtil.tien(d.rang.getGia()),120);
        BacSiDialog.cot(keHoach,"Thành tiền",d->d.dichVu==null?"—":FormatUtil.tien(d.rang.getGia()),120);
        BacSiUI.actions(keHoach,"Trạng thái",155,d->{
            var b=BacSiUI.link(d.dichVu==null?"Chờ chỉ định":d.rang.getTrangThai()+" ▾",()->themNgay(d));
            b.setDisable(!editable()||d.dichVu==null||d.rang.getTrangThai()==DieuTriRang.TrangThai.HUY);b.getStyleClass().add("status-"+d.rang.getTrangThai().name().toLowerCase());return b;
        });
        BacSiUI.actions(keHoach,"Thao tác",130,d->{
            var remove=BacSiUI.link("Bỏ",()->bo(d));
            remove.getStyleClass().add("doctor-remove");remove.setDisable(!editable() || !d.rang.getTienTrinh().isEmpty());return remove;
        });
        keHoach.setPrefHeight(280);keHoach.setMinHeight(230);
        tong.setMaxWidth(Double.MAX_VALUE);
        tiepKeHoach = secondaryAction("Tiếp tục kế hoạch cũ",this::tiepTuc);
        getChildren().addAll(chart,BacSiUI.heading("KẾ HOẠCH ĐIỀU TRỊ",secondaryAction("Chọn liệu trình",this::chonLieuTrinh),tiepKeHoach,action("+ Thêm kế hoạch điều trị",()->them(false))),keHoach,tong,
            new Separator(),BacSiUI.heading("TIẾN TRÌNH ĐIỀU TRỊ"),tienTrinh);
    }
    /**
     * Gắn nút thao tác với công việc cần thực hiện.
     * @param text nội dung văn bản
     * @param run thao tác cần chạy
     * @return nút thao tác
     */
    private Button action(String text,Runnable run) {var b=BacSiUI.button(text,run);buttons.add(b);return b;}
    /**
     * Tạo nút phụ trên màn hình điều trị.
     * @param text nội dung văn bản
     * @param run thao tác cần chạy
     * @return nút thao tác
     */
    private Button secondaryAction(String text,Runnable run) {
        var b=action(text,run);
        b.getStyleClass().remove("doctor-primary");
        return b;
    }
    /**
     * Tạo nút sửa dạng liên kết tại dòng điều trị.
     * @param text nội dung văn bản
     * @param run thao tác cần chạy
     * @return nút thao tác
     */
    private Button editLink(String text,Runnable run) {
        var b=BacSiUI.link(text,run);
        b.setDisable(!editable());
        return b;
    }
    /**
     * Tạo nhãn hiển thị chi phí của dòng điều trị.
     * @param title tiêu đề hiển thị
     * @param value giá trị cần xử lý
     * @param role chức danh hiển thị
     * @return nhãn hiển thị
     */
    private static Label chiPhi(String title,BigDecimal value,String role) {
        var l=new Label(title+"   "+FormatUtil.tien(value));
        l.getStyleClass().addAll("cost-chip","cost-"+role);
        return l;
    }
    /**
     * Kiểm tra phiếu đang khám có còn cho phép chỉnh sửa hôm nay.
     * @return true nếu được phép chỉnh sửa phiếu
     */
    private boolean editable(){return phieu!=null&&phieu.getTrangThai()==TrangThaiPhieuKham.DANG_KHAM&&LocalDate.now().equals(phieu.getNgayKham());}
    /** Chặn sửa khi chưa tiếp nhận bệnh nhân vào khám. */
    private void check(){if(!editable())throw new IllegalStateException("Mời bệnh nhân vào khám trước khi chỉnh sửa.");}
    /**
     * Xác định cửa sổ chủ của màn hình đang mở.
     * @return cửa sổ chủ
     */
    private javafx.stage.Window owner(){return getScene().getWindow();}
    /**
     * Lấy tên vị trí răng để hiển thị trên dòng điều trị.
     * @param r điều trị theo răng
     * @return nhãn vị trí răng hoặc dấu gạch nếu để trống
     */
    private static String viTri(DieuTriRang r){return r.getRang().isBlank()?"—":r.getRang();}
    /**
     * Nạp ghi nhận khám và chỉ định của phiếu để dựng bảng điều trị.
     * @param p phiếu khám
     */
    void nap(PhieuKham p) {
        phieu=p;tenBacSi.clear();soDo.setDsChon(List.of());
        for(var row:dao.Sql.read("SELECT maNhanVien,hoTen FROM NhanVien WHERE chucVu='BAC_SI'").rows())tenBacSi.put(row.get(0),row.get(1));
        for(var d:dichVu) if(d.getChiTietRang().isEmpty()) {
            var codes=d.getSoRang()==null||d.getSoRang().isBlank()?List.of(""):Arrays.asList(d.getSoRang().split(","));
            for(var code:codes){var r=new DieuTriRang(code.trim(),code.isBlank()?d.getThanhTien():d.getDonGia());r.setTrangThai(DieuTriRang.TrangThai.XONG);
                r.setTinhTrang(d.getDsGhiNhan().stream().map(GhiNhanKham::getChanDoan).filter(Objects::nonNull).distinct().collect(java.util.stream.Collectors.joining("; ")));d.getChiTietRang().put(r.getRang(),r);}
        }
        keHoachTuLuotTruoc.clear();
        if (editable()) {
            for (var row : dao.Sql.read("""
                    SELECT DISTINCT cur.maKeHoach FROM ChiTietDieuTriRang cur
                    WHERE cur.maPhieuKham=? AND EXISTS(SELECT 1 FROM ChiTietDieuTriRang old
                        WHERE old.maKeHoach=cur.maKeHoach AND old.maPhieuKham<>cur.maPhieuKham)
                    """,p.getMaPhieuKham()).rows()) keHoachTuLuotTruoc.add(row.getFirst());
        }
        capNhatKeHoachCu(editable() ? KhamBenh_BUS.keHoachConLai(App.session,p.getMaPhieuKham()) : List.of());
        buttons.forEach(b->b.setDisable(!editable()));soDo.setDisable(!editable());hien();
    }
    /**
     * Ghép chỉ định, răng và chẩn đoán thành các dòng hiển thị.
     * @return danh sách dòng
     */
    private List<Dong> rows(){
        var rows=new ArrayList<Dong>();
        for(var d:dichVu)for(var r:d.getChiTietRang().values())rows.add(new Dong(d,r,null));
        for (var g : ghiNhan) {
            if (g.getPhamVi()!=GhiNhanKham.PhamVi.THEO_RANG) continue;
            for (String code : g.getDsRang()) {
                boolean linked = dichVu.stream().anyMatch(d -> d.getDsGhiNhan().contains(g) && d.getChiTietRang().containsKey(code));
                if (linked) continue;
                var tooth = new DieuTriRang(code,BigDecimal.ZERO);
                tooth.setTinhTrang(Objects.toString(g.getChanDoan(),""));
                rows.add(new Dong(null,tooth,g));
            }
        }
        return rows;
    }
    /** Dựng lại danh sách điều trị từ các dòng hiện có. */
    private void hien(){
        var rows=rows();keHoach.getItems().setAll(rows);
        var remaining = new HashSet<>(viTriCu);
        for (var row : rows)
            if (row.dichVu != null) remaining.remove(new ViTriCu(row.dichVu.getMaDichVu(),row.rang.getRang()));
        tiepKeHoach.setDisable(!editable() || remaining.isEmpty());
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
        tong.getChildren().setAll(chiPhi("Chi phí dự kiến",all,"estimate"),
                chiPhi("Đã hoàn thành",done,"done"),chiPhi("Đang điều trị",inProg,"active"),
                chiPhi("Chờ thực hiện",all.subtract(done).subtract(inProg),"pending"));
        tienTrinh.getChildren().clear();
        var groups = new TreeMap<LocalDate,List<Buoc>>(Comparator.nullsLast(Comparator.reverseOrder()));
        for (var d : rows) {
            if (d.dichVu == null || d.rang.getTrangThai() != DieuTriRang.TrangThai.XONG) continue;
            var last = d.rang.getTienTrinh().reversed().stream()
                    .filter(step -> step.trangThai() == DieuTriRang.TrangThai.XONG).findFirst().orElse(null);
            groups.computeIfAbsent(last == null ? null : last.ngay(), k -> new ArrayList<>()).add(new Buoc(d,last));
        }
        for(var entry:groups.entrySet()){
            var table=new TableView<Buoc>();BacSiUI.table(table,"");
            BacSiDialog.cot(table,"Răng số",b->viTri(b.dong.rang),80);
            BacSiDialog.cot(table,"Tình trạng răng",b->b.dong.rang.getTinhTrang(),160);
            BacSiDialog.cot(table,"Tên thủ thuật",b->tenBuoc(b.dong),220);
            BacSiDialog.cot(table,"Ghi chú",b->b.lan == null ? "" : b.lan.ghiChu(),210);
            BacSiDialog.cot(table,"Bác sĩ",b->b.lan == null ? "—" : tenBacSi.getOrDefault(b.lan.bacSi(),b.lan.bacSi()),160);
            BacSiDialog.cot(table,"Trạng thái",b->b.dong.rang.getTrangThai().toString(),140);
            BacSiDialog.cot(table,"Đơn giá",b->FormatUtil.tien(b.dong.rang.getGia()),120);
            table.getItems().setAll(entry.getValue());table.setPrefHeight(Math.min(380,50+54*entry.getValue().size()));
            var date=BacSiUI.label(entry.getKey() == null ? "Chưa ghi nhận ngày hoàn thành" : "Ngày hoàn thành: "+FormatUtil.ngay(entry.getKey()),"doctor-date-band");
            tienTrinh.getChildren().add(new VBox(date,table));
        }
        if(groups.isEmpty())tienTrinh.getChildren().add(BacSiUI.label("Chưa có thủ thuật hoàn thành.","doctor-empty"));
    }
    /** Làm mới các dòng điều trị và báo có thay đổi cần lưu. */
    private void changed(){hien();if(!dangSoanTienTrinh)thayDoi.run();}
    /**
     * Chọn mô tả tình trạng lâm sàng của răng.
     * @param owner cửa sổ chủ của hộp thoại
     * @param initial giá trị ban đầu
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    static Optional<String> chonTinhTrang(javafx.stage.Window owner,String initial){
        var search=new TextField();search.setPromptText("Tìm tình trạng răng…");var grid=new TilePane(18,12);grid.setPrefColumns(2);grid.setTileAlignment(javafx.geometry.Pos.CENTER_LEFT);grid.prefTileWidthProperty().bind(grid.widthProperty().subtract(grid.getHgap()+2).divide(2));
        var selected=new LinkedHashSet<String>(Arrays.asList(Objects.toString(initial,"").split(";\\s*")));
        var extra=new TextArea(selected.stream().filter(s->!TINH_TRANG.contains(s)&&!s.isBlank()).collect(java.util.stream.Collectors.joining("; ")));extra.setWrapText(true);extra.setPrefRowCount(2);extra.setPromptText("Tình trạng khác (nếu có)");
        Runnable filter=()->{grid.getChildren().clear();for(var value:TINH_TRANG)if(GoiTuKhoa.chuanHoa(value).contains(GoiTuKhoa.chuanHoa(search.getText()))){var c=new CheckBox(value);c.setSelected(selected.contains(value));c.setOnAction(e->{if(c.isSelected())selected.add(value);else selected.remove(value);});grid.getChildren().add(c);}};
        search.textProperty().addListener((o,a,b)->filter.run());filter.run();
        return BacSiUI.dialog(owner,"CHỌN TÌNH TRẠNG RĂNG",new VBox(16,search,grid,new Label("Thông tin bổ sung"),extra),620,"Lưu tình trạng",()->{
            var result=new LinkedHashSet<String>();TINH_TRANG.stream().filter(selected::contains).forEach(result::add);if(!extra.getText().isBlank())result.add(extra.getText().trim());
            if(result.isEmpty())throw new IllegalArgumentException("Chọn hoặc nhập tình trạng răng.");return String.join("; ",result);
        }).showAndWait();
    }
    /** Mở biểu mẫu ghi chẩn đoán cho răng đã chọn. */
    private void chanDoanRang(){
        check();if(soDo.getDsChon().isEmpty())throw new IllegalArgumentException("Chọn răng trên sơ đồ trước.");
        var codes=List.copyOf(soDo.getDsChon());chonTinhTrang(owner(),"").ifPresent(text->{
            for(var code:codes){var existing=rows().stream().filter(d->d.dichVu==null&&d.rang.getRang().equals(code)).findFirst();
                if(existing.isPresent()){existing.get().chanDoan.setChanDoan(text);continue;}
                var g=new GhiNhanKham();g.setPhamVi(GhiNhanKham.PhamVi.THEO_RANG);g.setDsRang(List.of(code));g.setChanDoan(text);g.setTrangThai(GhiNhanKham.TrangThai.GHI_NHAN);ghiNhan.add(g);}changed();
        });
    }
    /**
     * Cập nhật tình trạng của răng trên dòng điều trị được chọn.
     * @param d dòng
     */
    private void suaTinhTrang(Dong d){check();chonTinhTrang(owner(),d.rang.getTinhTrang()).ifPresent(text->{if(d.chanDoan!=null)d.chanDoan.setChanDoan(text);else d.rang.setTinhTrang(text);changed();});}
    /**
     * Chọn một hoặc nhiều thủ thuật để lập kế hoạch.
     * @param owner cửa sổ chủ của hộp thoại
     * @param single chỉ cho phép chọn một mục
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    private Optional<List<DichVu>> chonThuThuat(javafx.stage.Window owner,boolean single){
        var search=new TextField();search.setPromptText("Nhập tên hoặc mã thủ thuật để tìm kiếm");var group=new ListView<String>();group.getItems().add("Tất cả");group.getItems().addAll(KhamBenh_BUS.nhomDichVu(App.session));group.getSelectionModel().selectFirst();group.setPrefWidth(215);
        var table=new TableView<DichVu>();BacSiUI.table(table,"Không có thủ thuật phù hợp");var chosen=new LinkedHashMap<String,DichVu>();
        BacSiUI.actions(table,"Chọn",65,d->{var c=new CheckBox();c.setSelected(chosen.containsKey(d.getMaDichVu()));c.setOnAction(e->{if(c.isSelected()){if(single)chosen.clear();chosen.put(d.getMaDichVu(),d);}else chosen.remove(d.getMaDichVu());table.refresh();});return c;});
        BacSiDialog.cot(table,"Tên thủ thuật",DichVu::getTenDichVu,360);BacSiDialog.cot(table,"Đơn giá",d->FormatUtil.tien(d.getDonGiaNiemYet()),140);BacSiDialog.cot(table,"Phạm vi",d->switch(d.getPhamViApDung()){case THEO_RANG->"Theo răng";case TOAN_CANH->"Theo dịch vụ";case LINH_HOAT->"Tùy thủ thuật";},150);
        var all=bus.DichVu_BUS.danhSachDichVuDangPhucVu(App.session);
        Runnable filter=()->{var g=group.getSelectionModel().getSelectedItem();table.getItems().setAll(all.stream().filter(d->("Tất cả".equals(g)||Objects.equals(g,d.getNhomDichVu()))&&GoiTuKhoa.chuanHoa(d.getMaDichVu()+" "+d.getTenDichVu()).contains(GoiTuKhoa.chuanHoa(search.getText()))).toList());};
        search.textProperty().addListener((o,a,b)->filter.run());group.getSelectionModel().selectedItemProperty().addListener((o,a,b)->filter.run());filter.run();
        var quick=new FlowPane(6,6);for(var term:List.of("Khám","Trám","Tủy","Vôi","Bóng","Niềng","Implant"))quick.getChildren().add(BacSiUI.link(term,()->{group.getSelectionModel().selectFirst();search.setText(term);}));
        group.getStyleClass().add("procedure-groups");var groups=new VBox(8,BacSiUI.label("NHÓM THỦ THUẬT","doctor-section"),group);groups.setMinWidth(180);groups.setPrefWidth(220);groups.setMaxWidth(250);
        var split=new SplitPane(groups,table);split.getStyleClass().add("procedure-picker");split.setDividerPositions(.22);split.setPrefHeight(420);VBox.setVgrow(group,Priority.ALWAYS);
        return BacSiUI.dialog(owner,"CHỌN THỦ THUẬT ĐIỀU TRỊ",new VBox(12,search,quick,split),1020,"Chọn thủ thuật",()->{if(chosen.isEmpty())throw new IllegalArgumentException("Tích chọn ít nhất một thủ thuật.");return List.copyOf(chosen.values());}).showAndWait();
    }
    /**
     * Lấy tên bước để hiển thị trong tiến trình điều trị.
     * @param d dòng
     * @return chuỗi tên bước
     */
    private String tenBuoc(Dong d) {
        int n=d.rang.getBuoiLieuTrinh();
        if(n==0)return d.dichVu.getTenDichVu();
        var steps=lich(d.dichVu.getMaDichVu());
        var b=steps.get(n-1);
        return d.dichVu.getTenDichVu()+" · Buổi "+n+"/"+steps.size()+" · "+b.noiDung()+" · "+FormatUtil.tien(b.chiPhi(d.rang.getGia()));
    }
    /**
     * Tạo chẩn đoán theo răng hoặc thêm thủ thuật vào kế hoạch đang soạn.
     * @param toothFirst chọn vị trí răng trước khi chọn thủ thuật
     */
    private void them(boolean toothFirst){check();if(toothFirst){chanDoanRang();return;}chonThuThuat(owner(),false).ifPresent(ds->keHoachMoi(ds,null));}
    /**
     * Đổi răng ghi nhận.
     * @param d dòng
     */
    private void doiRangGhiNhan(Dong d) {
        check();
        var chart = new SoDoRang();
        chart.setDsChon(List.of(d.rang.getRang()));
        BacSiUI.dialog(owner(),"CHỌN RĂNG",chart,760,"Chọn răng",() -> {
            var choice = List.copyOf(chart.getDsChon());
            if (choice.size()!=1) throw new IllegalArgumentException("Chọn một răng cho dòng đang sửa.");
            var teeth = new ArrayList<>(d.chanDoan.getDsRang());
            if (!choice.getFirst().equals(d.rang.getRang()) && teeth.contains(choice.getFirst()))
                throw new IllegalArgumentException("Răng này đã có trong ghi nhận.");
            teeth.set(teeth.indexOf(d.rang.getRang()),choice.getFirst());
            d.chanDoan.setDsRang(teeth);
            changed();
            return Boolean.TRUE;
        }).showAndWait();
    }
    /**
     * Thay thủ thuật trên dòng điều trị đang chọn.
     * @param d dòng
     */
    private void doiThuThuat(Dong d){check();if(d.rang.getBuoiLieuTrinh()>0)throw new IllegalArgumentException("Thủ thuật thuộc mẫu liệu trình đã chọn.");chonThuThuat(owner(),d.dichVu!=null).ifPresent(ds->keHoachMoi(ds,d));}
    /**
     * Lập các dòng kế hoạch cho dịch vụ và vị trí răng được chọn.
     * @param services các dịch vụ được chọn
     * @param origin dòng gốc cần sửa
     */
    private void keHoachMoi(List<DichVu> services,Dong origin){ keHoachMoi(services,origin,false); }
    /**
     * Lập các dòng kế hoạch cho dịch vụ và vị trí răng được chọn.
     * @param services các dịch vụ được chọn
     * @param origin dòng gốc cần sửa
     * @param theoMau theo mẫu
     */
    private void keHoachMoi(List<DichVu> services,Dong origin,boolean theoMau){
        boolean editing = origin != null && origin.dichVu != null;
        var drafts=FXCollections.<Nhap>observableArrayList();
        for(var dv:services)drafts.add(new Nhap(dv,origin==null||dv.getPhamViApDung()==DichVu.PhamViApDung.TOAN_CANH?"":origin.rang.getRang(),origin==null?"":origin.rang.getTinhTrang(),origin!=null&&origin.dichVu!=null&&origin.dichVu.getMaDichVu().equals(dv.getMaDichVu())?origin.rang.getGia():LieuTrinh_BUS.donGia(phieu,dv,origin!=null && dv.getPhamViApDung()!=DichVu.PhamViApDung.TOAN_CANH?origin.rang.getRang():"")));
        var table=new TableView<Nhap>(drafts);BacSiUI.table(table,"Thêm thủ thuật vào kế hoạch");
        BacSiUI.actions(table,"Răng số",125,n->{
            if (n.dv.getPhamViApDung()==DichVu.PhamViApDung.TOAN_CANH) return new Label("—");
            return BacSiUI.link(n.rang.isBlank()?"Chọn răng":n.rang+" ▾",()->{

            var chart=new SoDoRang();chart.setDsChon(n.rang.isBlank()?List.of():List.of(n.rang));
            BacSiUI.dialog(table.getScene().getWindow(),"CHỌN RĂNG",chart,760,"Chọn răng",()->{if(chart.getDsChon().isEmpty()&&n.dv.getPhamViApDung()==DichVu.PhamViApDung.THEO_RANG)throw new IllegalArgumentException("Chọn ít nhất một răng.");var chosen=chart.getDsChon();
                if(n.dv.getPhamViApDung()==DichVu.PhamViApDung.LINH_HOAT && toanHam(chosen)) return List.of("");
                if(editing && chosen.size()>1) throw new IllegalArgumentException("Chọn một răng cho dòng đang sửa.");
                return chosen.isEmpty()?List.of(""):List.copyOf(chosen);}).showAndWait().ifPresent(codes->{int idx=drafts.indexOf(n);drafts.remove(n);for(String code:codes)drafts.add(idx++,new Nhap(n.dv,code,n.tinhTrang,origin!=null && origin.dichVu!=null && origin.dichVu.getMaDichVu().equals(n.dv.getMaDichVu()) && origin.rang.getRang().equals(code)?origin.rang.getGia():LieuTrinh_BUS.donGia(phieu,n.dv,code)));});
        });});
        BacSiUI.actions(table,"Tình trạng răng",210,n->BacSiUI.link(n.tinhTrang.isBlank()?"Chọn tình trạng":n.tinhTrang,()->chonTinhTrang(table.getScene().getWindow(),n.tinhTrang).ifPresent(t->{n.tinhTrang=t;table.refresh();})));
        BacSiDialog.cot(table,"Tên thủ thuật",n->n.dv.getTenDichVu(),270);
        BacSiDialog.cot(table,"Giá niêm yết",n->FormatUtil.tien(n.gia),150);
        BacSiUI.actions(table,"Thao tác",80,n->BacSiUI.link("Bỏ",()->drafts.remove(n)));table.setPrefHeight(320);
        var add=BacSiUI.button("+ Thêm thủ thuật",()->chonThuThuat(table.getScene().getWindow(),false).ifPresent(ds->{for(var dv:ds)drafts.add(new Nhap(dv,"","",LieuTrinh_BUS.donGia(phieu,dv,"")));}));
        add.setVisible(!theoMau && !editing); add.setManaged(add.isVisible());
        BacSiUI.dialog(owner(),editing ? "SỬA KẾ HOẠCH ĐIỀU TRỊ" : "THÊM KẾ HOẠCH ĐIỀU TRỊ",new VBox(14,BacSiUI.heading("THỦ THUẬT THỰC HIỆN",add),table,BacSiUI.label("Dịch vụ theo răng cần chọn vị trí. Các dịch vụ khác có thể để trống.","doctor-help")),1040,"Lưu kế hoạch",()->{
            if(drafts.isEmpty())throw new IllegalArgumentException("Thêm ít nhất một thủ thuật.");var seen=new HashSet<String>();
            for(var n:drafts){boolean tooth=n.dv.getPhamViApDung()==DichVu.PhamViApDung.THEO_RANG;if((tooth||!n.rang.isBlank())&&!KhamBenh_BUS.laRangHopLe(n.rang))throw new IllegalArgumentException("Chọn răng cho "+n.dv.getTenDichVu());
                var key=n.dv.getMaDichVu()+":"+n.rang;if(!seen.add(key))throw new IllegalArgumentException("Răng và thủ thuật bị trùng trong kế hoạch.");
                for(var d:dichVu)if(d.getMaDichVu().equals(n.dv.getMaDichVu())&&d.getChiTietRang().containsKey(n.rang)&&!(origin!=null&&d==origin.dichVu&&n.rang.equals(origin.rang.getRang())))throw new IllegalArgumentException("Đã có thủ thuật này cho răng "+n.rang);
            }
            var oldService = editing ? origin.dichVu : null;
            var oldLinks = editing ? List.copyOf(oldService.getDsGhiNhan()) : List.<GhiNhanKham>of();
            for (var n : drafts) {
                boolean sameService = editing && oldService.getMaDichVu().equals(n.dv.getMaDichVu());
                if (editing && !sameService) removeLine(origin);
                if (sameService && !origin.rang.getRang().equals(n.rang)) oldService.getChiTietRang().remove(origin.rang.getRang());
                var service = dichVu.stream().filter(d -> d.getMaDichVu().equals(n.dv.getMaDichVu())).findFirst().orElse(null);
                if (service==null) {
                    service=new ChiDinhDichVu(phieu.getMaPhieuKham(),n.dv.getMaDichVu());
                    service.setDichVu(n.dv);
                    service.setDonGia(KhamBenh_BUS.donGiaTrongLuot(phieu,n.dv));
                    service.setDonViTinh(n.dv.getDonViTinh());
                    dichVu.add(service);
                }
                var tooth = editing ? origin.rang.saoChepChoRang(n.rang) : new DieuTriRang(n.rang,n.gia);
                if (!sameService && (theoMau || ("Gói".equalsIgnoreCase(n.dv.getDonViTinh()) && !lich(n.dv.getMaDichVu()).isEmpty())))
                    tooth.setBuoiLieuTrinh(1);
                tooth.setGia(n.gia);
                tooth.setTinhTrang(n.tinhTrang);
                service.getChiTietRang().put(n.rang,tooth);
                sync(service);
                var links = new LinkedHashSet<>(service.getDsGhiNhan());
                if (editing && (!sameService || !n.rang.equals(origin.rang.getRang()))) {
                    // A chart diagnosis belongs to its recorded location, even if its procedure moves.
                    var remainingLinks = new ArrayList<>(oldLinks);
                    for (var g : oldLinks) {
                        if (!apDungChoRang(g,origin.rang.getRang())) continue;
                        if (apDungChoRang(g,n.rang)) links.add(g);
                        if (oldService.getChiTietRang().keySet().stream().noneMatch(code -> apDungChoRang(g,code)))
                            remainingLinks.remove(g);
                    }
                    oldService.setDsGhiNhan(remainingLinks);
                    if (sameService) links.retainAll(remainingLinks);
                }
                if (origin!=null && origin.chanDoan!=null && apDungChoRang(origin.chanDoan,n.rang))
                    links.add(origin.chanDoan);
                service.setDsGhiNhan(links);
            }changed();return Boolean.TRUE;
        }).showAndWait();
    }
    /**
     * Kiểm tra phạm vi ghi nhận có bao gồm răng đang xét.
     * @param g ghi nhận khám
     * @param code mã định danh
     * @return true nếu ghi nhận áp dụng cho vị trí răng đang xét
     */
    private static boolean apDungChoRang(GhiNhanKham g,String code) {
        return g.getPhamVi()!=GhiNhanKham.PhamVi.THEO_RANG ? code.isBlank() : g.getDsRang().contains(code);
    }
    /**
     * Kiểm tra lựa chọn áp dụng cho toàn hàm.
     * @param selected các mục đang chọn
     * @return true nếu lựa chọn áp dụng cho toàn hàm
     */
    private static boolean toanHam(Collection<String> selected) {
        for(String quadrants:List.of("12","34","56","78")) {
            int soRang=quadrants.charAt(0)<'5'?8:5;
            boolean full=true;
            for(char quadrant:quadrants.toCharArray())
                for(int tooth=1;tooth<=soRang;tooth++)
                    if(!selected.contains(""+quadrant+tooth)) full=false;
            if(full && (selected.size()==2*soRang || selected.size()==4*soRang)) return true;
        }
        return false;
    }
    /**
     * Đồng bộ danh sách răng và số lượng với các dòng điều trị.
     * @param d chỉ định dịch vụ
     */
    private static void sync(ChiDinhDichVu d){d.setSoRang(String.join(",",d.getChiTietRang().keySet()));d.setSoLuong(d.getChiTietRang().size());}
    /**
     * Bỏ dòng theo răng và loại chỉ định khi đã hết răng.
     * @param d dòng
     */
    private void removeLine(Dong d){d.dichVu.getChiTietRang().remove(d.rang.getRang());if(d.dichVu.getChiTietRang().isEmpty())dichVu.remove(d.dichVu);else sync(d.dichVu);}
    /**
     * Bỏ dòng kế hoạch chưa có tiến trình sau khi bác sĩ xác nhận.
     * @param d dòng
     */
    private void bo(Dong d){check();if(!d.rang.getTienTrinh().isEmpty())throw new IllegalArgumentException("Dòng đã có tiến trình. Chọn trạng thái Đã hủy để ghi lại thay đổi.");if(!AlertUtil.xacNhan("Bỏ mục chưa thực hiện này khỏi kế hoạch?"))return;if(d.dichVu==null)ghiNhan.remove(d.chanDoan);else removeLine(d);changed();}
    /** Nạp kế hoạch từ lượt trước để tiếp tục điều trị. */
    private void tiepTuc() {
        check();
        var keHoachCu = KhamBenh_BUS.keHoachConLai(App.session,phieu.getMaPhieuKham());
        capNhatKeHoachCu(keHoachCu);
        boolean added = false;
        for (var old : keHoachCu) {
            old.getChiTietRang().values().forEach(r -> keHoachTuLuotTruoc.add(r.getMaKeHoach()));
            var current = dichVu.stream().filter(d -> d.getMaDichVu().equals(old.getMaDichVu())).findFirst().orElse(null);
            if (current == null) {
                dichVu.add(old);
                added = true;
            } else {
                for (var row : old.getChiTietRang().entrySet()) {
                    if (current.getChiTietRang().putIfAbsent(row.getKey(),row.getValue()) == null) added = true;
                }
                sync(current);
            }
        }
        if (added) changed(); else hien();
    }
    /**
     * Ghi thêm một lần cập nhật tiến trình điều trị.
     * @param preset dòng đặt sẵn
     */
    private void themNgay(Dong preset){
        check();var date=new DatePicker(LocalDate.now());BacSiDialog.dinhDangNgay(date);
        var doctor=new Label(phieu.getTenBacSi());
        var status=new ComboBox<DieuTriRang.TrangThai>(FXCollections.observableArrayList(DieuTriRang.TrangThai.values()));status.setValue(preset!=null && preset.rang.getBuoiLieuTrinh()>0 && preset.rang.getBuoiLieuTrinh()<lich(preset.dichVu.getMaDichVu()).size()
                ? DieuTriRang.TrangThai.DANG : DieuTriRang.TrangThai.XONG);
        var note=new TextArea();note.setWrapText(true);note.setPrefRowCount(2);note.setPromptText("Ghi chú (không bắt buộc)");var selected=new LinkedHashSet<Dong>();
        var table=new TableView<Dong>();BacSiUI.table(table,"Thêm thủ thuật nếu phát sinh ngoài kế hoạch");
        BacSiUI.actions(table,"Chọn",65,d->{var c=new CheckBox();c.setSelected(selected.contains(d));c.setOnAction(e->{if(c.isSelected())selected.add(d);else selected.remove(d);});return c;});
        BacSiDialog.cot(table,"Răng số",d->viTri(d.rang),85);BacSiDialog.cot(table,"Tình trạng răng",d->d.rang.getTinhTrang(),170);BacSiDialog.cot(table,"Tên thủ thuật",d->d.dichVu.getTenDichVu(),260);BacSiDialog.cot(table,"Đơn giá",d->FormatUtil.tien(d.rang.getGia()),140);table.setPrefHeight(260);
        Runnable load=()->{table.getItems().setAll(rows().stream().filter(d->d.dichVu!=null&&(d==preset||preset!=null && d.rang==preset.rang||d.rang.getTrangThai()!=DieuTriRang.TrangThai.XONG)&&d.rang.getTrangThai()!=DieuTriRang.TrangThai.HUY).toList());selected.clear();if(preset!=null)table.getItems().stream().filter(d->d.rang==preset.rang).findFirst().ifPresent(selected::add);table.refresh();};load.run();
        var more=BacSiUI.button("+ Thêm thủ thuật",()->{them(false);load.run();});
        var original=List.copyOf(dichVu);var toothMaps=new IdentityHashMap<ChiDinhDichVu,Map<String,DieuTriRang>>();
        original.forEach(d->toothMaps.put(d,new LinkedHashMap<>(d.getChiTietRang())));dangSoanTienTrinh=true;
        Optional<Boolean> accepted=Optional.empty();
        try { accepted=BacSiUI.dialog(owner(),"CẬP NHẬT TIẾN TRÌNH",new VBox(14,new FlowPane(24,10,BacSiUI.field("Ngày điều trị",date),BacSiUI.field("Bác sĩ thực hiện",doctor)),BacSiUI.heading("THỦ THUẬT THỰC HIỆN",more),table,BacSiUI.field("Trạng thái",status),note),1020,"Lưu tiến trình",()->{
            var day=BangNghiepVu.date(date);if(day.isAfter(LocalDate.now())||day.isBefore(phieu.getNgayKham()))throw new IllegalArgumentException("Ngày điều trị phải từ ngày khám đến hôm nay. Dùng Đặt lịch tái khám cho ngày tương lai.");
            if(selected.isEmpty())throw new IllegalArgumentException("Tích chọn thủ thuật đã thực hiện.");String bs=App.session.getMaNhanVien();var state=Objects.requireNonNull(status.getValue(),"Chọn trạng thái điều trị.");
            for(var d:selected)if(d.rang.getTienTrinh().stream().anyMatch(t->t.ngay().isAfter(day)))throw new IllegalArgumentException("Không thêm tiến trình trước mốc đã ghi nhận.");
            for(var d:selected){d.rang.getTienTrinh().add(new DieuTriRang.TienTrinh(UUID.randomUUID().toString(),day,bs,App.session.getMaNhanVien(),note.getText(),state));d.rang.setTrangThai(state);}changed();return Boolean.TRUE;
        }).showAndWait();
        } finally {dangSoanTienTrinh=false;}
        if(accepted.isEmpty()){dichVu.setAll(original);original.forEach(d->{d.getChiTietRang().clear();d.getChiTietRang().putAll(toothMaps.get(d));sync(d);});hien();}
        else changed();
    }
}
