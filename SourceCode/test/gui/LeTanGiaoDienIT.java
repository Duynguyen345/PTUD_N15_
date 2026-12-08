package gui;

import javafx.application.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import entity.*;
import bus.*;
import dao.Sql;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static gui.DieuTriGiaoDienIT.*;

/** Kiểm thử lịch hẹn, thu tiền và đối chiếu ca bằng các điều khiển của lễ tân. */
public class LeTanGiaoDienIT extends Application {
    /** Phiên lễ tân dùng trong kiểm thử. */
    static final SessionContext lt=new SessionContext("NV0001","Lễ tân kiểm thử",ChucVu.LE_TAN);
    /** Phiên quản lý dùng trong kiểm thử. */
    static final SessionContext manager=new SessionContext("NV0007","Quản lý kiểm thử",ChucVu.QUAN_LY);
    /** Bộ điều khiển màn hình trong kịch bản kiểm thử. */
    GD_Chinh_Controller controller;
        /** Thành phần gốc của màn hình kiểm thử. */
        Parent root;
        /** Cửa sổ. */
        Stage stage;
        /** Mã hóa đơn, bệnh nhân và lịch hẹn của kịch bản. */
        String hd,patientId,appointment;
        /** Bác sĩ. */
        SessionContext bs;
    /**
     * Mở màn hình JavaFX dùng cho bước kiểm thử tiếp theo.
     * @param name tên dùng cho thao tác
     */
    void screen(String name){controller.moFxml(name);root.applyCss();root.layout();}
    /**
     * Tìm thành phần đầu tiên có kiểu cần kiểm tra trên màn hình.
     * @param <T> kiểu thành phần giao diện cần tìm
     * @param type kiểu đối tượng cần dùng
     * @return thành phần đầu tiên khớp kiểu trên màn hình hiện tại
     */
    <T extends Node>T current(Class<T> type){return nodes(root,type).getFirst();}
    /**
     * Nhập mã hóa đơn kiểm thử và nạp lại bảng thanh toán.
     * @param v sổ thu tiền giao diện
     */
    void search(SoThuView v){((TextField)field(v,"tim")).setText(hd);v.load();}
    /** Tạo dữ liệu riêng cho kịch bản kiểm thử. */
    void seed() {
        check(Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_037_"),"Isolated DB only");
        var today=LocalDate.now();String token=UUID.randomUUID().toString().substring(0,8),phone="09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));
        var nv=NhanVien_BUS.themNhanVien(manager,"UI lễ tân "+token,phone,today.minusYears(30),true,null,ChucVu.BAC_SI);NhanVien_BUS.taoTaiKhoan(manager,nv,nv.getMaNhanVien(),token);
        bs=new SessionContext(nv.getMaNhanVien(),nv.getHoTen(),ChucVu.BAC_SI);
        String room=Sql.transaction(c->{String id="V"+token.substring(0,3);Sql.update(c,"INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)",id,"Phòng UI lễ tân "+token,nv.getMaNhanVien());return id;});
        DieuHanh_BUS.xepCa(manager,bs.getMaNhanVien(),today,TiepNhan_BUS.caLuc(LocalTime.now()),"UI",room);
        for(var row:SoThu_BUS.quayDangMo(lt).rows())SoThu_BUS.chot(new SessionContext(row.get(1),"LT",ChucVu.LE_TAN),"NV0007");
        if(SoThu_BUS.lichNhanCa(lt).rows().isEmpty())DieuHanh_BUS.xepCa(manager,lt.getMaNhanVien(),today,TiepNhan_BUS.caLuc(LocalTime.now()),"UI lễ tân");
        var patient=BenhNhan_BUS.taoHoSo(lt,"Bệnh nhân UI lễ tân "+token,today.minusYears(25),phone,null,null,null);patientId=patient.getMaBenhNhan();
        var visit=PhieuKham_BUS.lapPhieuKham(lt,patient,bs.getMaNhanVien(),room,"UI",null);HangCho_BUS.tiepNhanVaoKham(bs,visit.getMaPhieuKham());
        var service=DichVu_BUS.themDichVu(manager,"Dịch vụ UI lễ tân "+token,"300000","Test",DichVu.PhamViApDung.THEO_RANG);
        Sql.transaction(c -> Sql.update(c, "UPDATE DichVu SET donViTinh=N'Gói' WHERE maDichVu=?", service.getMaDichVu()));
        var d=new ChiDinhDichVu(visit.getMaPhieuKham(),service.getMaDichVu());d.setSoRang("11,48");d.setSoLuong(1);
        Sql.transaction(c->Sql.update(c,"INSERT GiaDichVuViTri(maDichVu,viTri,gia) VALUES(?,?,?)",service.getMaDichVu(),"48",new BigDecimal("850000")));
        for (var tooth : List.of("11","48")) {
            var line=new DieuTriRang(tooth,LieuTrinh_BUS.donGia(null,service,tooth));
            line.setTrangThai(tooth.equals("48") ? DieuTriRang.TrangThai.DANG : DieuTriRang.TrangThai.XONG);
            d.getChiTietRang().put(tooth,line);
        }
        var p=KhamBenh_BUS.layPhieuCuaToi(bs,visit.getMaPhieuKham());p.setChanDoan("Kiểm thử giao diện liên thông");
        KhamBenh_BUS.luuKham(bs,p,List.of(),List.of(d),List.of(),true,Map.of());
        hd=SoThu_BUS.hoaDonCuaPhieu(bs,visit.getMaPhieuKham());
        var slot=LocalDateTime.now().plusMinutes(10).withSecond(0).withNano(0);
        if (slot.isBefore(today.atTime(7,0))) slot=today.atTime(7,0);
        DieuHanh_BUS.hen(lt,null,patientId,bs.getMaNhanVien(),slot,slot.plusMinutes(15),"Hẹn kiểm tra sau điều trị","Đặt lịch trước");
        appointment=DieuHanh_BUS.lichHen(lt,today).rows().stream().filter(r->r.get(1).equals(patientId)).findFirst().orElseThrow().getFirst();
    }
    /**
     * Mở cửa sổ và chạy kịch bản kiểm thử lễ tân giao diện.
     * @param stage cửa sổ JavaFX của ứng dụng
     */
    public void start(Stage stage)throws Exception {
        this.stage=stage;
        var watchdog=new Thread(()->{try{Thread.sleep(180000);}catch(InterruptedException e){}System.err.println("Reception UI timed out");System.exit(2);});watchdog.setDaemon(true);watchdog.start();
        seed();main.App.session=lt;
        var loader=new FXMLLoader(main.App.class.getResource("/gui/GD_Chinh.fxml"));root=loader.load();controller=loader.getController();
        var scene=new Scene(root,1440,900);main.App.ganTheme(scene);stage.setScene(scene);stage.setTitle("Kiểm thử lễ tân — CSDL riêng");stage.show();
        later(()->{
            screen("LichHen");var appointments=current(LichPhongKhamView.class);
            ((TextField)field(appointments,"tim")).setText(patientId);root.applyCss();root.layout();var t=(TableView)field(appointments,"table");
            check(t.getItems().size()==1,"Appointment search");
            var status=(ComboBox)graphic(t,0,"Trạng thái");check(status.getItems().equals(javafx.collections.FXCollections.observableArrayList("Đặt lịch trước","Đã tới quầy","Hủy lịch")),"Exactly three status choices");
            status.setValue("Đã tới quầy");
            check(Sql.read("SELECT trangThai FROM LichHen WHERE maLich=?",appointment).rows().getFirst().getFirst().equals("DA_DEN"),"Inline arrival saved");
            capture(root,"reception-appointments");
            later(()->{var p=dialog();capture(p,"reception-appointment-editor");press(p,"Quay lại");});
            ((Button)graphic(t,0,"")).fire();
            nodes(appointments,ToggleButton.class).stream().filter(b->b.getText().equals("Tuần")).findFirst().orElseThrow().fire();
            check(!t.getItems().isEmpty(),"Week tab preserves appointment search");
            screen("LichLam");var calendar=current(LichPhongKhamView.class);
            check(calendar.lookup(".reception-calendar") instanceof GridPane,"Work schedule is calendar grid");
            check(nodes(calendar,Button.class).stream().noneMatch(b->b.getText().contains("Xếp ca")||b.getText().contains("Phân ca")),"Reception cannot assign shifts");
            check(nodes(calendar,Label.class).stream().filter(l->l.getStyleClass().contains("calendar-event")).noneMatch(l->l.getText().contains(bs.getHoTen())),"Only own schedule displayed");
            capture(root,"reception-week");
            screen("KetCa");capture(root,"reception-before-shift");
            later(()->{var p=dialog();check(nodes(p,TextField.class).isEmpty(),"Receive shift has no manual amount/name");capture(p,"reception-receive");press(p,"Xác nhận nhận ca");});press(root,"Nhận ca");
            check(!SoThu_BUS.quayDangMo(lt).rows().isEmpty(),"Receive actual assigned shift");
            screen("SoThu");var tabs=current(ThanhToanView.class);check(tabs.getTabs().size()==3,"Three disjoint payment tabs");
            var unpaid=(SoThuView)tabs.getTabs().getFirst().getContent();search(unpaid);unpaid.table.getSelectionModel().selectFirst();
            check(nodes(unpaid,DatePicker.class).isEmpty(),"No date-range fields");check(unpaid.table.getItems().size()==1,"Invoice from doctor appears");capture(root,"reception-unpaid");
            later(()->{var p=dialog();var fields=nodes(p,TextField.class);fields.getFirst().setText("200000");fields.get(1).setText("250000");
                check(nodes(p,Label.class).stream().anyMatch(l->l.getText().contains("Trả lại")),"Customer change shown");capture(p,"reception-collect");press(p,"Xác nhận thu");});
            press(unpaid,"Xem thông tin và thu tiền");check(unpaid.table.getItems().isEmpty(),"Partial leaves unpaid tab immediately");
            tabs.getSelectionModel().select(1);var debt=(SoThuView)tabs.getTabs().get(1).getContent();search(debt);debt.table.getSelectionModel().selectFirst();
            check(debt.table.getItems().size()==1,"Partial appears in debt tab");capture(root,"reception-debt");
            var cell=nodes(debt.table,TableCell.class).stream().filter(c->!c.isEmpty()&&c.getTableColumn()!=null&&c.getTableColumn().getText().equals("Còn nợ")).findFirst().orElseThrow();
            check(cell.getTextFill().equals(javafx.scene.paint.Color.web("#b91c1c")),"Debt red text, including selected row");
            var foot=nodes(debt,FlowPane.class).stream().filter(f->f.getAlignment()==javafx.geometry.Pos.CENTER_RIGHT).findFirst().orElseThrow();
            check(foot.getBoundsInParent().getMaxY()<=debt.getHeight()+1,"Right footer remains visible");
            later(()->{var p=dialog();capture(p,"reception-invoice");((Button)p.lookupButton(ButtonType.CLOSE)).fire();});press(debt,"Xem phiếu");
            later(()->{var p=dialog();nodes(p,ComboBox.class).getFirst().setValue("Chuyển khoản");press(p,"Xác nhận thu");});press(debt,"Xem thông tin và thu nợ");
            check(debt.table.getItems().isEmpty(),"Settlement leaves debt tab");tabs.getSelectionModel().select(2);
            var history=(SoThuView)tabs.getTabs().get(2).getContent();search(history);check(history.table.getItems().size()==1,"Paid history has settled invoice");capture(root,"reception-paid");
            screen("KetCa");capture(root,"reception-shift");
            later(()->{var p=dialog();check(nodes(p,TextField.class).isEmpty(),"Close shift has no manual fields");press(p,"Xác nhận chốt ca");
                check(p.lookup("#reception-form-error").isVisible(),"Cannot close without reconciliation");
                nodes(p,CheckBox.class).forEach(CheckBox::fire);
                var receiver=(ComboBox<BangNghiepVu.LuaChon>)nodes(p,ComboBox.class).getFirst();receiver.setValue(receiver.getItems().stream().filter(r->r.ma().equals("NV0007")).findFirst().orElseThrow());
                capture(p,"reception-close");press(p,"Xác nhận chốt ca");});press(root,"Đối chiếu và chốt ca");
            check(SoThu_BUS.quayDangMo(lt).rows().isEmpty(),"Closed shift locks collection");
            var shiftView=current(ChotCaView.class);nodes(shiftView,TabPane.class).getFirst().getSelectionModel().select(1);capture(root,"reception-shift-history");
            var ca=SoThu_BUS.ca(lt).rows().getFirst();check(new BigDecimal(ca.get(4)).compareTo(new BigDecimal("200000"))==0,"Cash excludes returned change");
            check(new BigDecimal(ca.get(5)).compareTo(new BigDecimal("950000"))==0,"Debt transfer attributed to current shift");
            // Verify a common smaller window retains the timetable and footer within its content.
            stage.setWidth(1280);stage.setHeight(800);root.resize(1264,761);screen("LichLam");
            var grid=(GridPane)root.lookup(".reception-calendar");
            check(grid.getChildren().stream().allMatch(n->n.getBoundsInParent().getMaxX()<=grid.getWidth()+1),"All seven days fit the weekly grid");
            capture(root,"reception-week-1280");
            root.resize(980,620);screen("LichHen");
            check(current(LichPhongKhamView.class).lookup(".table-view") instanceof TableView<?> compact && compact.getColumnResizePolicy()==TableView.UNCONSTRAINED_RESIZE_POLICY,"Compact screen keeps readable columns with horizontal scrolling");
            capture(root,"reception-appointments-980");
            main.App.session=manager;screen("LichLam");check(nodes(root,Button.class).stream().anyMatch(b->b.getText().equals("+ Phân ca")),"Manager keeps assignment controls");capture(root,"reception-manager-calendar");
            System.out.println("PASS receptionist JavaFX: real navigation, 3 inline statuses, appointment edit/week/search, read-only timetable, assigned receive shift, disjoint payment tabs, change calculation, invoice preview, red debt text, right footer, reconciliation/receiver controls and shift history");
            stage.close();Platform.exit();
        });
    }
    /**
     * Chạy kịch bản kiểm thử lễ tân giao diện.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args){launch(args);}
}
