package gui;

import bus.NhanVien_BUS;
import bus.NhanVien_BUS.NhanSu;
import entity.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;
import javafx.util.StringConverter;
import main.App;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import static gui.BangNghiepVu.*;

/** Bảng nhân sự; tạo hồ sơ trước, cấp tài khoản riêng ở từng dòng. */
public final class NhanVienView extends VBox {
    /** Bảng hiển thị các dòng nghiệp vụ. */
    final TableView<NhanSu> table=new TableView<>();
    /** Ô nhập tìm. */
    final TextField tim=field("Tìm theo tên, SĐT hoặc mã nhân viên");
    /** Ô đánh dấu xem nghỉ. */
    final CheckBox xemNghi=new CheckBox("Xem cả nhân viên ngừng làm việc");
    /** Hộp chọn lọc vai trò. */
    final ComboBox<String> locVaiTro=choice("Tất cả vai trò","Bác sĩ","Lễ tân","Quản lý");
    /** Hộp chọn lọc tài khoản. */
    final ComboBox<String> locTaiKhoan=choice("Tất cả tài khoản","Hoạt động","Tài khoản khóa","Chưa cấp");
    /** Tổng số nhân viên thỏa điều kiện tìm kiếm. */
    final Label total=new Label();
    /** Số dòng tối đa trên một trang. */
    final ComboBox<Integer> size=new ComboBox<>();
    /** Nút chuyển về trang trước và nút chuyển sang trang sau. */
    final Button prev=LeTanUI.button("‹",()->page(-1)),next=LeTanUI.button("›",()->page(1));
    /** Khoảng đợi sau lần gõ cuối trước khi thực hiện tìm kiếm. */
    private final javafx.animation.PauseTransition choGo=new javafx.animation.PauseTransition(javafx.util.Duration.millis(180));
    /** Các dòng. */
    List<NhanSu> rows=List.of();
        /** Trang hiện tại của danh sách. */
        int page;
    /** Khởi tạo nhân viên và gắn các điều khiển. */
    public NhanVienView() {
        super(16);setPadding(new Insets(20));getStyleClass().addAll("reception-screen","staff-screen");setMinWidth(0);
        tim.setId("staff-search");tim.setPrefWidth(310);
        Button search=LeTanUI.button("Tìm kiếm",()->load(null));search.setId("staff-search-button");search.getStyleClass().add("btn-primary");
        choGo.setOnFinished(e->run(()->load(null)));
        tim.textProperty().addListener((o,cu,moi)->{choGo.stop();choGo.playFromStart();});
        tim.sceneProperty().addListener((o,cu,moi)->{if(moi==null)choGo.stop();});
        tim.setOnAction(e->run(()->load(null)));
        var grow=new Region();HBox.setHgrow(grow,Priority.ALWAYS);
        var add=LeTanUI.button("+ Thêm",()->employee(null));add.setId("staff-add");add.getStyleClass().add("btn-primary");
        var title=new HBox(10,LeTanUI.label("Nhân sự","reception-title"),grow,add);
        var toolbar=new FlowPane(10,10,tim,locVaiTro,locTaiKhoan,search,xemNghi,LeTanUI.button("Làm mới",()->{tim.clear();locVaiTro.setValue("Tất cả vai trò");locTaiKhoan.setValue("Tất cả tài khoản");xemNghi.setSelected(false);load(null);}));
        locVaiTro.setOnAction(e->run(()->load(null)));
        locTaiKhoan.setOnAction(e->run(()->load(null)));
        xemNghi.setOnAction(e->run(()->load(null)));
        LeTanUI.table(table,"Nhập từ khóa hoặc chọn tiêu chí lọc để tra cứu nhân viên.");table.setId("staff-table");table.setTableMenuButtonVisible(true);
        column("#",42,n->Integer.toString(rows.indexOf(n)+1));
        column("Mã NV",100,n->n.nhanVien().getMaNhanVien());
        var name=column("Họ tên",210,n->n.nhanVien().getHoTen());
        name.setCellFactory(c->new TableCell<>(){
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param value giá trị cần xử lý
             * @param empty ô đang trống
             */
            protected void updateItem(String value,boolean empty){
                super.updateItem(value,empty);setText(null);setGraphic(null);
                if(!empty&&getTableRow().getItem()!=null){
                    var row=getTableRow().getItem();
                    var b=LeTanUI.button(value,()->employee(row.nhanVien()));b.getStyleClass().add("staff-name");b.setTooltip(new Tooltip(value+" · Xem / sửa hồ sơ nhân viên"));
                    b.setGraphic(icon("M12 2a4 4 0 1 0 0 8a4 4 0 0 0 0-8 M4 22v-3a8 8 0 0 1 16 0v3Z"));
                    setGraphic(b);
                }
            }
        });
        column("GT",58,n->n.nhanVien().getGioiTinh()==null?"—":n.nhanVien().getGioiTinh()?"Nam":"Nữ");
        column("Tuổi",50,n->n.nhanVien().getNgaySinh()==null?"—":Integer.toString(Period.between(n.nhanVien().getNgaySinh(),LocalDate.now()).getYears()));
        column("Số điện thoại",115,n->n.nhanVien().getSoDienThoai());
        var roleCol=column("Vai trò",115,n->n.nhanVien().getChucVu().toString());
        roleCol.setCellFactory(c->new TableCell<>(){
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param text nội dung văn bản
             * @param empty ô đang trống
             */
            protected void updateItem(String text,boolean empty){
                super.updateItem(text,empty);setText(null);
                if(empty||text==null){setGraphic(null);return;}
                var l=new Label(text);
                String cls=switch(text){
                    case "Bác sĩ"->"role-pill-bacsi";
                    case "Lễ tân"->"role-pill-letan";
                    case "Quản lý"->"role-pill-quanly";
                    default->"staff-inactive";
                };
                l.getStyleClass().addAll("status-pill",cls);
                setGraphic(l);
            }
        });
        column("Tên đăng nhập",140,n->n.tenDangNhap().isEmpty()?"Chưa cấp":n.tenDangNhap());
        var status=column("Trạng thái",130,n->!n.nhanVien().isConLamViec()?"Ngừng làm việc":n.trangThai()==null?"Chưa có tài khoản":n.trangThai()==TrangThaiTaiKhoan.HOAT_DONG?"Hoạt động":"Tài khoản khóa");
        status.setCellFactory(c->new TableCell<>(){
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param text nội dung văn bản
             * @param empty ô đang trống
             */
            protected void updateItem(String text,boolean empty){super.updateItem(text,empty);setText(null);
                var l=new Label(text);l.getStyleClass().addAll("staff-badge","Hoạt động".equals(text)?"staff-active":"staff-inactive");setGraphic(empty?null:l);}
        });
        var actions=new TableColumn<NhanSu,Void>("Thao tác");actions.setPrefWidth(105);actions.setMinWidth(105);actions.setSortable(false);
        actions.setCellFactory(c->new TableCell<>(){
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param v void
             * @param empty ô đang trống
             */
            protected void updateItem(Void v,boolean empty){
                super.updateItem(v,empty);setGraphic(null);if(empty||getTableRow().getItem()==null)return;
                var n=getTableRow().getItem();
                var create=iconButton("Tạo tài khoản", "M9 2a4 4 0 1 0 0 8a4 4 0 0 0 0-8 M2 22v-3a7 7 0 0 1 14 0v3Z M20 8v8 M16 12h8",()->account(n,false));
                create.setDisable(!n.tenDangNhap().isEmpty()||!n.nhanVien().isConLamViec());
                var edit=iconButton("Sửa tài khoản", "M14 4H3v17h17V10 M9 15l1-5L20 1l4 4-10 10Z",()->account(n,true));
                edit.setDisable(n.tenDangNhap().isEmpty());
                var box=new HBox(8,create,edit);box.setAlignment(Pos.CENTER_RIGHT);setGraphic(box);
            }
        });table.getColumns().add(actions);
        size.getItems().addAll(20,50,100);size.setValue(20);size.setOnAction(e->{page=0;render();});
        var spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);
        var footer=new HBox(10,LeTanUI.label("Bấm vào tên để sửa hồ sơ · Biểu tượng bên phải để tạo / sửa tài khoản","reception-muted"),spacer,total,size,prev,next);
        footer.setAlignment(Pos.CENTER_RIGHT);
        getChildren().addAll(title,toolbar,table,footer);VBox.setVgrow(table,Priority.ALWAYS);load(null);
    }
    /**
     * Nạp biểu tượng thao tác từ tài nguyên giao diện.
     * @param path đường dẫn tệp
     * @return thành phần giao diện
     */
    private static Node icon(String path) {
        SVGPath p=new SVGPath();p.setContent(path);p.setStyle("-fx-fill: transparent; -fx-stroke: #5084ae; -fx-stroke-width: 1.7;");
        var box=new StackPane(p);box.setMinSize(25,25);box.setPrefSize(25,25);return box;
    }
    /**
     * Tạo nút có biểu tượng cho thao tác của dòng nhân viên.
     * @param title tiêu đề hiển thị
     * @param path đường dẫn tệp
     * @param r thao tác cần thực hiện
     * @return nút thao tác
     */
    private Button iconButton(String title,String path,Runnable r) {
        var b=LeTanUI.button("",r);b.setGraphic(icon(path));b.setTooltip(new Tooltip(title));b.setAccessibleText(title);
        b.getStyleClass().add("staff-icon");return b;
    }
    /**
     * Tạo cột và gắn cách đọc giá trị từ mỗi dòng.
     * @param name tên dùng cho thao tác
     * @param width chiều rộng
     * @param value giá trị cần xử lý
     * @return cột hiển thị
     */
    private TableColumn<NhanSu,String> column(String name,double width,Function<NhanSu,String> value){
        var c=new TableColumn<NhanSu,String>(name);c.setPrefWidth(width);c.setMinWidth(Math.min(width,90));
        c.setCellValueFactory(v->new ReadOnlyStringWrapper(value.apply(v.getValue())));table.getColumns().add(c);return c;
    }
    /**
     * Tìm nhân viên theo từ khóa và bộ lọc rồi cập nhật trang danh sách.
     * @param select giá trị được chọn
     */
    void load(String select) {
        choGo.stop();
        ChucVu vaiTro=switch(Objects.toString(locVaiTro.getValue(),"")){
            case "Bác sĩ"->ChucVu.BAC_SI;case "Lễ tân"->ChucVu.LE_TAN;case "Quản lý"->ChucVu.QUAN_LY;default->null;
        };
        String tk=switch(Objects.toString(locTaiKhoan.getValue(),"")){
            case "Hoạt động"->"HOAT_DONG";case "Tài khoản khóa"->"BI_KHOA";case "Chưa cấp"->"CHUA_CAP";default->null;
        };
        String tu=tim.getText().isBlank()&&select!=null&&!select.isBlank()?select:tim.getText();
        if(tu.isBlank()&&vaiTro==null&&tk==null&&!xemNghi.isSelected()){
            table.setPlaceholder(new Label("Nhập tên, SĐT, mã nhân viên hoặc chọn bộ lọc (Vai trò / Tài khoản) để tra cứu."));
            rows=List.of();page=0;render();return;
        }
        table.setPlaceholder(new Label("Không tìm thấy nhân viên phù hợp."));
        rows=NhanVien_BUS.danhSach(App.session,tu,xemNghi.isSelected(),vaiTro,tk);page=0;
        if(select!=null)for(int i=0;i<rows.size();i++)if(rows.get(i).nhanVien().getMaNhanVien().equals(select))page=i/size.getValue();
        render();
        if(select!=null)table.getItems().stream().filter(n->n.nhanVien().getMaNhanVien().equals(select)).findFirst().ifPresent(n->{table.getSelectionModel().select(n);table.scrollTo(n);});
    }
    /**
     * Đổi trang danh sách nhân viên rồi hiển thị các dòng của trang mới.
     * @param delta số bước cần dịch chuyển
     */
    void page(int delta){page+=delta;render();}
    /** Hiển thị các dòng nhân viên của trang hiện tại. */
    void render(){
        int per=size.getValue();page=Math.max(0,Math.min(page,Math.max(0,(rows.size()-1)/per)));
        int from=page*per,to=Math.min(rows.size(),from+per);table.getItems().setAll(rows.subList(from,to));
        total.setText((rows.isEmpty()?"0":(from+1)+"–"+to)+" / "+rows.size());
        prev.setDisable(page==0);next.setDisable(to>=rows.size());
    }
    /**
     * Mở biểu mẫu tạo hoặc cập nhật hồ sơ nhân viên.
     * @param old nhân viên trước khi sửa
     */
    void employee(NhanVien old) {
        var ten=field("Họ tên nhân viên");ten.setId("staff-name");
        var phone=field("10 chữ số, bắt đầu bằng 0");phone.setId("staff-phone");
        var cccd=field("12 chữ số (tùy chọn)");cccd.setId("staff-cccd");
        var birth=new DatePicker();birth.setId("staff-birth");
        birth.setDayCellFactory(p->new DateCell(){
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param d ngày cần xử lý
             * @param empty ô đang trống
             */
            public void updateItem(LocalDate d,boolean empty){super.updateItem(d,empty);setDisable(empty||d.isAfter(LocalDate.now().minusYears(18)));}});
        var gender=choice("Chưa cung cấp","Nam","Nữ");gender.setId("staff-gender");
        var role=new ComboBox<ChucVu>();role.getItems().addAll(ChucVu.BAC_SI,ChucVu.LE_TAN,ChucVu.QUAN_LY);role.setPromptText("Chọn vai trò");role.setId("staff-role");
        var working=new CheckBox("Đang làm việc");working.setSelected(true);working.setId("staff-working");
        if(old!=null){ten.setText(old.getHoTen());phone.setText(old.getSoDienThoai());cccd.setText(old.getCccd());birth.setValue(old.getNgaySinh());gender.setValue(old.getGioiTinh()==null?"Chưa cung cấp":old.getGioiTinh()?"Nam":"Nữ");role.setValue(old.getChucVu());working.setSelected(old.isConLamViec());}
        String[] saved={null};
        LeTanUI.form(getScene()==null?null:getScene().getWindow(),old==null?"Thêm nhân viên mới":"Hồ sơ · "+old.getMaNhanVien(),"Lưu nhân viên",600,440,()->{
            birth.commitValue();Boolean gt="Chưa cung cấp".equals(gender.getValue())?null:"Nam".equals(gender.getValue());
            if(old==null)saved[0]=NhanVien_BUS.themNhanVien(App.session,ten.getText(),phone.getText(),birth.getValue(),gt,cccd.getText(),role.getValue()).getMaNhanVien();
            else{NhanVien_BUS.suaNhanVien(App.session,old,new NhanVien(old.getMaNhanVien(),ten.getText(),phone.getText(),birth.getValue(),gt,cccd.getText(),role.getValue(),working.isSelected()));saved[0]=old.getMaNhanVien();}
        },"Họ tên *",ten,"Số điện thoại *",phone,"Ngày sinh *",birth,"Giới tính",gender,"CCCD",cccd,"Vai trò *",role,"Trạng thái",old==null?new Label("Đang làm việc · Chưa có tài khoản"):working,
          "",LeTanUI.label("Nhân viên phải đủ 18 tuổi. Sau khi lưu hồ sơ, bấm biểu tượng người có dấu + ở cuối dòng để cấp tài khoản.","reception-muted"));
        if(saved[0]!=null){tim.clear();if(old!=null&&!working.isSelected())xemNghi.setSelected(true);load(saved[0]);}
    }
    /**
     * Mở biểu mẫu cấp hoặc cập nhật tài khoản của nhân viên đã chọn.
     * @param row dòng đang xét
     * @param edit mở ở chế độ chỉnh sửa
     */
    void account(NhanSu row,boolean edit) {
        var n=row.nhanVien();var old=NhanVien_BUS.layTaiKhoan(App.session,n.getMaNhanVien());
        if(edit&&old==null||!edit&&old!=null){load(n.getMaNhanVien());throw new IllegalArgumentException("Tài khoản đã thay đổi. Vui lòng chọn lại thao tác.");}
        var name=field("Tên đăng nhập");name.setId("account-name");name.setText(edit?old.getTenDangNhap():"");
        var pw=new PasswordField();pw.setId("account-password");pw.setPromptText(edit?"Để trống nếu giữ mật khẩu hiện tại":"Tối thiểu 8 ký tự");
        var repeat=new PasswordField();repeat.setId("account-repeat");
        var status=new ComboBox<TrangThaiTaiKhoan>();status.getItems().addAll(TrangThaiTaiKhoan.HOAT_DONG,TrangThaiTaiKhoan.BI_KHOA);
        status.setConverter(new StringConverter<>(){
            /**
             * Tạo chuỗi hiển thị cho trạng thái tài khoản.
             * @param s trạng thái tài khoản
             * @return chuỗi biểu diễn dùng để hiển thị
             */
            public String toString(TrangThaiTaiKhoan s){return s==TrangThaiTaiKhoan.HOAT_DONG?"Hoạt động":"Bị khóa";}
            /**
             * Chỉ hỗ trợ chọn trạng thái có sẵn trong danh sách.
             * @param s chuỗi cần xử lý
             * @return không có kết quả vì bộ chọn chỉ nhận mục có sẵn
             */
            public TrangThaiTaiKhoan fromString(String s){throw new UnsupportedOperationException();}});
        status.setValue(edit?old.getTrangThai():TrangThaiTaiKhoan.HOAT_DONG);status.setId("account-status");
        boolean[] saved={false};
        LeTanUI.form(getScene()==null?null:getScene().getWindow(),(edit?"Sửa tài khoản · ":"Tạo tài khoản · ")+n.getHoTen(),edit?"Lưu tài khoản":"Tạo tài khoản",540,340,()->{
            if(edit)NhanVien_BUS.suaTaiKhoan(App.session,old,name.getText(),pw.getText(),repeat.getText(),status.getValue());
            else NhanVien_BUS.taoTaiKhoan(App.session,n.getMaNhanVien(),name.getText(),pw.getText(),repeat.getText());
            saved[0]=true;
        },"Nhân viên",new Label(n.getMaNhanVien()+" · "+n.getHoTen()),"Tên đăng nhập *",name,edit?"Mật khẩu mới":"Mật khẩu *",pw,"Nhập lại mật khẩu",repeat,
          "Trạng thái",edit?status:new Label("Hoạt động"),"",LeTanUI.label("Quyền truy cập được cấp theo vai trò "+n.getChucVu()+". "+(edit?"Để trống cả hai ô mật khẩu để giữ mật khẩu hiện tại.":""),"reception-muted"));
        pw.clear();repeat.clear();if(saved[0])load(n.getMaNhanVien());
    }
}
