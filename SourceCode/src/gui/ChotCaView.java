package gui;

import bus.SoThu_BUS;
import bus.TiepNhan_BUS;
import entity.ChucVu;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import main.App;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static gui.BangNghiepVu.*;

/** Hiển thị số tiền trong ca và hỗ trợ đối chiếu, bàn giao cho người nhận. */
public final class ChotCaView extends BorderPane {
    /** Nhãn hiển thị kết quả thao tác trên màn hình và hướng dẫn thao tác cho người dùng. */
    private final Label trangThai=new Label(),huongDan=new Label();
    /** Các nhãn tổng tiền theo hình thức thanh toán. */
    private final Label[] amounts={new Label(),new Label(),new Label()};
    /** Nhãn giải thích cách cộng các hình thức thanh toán trong ca. */
    private final Label legacy=new Label();
    /** Bảng kê của ca hiện tại. */
    private final BangNghiepVu current=new BangNghiepVu("Các lần thu trong ca hiện tại");
    /** Bảng kê các ca đã chốt. */
    private final BangNghiepVu history=new BangNghiepVu("Bảng kê ca đã chốt");
    /** Hộp chọn lịch sử. */
    private final ComboBox<Ca> lichSu=new ComboBox<>();
    /** Thông tin bàn giao của ca đã chốt. */
    private final Label handover=new Label();
    /** Nút nhận ca thu ngân. */
    private final Button receive=LeTanUI.button("Nhận ca",this::nhan);
    /** Nút xác nhận đối chiếu và chốt ca. */
    private final Button close=LeTanUI.button("Đối chiếu và chốt ca",this::chot);
    /** Nút để quản lý chốt ca thay. */
    private final Button forceClose=LeTanUI.button("Chốt ca thay (Quản lý)",this::chotThay);
    /** Thông tin ca thu ngân đang mở. */
    private List<String> active;
    /** Nút xuất bảng kê của ca đã chọn. */
    private final Button export=LeTanUI.button("Xuất bảng kê Excel",()->xuat(active,current.table.getItems()));
    /** Tổng tiền trên bảng kê hiện tại. */
    private BigDecimal total=BigDecimal.ZERO;
    /**
     * Thông tin hiển thị của ca thu ngân được chọn.
     * @param row dòng đang xét
     */
    private record Ca(List<String> row) {
        /**
         * Tạo chuỗi hiển thị cho ca.
         * @return chuỗi biểu diễn dùng để hiển thị
         */
        public String toString(){return row.get(0)+" · "+row.get(9)+" · "+LeTanUI.thoiDiem(row.get(2));}
    }
    /** Các thẻ nội dung của màn hình. */
    private final TabPane tabs;
    /** Đánh dấu lần đầu nạp dữ liệu. */
    private boolean firstLoad=true;
    /** Khởi tạo chốt ca và gắn các điều khiển. */
    public ChotCaView() {
        getStyleClass().add("reception-screen");setPadding(new Insets(18));
        boolean reception=App.session.getChucVu()==ChucVu.LE_TAN;
        var title=LeTanUI.label(reception?"Nhận ca và bàn giao quầy":"Giám sát ca thu ngân và lịch sử bàn giao","reception-title");
        trangThai.getStyleClass().add("reception-section");trangThai.setWrapText(true);huongDan.getStyleClass().add("reception-muted");huongDan.setWrapText(true);
        receive.getStyleClass().add("btn-primary");
        close.getStyleClass().add("btn-primary");
        forceClose.getStyleClass().add("btn-primary");
        export.getStyleClass().add("btn-primary");
        var actions=new FlowPane(8,8,receive,close,forceClose,LeTanUI.button("Làm mới",this::load));
        boolean isMgr = App.session.getChucVu()==ChucVu.QUAN_LY;
        if(!reception){receive.setVisible(false);receive.setManaged(false);close.setVisible(false);close.setManaged(false);}
        if(!isMgr){forceClose.setVisible(false);forceClose.setManaged(false);}
        var header=new VBox(10,title,LeTanUI.label(App.session.getHoTen()+" · "+App.session.getMaNhanVien(),"reception-muted"),trangThai,huongDan,actions);
        header.setPadding(new Insets(0,0,16,0));setTop(header);
        var cards=new HBox(10,LeTanUI.card("Tiền mặt",amounts[0]),LeTanUI.card("Chuyển khoản",amounts[1]),LeTanUI.card("Tổng thực thu",amounts[2]));
        legacy.getStyleClass().add("reception-muted");legacy.setWrapText(true);
        LeTanUI.table(current.table,"Ca chưa phát sinh lần thu nào.");current.setPadding(Insets.EMPTY);current.actions.setManaged(false);
        var footer=new HBox(export);footer.setAlignment(Pos.CENTER_RIGHT);
        var now=new VBox(12,cards,legacy,current,footer);now.setPadding(new Insets(14,0,0,0));VBox.setVgrow(current,Priority.ALWAYS);
        LeTanUI.table(history.table,"Chọn ca đã chốt để xem bảng kê.");history.setPadding(Insets.EMPTY);history.actions.setManaged(false);
        lichSu.setPrefWidth(600);lichSu.setMaxWidth(Double.MAX_VALUE);handover.setWrapText(true);
        var past=new VBox(12,new HBox(10,new Label("Ca đã chốt"),lichSu),handover,history);
        past.setPadding(new Insets(14,0,0,0));VBox.setVgrow(history,Priority.ALWAYS);
        var pastFooter=new HBox(LeTanUI.button("Xuất bảng kê Excel",()->{
            if(lichSu.getValue()==null)throw new IllegalArgumentException("Chọn ca đã chốt.");xuat(lichSu.getValue().row(),history.table.getItems());
        }));pastFooter.setAlignment(Pos.CENTER_RIGHT);past.getChildren().add(pastFooter);
        tabs=new TabPane(new Tab("Ca hiện tại",now),new Tab("Lịch sử bàn giao",past));tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);setCenter(tabs);
        lichSu.setOnAction(e->run(this::hienLichSu));load();
    }
    /** Nạp ca hiện tại, bảng kê và thông tin các ca đã chốt. */
    void load() {
        var rows=SoThu_BUS.ca(App.session).rows();active=rows.stream().filter(r->r.get(3).isBlank()).findFirst().orElse(null);
        export.setDisable(active==null);
        var open=SoThu_BUS.quayDangMo(App.session).rows();
        boolean mine=active!=null&&active.get(1).equals(App.session.getMaNhanVien());close.setDisable(!mine);
        forceClose.setDisable(active==null);
        boolean reception=App.session.getChucVu()==ChucVu.LE_TAN;
        var schedules=reception?SoThu_BUS.lichNhanCa(App.session).rows():List.<List<String>>of();
        receive.setDisable(!reception||!open.isEmpty()||schedules.isEmpty());
        if(active!=null) {
            var start=LocalDateTime.parse(active.get(2).replace(' ','T'));
            boolean expired=!start.toLocalDate().equals(LocalDate.now())||!TiepNhan_BUS.caLuc(start.toLocalTime()).equals(TiepNhan_BUS.caLuc(LocalTime.now()));
            trangThai.setText("Đang mở · "+active.get(0)+" · "+active.get(9)+" · nhận lúc "+LeTanUI.thoiDiem(active.get(2)));
            huongDan.setText(expired?"Ca này đã qua ngày hoặc khung làm việc. Chốt bàn giao trước khi nhận ca mới; không thu thêm vào ca cũ.":
                    "Tiền thu được cộng từ từng lần thanh toán, gồm cả thu nợ. Tiền thừa trả khách không tính vào thực thu.");
            current.show(SoThu_BUS.bangKe(App.session,active.get(0)));format(current);
        } else if(!reception) {
            trangThai.setText("Hiện chưa có ca thu ngân nào đang mở tại quầy");
            huongDan.setText("Lễ tân được phân công sẽ trực tiếp Nhận ca và Chốt bàn giao quầy (Quản lý có thể dùng Chốt ca thay nếu Lễ tân vắng mặt). Tra cứu & xuất Excel các ca đã chốt tại tab Lịch sử bàn giao.");
            current.table.getItems().clear();
        } else {
            trangThai.setText(open.isEmpty()?"Bạn chưa nhận ca":"Quầy đang được phụ trách bởi "+open.getFirst().get(2));
            huongDan.setText(!open.isEmpty()?"Chờ người đang giữ quầy chốt bàn giao rồi mới nhận ca của bạn.":schedules.isEmpty()?
                    "Bạn chưa được phân ca hiện tại. Quản lý phân công tại Lịch làm việc; lễ tân không tự xếp ca.":"Bạn có lịch làm ca "+schedules.getFirst().get(0)+" hôm nay. Chọn Nhận ca để bắt đầu thu tiền.");
            current.table.getItems().clear();
        }
        var sum=sums(current.table.getItems());total=sum[0].add(sum[1]).add(sum[2]);
        amounts[0].setText(util.FormatUtil.tien(sum[0]));amounts[1].setText(util.FormatUtil.tien(sum[1]));amounts[2].setText(util.FormatUtil.tien(total));
        legacy.setText(sum[2].signum()==0?"Tổng thực thu = Tiền mặt + Chuyển khoản":
                "Có "+util.FormatUtil.tien(sum[2])+" thanh toán thẻ từ dữ liệu cũ, đã cộng riêng vào tổng thực thu.");
        String selected=lichSu.getValue()==null?null:lichSu.getValue().row().get(0);
        var past=rows.stream().filter(r->!r.get(3).isBlank()).map(Ca::new).toList();lichSu.getItems().setAll(past);
        lichSu.setValue(past.stream().filter(c->c.row().get(0).equals(selected)).findFirst().orElse(past.isEmpty()?null:past.getFirst()));hienLichSu();
        if(firstLoad){
            firstLoad=false;
            if(!reception&&active==null&&!past.isEmpty()&&tabs!=null)tabs.getSelectionModel().select(1);
        }
    }
    /**
     * Cộng tiền theo tiền mặt, chuyển khoản và các hình thức khác.
     * @param lines các dòng chi tiết
     * @return tổng tiền mặt, chuyển khoản và hình thức khác theo thứ tự
     */
    private static BigDecimal[] sums(List<List<String>> lines) {
        var sum=new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO};
        for(var r:lines){int i=switch(r.get(3)){case "Tiền mặt"->0;case "Chuyển khoản"->1;default->2;};sum[i]=sum[i].add(new BigDecimal(r.get(4)));}return sum;
    }
    /**
     * Định dạng cột của bảng kê các khoản thu.
     * @param view thành phần giao diện cần xử lý
     */
    private static void format(BangNghiepVu view) {
        double[] widths={160,185,220,150,150,180};
        for(int i=0;i<widths.length;i++)view.table.getColumns().get(i).setPrefWidth(widths[i]);
        @SuppressWarnings("unchecked") var amount=(TableColumn<List<String>,String>)view.table.getColumns().get(4);LeTanUI.money(amount,false);
        @SuppressWarnings("unchecked") var time=(TableColumn<List<String>,String>)view.table.getColumns().get(1);
        time.setCellValueFactory(v->new javafx.beans.property.ReadOnlyStringWrapper(LeTanUI.thoiDiem(v.getValue().get(1))));
    }
    /** Hiện lịch sử. */
    private void hienLichSu() {
        var selected=lichSu.getValue();
        if(selected==null){history.table.getItems().clear();handover.setText("Chưa có ca đã bàn giao.");return;}
        var r=selected.row();history.show(SoThu_BUS.bangKe(App.session,r.get(0)));format(history);
        var sum=sums(history.table.getItems());
        handover.setText("Chốt lúc "+LeTanUI.thoiDiem(r.get(3))+" · Bàn giao cho "+r.get(8)+"\nTiền mặt: "+util.FormatUtil.tien(sum[0])+
                "   |   Chuyển khoản: "+util.FormatUtil.tien(sum[1])+(sum[2].signum()==0?"":"   |   Thẻ cũ: "+util.FormatUtil.tien(sum[2]))+
                "   |   Tổng thực thu: "+util.FormatUtil.tien(sum[0].add(sum[1]).add(sum[2])));
    }
    /** Mở biểu mẫu xác nhận nhận ca tại quầy. */
    private void nhan() {
        var ds=SoThu_BUS.lichNhanCa(App.session).rows();
        if(ds.isEmpty())throw new IllegalStateException("Bạn chưa được quản lý phân ca hiện tại.");
        var shift=new ComboBox<String>();for(var r:ds)shift.getItems().add(r.get(0));shift.getSelectionModel().selectFirst();
        LocalDate day=LocalDate.now();
        LeTanUI.form(getScene().getWindow(),"Nhận ca thu ngân","Xác nhận nhận ca",()->{
            SoThu_BUS.nhanCa(App.session,day,shift.getValue());load();
        },"Nhân viên",new Label(App.session.getHoTen()),"Ngày làm việc",new Label(util.FormatUtil.ngay(day)),"Ca được phân công",shift,
                "Trách nhiệm",LeTanUI.label("Mỗi lần thu sẽ ghi nhận vào ca của bạn. Ca phải được chốt trước khi người khác nhận quầy.","reception-muted"));
    }
    /** Mở biểu mẫu đối chiếu tiền và bàn giao ca hiện tại. */
    private void chot() {
        load();if(active==null||!active.get(1).equals(App.session.getMaNhanVien()))throw new IllegalStateException("Bạn không có ca đang mở.");
        final String id=active.get(0);final BigDecimal snapshot=total;
        var cash=new CheckBox("Đã đối chiếu tiền mặt với bảng kê");var bank=new CheckBox("Đã đối chiếu chuyển khoản với giao dịch nhận tiền");
        var receiver=choices(SoThu_BUS.nguoiNhanCa(App.session));receiver.setValue(null);receiver.setPromptText("Chọn người nhận bàn giao");receiver.setMaxWidth(Double.MAX_VALUE);
        var totals=new VBox(7,new Label("Tiền mặt: "+amounts[0].getText()),new Label("Chuyển khoản: "+amounts[1].getText()),new Label(legacy.getText()),LeTanUI.label("Tổng thực thu: "+amounts[2].getText(),"reception-section"));
        LeTanUI.form(getScene().getWindow(),"Bàn giao ca · "+id,"Xác nhận chốt ca",()->{
            if(!cash.isSelected()||!bank.isSelected())throw new IllegalArgumentException("Đối chiếu đủ tiền mặt và chuyển khoản. Nếu chưa khớp, quay lại kiểm tra trước khi bàn giao.");
            SoThu_BUS.chotChoNhanVien(App.session,ma(receiver),id,snapshot);load();
        },"Số tiền theo bảng kê",totals,"Đối chiếu",new VBox(12,cash,bank),"Người nhận bàn giao",receiver,
                "Sau khi chốt",LeTanUI.label("Ca khóa nhận thêm tiền. Các lần thu và người bàn giao được giữ trong lịch sử; người nhận cần tự nhận ca của mình.","reception-muted"));
    }
    /** Mở biểu mẫu để quản lý chốt ca thay thu ngân. */
    private void chotThay() {
        load();
        if (active == null) throw new IllegalStateException("Không có ca nào đang mở để chốt thay.");
        final String id = active.get(0);
        TextField lyDo = field("VD: Lễ tân ca trước quên chốt bàn giao");
        lyDo.setMaxWidth(Double.MAX_VALUE);
        var totals = new VBox(6,
                new Label("Nhân viên giữ ca: " + active.get(9) + " (" + active.get(1) + ")"),
                new Label("Tiền mặt: " + amounts[0].getText() + "   |   Chuyển khoản: " + amounts[1].getText()),
                LeTanUI.label("Tổng thực thu: " + amounts[2].getText(), "reception-section"));
        LeTanUI.form(getScene() == null ? null : getScene().getWindow(),
                "Quản lý chốt ca thay · " + id, "Xác nhận chốt ca thay", 620, 360, () -> {
                    SoThu_BUS.chotCaThay(App.session, id, lyDo.getText());
                    load();
                },
                "Thông tin ca đang mở", totals,
                "Lý do chốt thay *", lyDo,
                "Lưu ý", LeTanUI.label("Ca sẽ được đóng ngay để lễ tân ca tiếp theo nhận quầy; thao tác ghi vào Nhật ký nghiệp vụ.", "reception-muted"));
    }

    /**
     * Xuất bảng kê của ca đã chọn sang Excel.
     * @param ca danh sách văn bản
     * @param details các dòng chi tiết
     */
    private void xuat(List<String> ca,List<List<String>> details) {
        if(ca==null)throw new IllegalArgumentException("Chưa có ca để xuất.");
        var fc=new javafx.stage.FileChooser();fc.setTitle("Xuất bảng kê ca");fc.setInitialFileName("bang_ke_"+ca.get(0)+".xlsx");
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Excel (*.xlsx)","*.xlsx"));
        var file=fc.showSaveDialog(getScene().getWindow());
        if(file!=null)try{util.BangKeCaExcel.luu(file.toPath(),ca,List.copyOf(details));}catch(java.io.IOException ex){throw new IllegalStateException("Không ghi được bảng kê: "+ex.getMessage(),ex);}
    }
}
