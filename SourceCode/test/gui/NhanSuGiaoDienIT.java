package gui;
import javafx.application.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import entity.*;
import bus.*;
import dao.Sql;
import java.time.*;
import java.util.*;
import static gui.DieuTriGiaoDienIT.*;

/** Kiểm tra tìm kiếm, phân trang và cập nhật nhân sự trên JavaFX. */
public class NhanSuGiaoDienIT extends Application {
    /** Phiên quản lý dùng trong kiểm thử và phiên lễ tân dùng trong kiểm thử. */
    final SessionContext ql=new SessionContext("NV0007","QL",ChucVu.QUAN_LY),lt=new SessionContext("NV0001","LT",ChucVu.LE_TAN);
    /** Thành phần gốc của màn hình kiểm thử. */
    Parent root;
        /** Bộ điều khiển màn hình trong kịch bản kiểm thử. */
        GD_Chinh_Controller controller;
        /** Cửa sổ. */
        Stage stage;
        /** Mã định danh của bản ghi, chuỗi phân biệt dữ liệu của mỗi lần chạy kiểm thử và số điện thoại. */
        String id,token=UUID.randomUUID().toString().substring(0,8),phone="09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));
    /**
     * Mở màn hình JavaFX dùng cho bước kiểm thử tiếp theo.
     * @param name tên dùng cho thao tác
     */
    void screen(String name){controller.moFxml(name);root.applyCss();root.layout();}
    /**
     * Tìm điều khiển theo mã FXML rồi ép về kiểu cần kiểm thử.
     * @param <T> kiểu thành phần giao diện cần tìm
     * @param p thành phần giao diện gốc
     * @param id mã định danh cần tra cứu
     * @param type kiểu đối tượng cần dùng
     * @return thành phần có ID đã cho, hoặc null nếu không tìm thấy
     */
    static <T extends Node>T at(Parent p,String id,Class<T> type){return type.cast(p.lookup("#"+id));}
    /**
     * Thực hiện thao tác của dòng nhân viên đang kiểm thử.
     * @param v nhân viên giao diện
     * @param title tiêu đề hiển thị
     */
    void rowAction(NhanVienView v,String title){
        v.tim.setText(id);v.load(id);root.applyCss();root.layout();
        var box=(Parent)graphic(v.table,0,"Thao tác");nodes(box,Button.class).stream().filter(b->title.equals(b.getAccessibleText())).findFirst().orElseThrow().fire();
    }
    /**
     * Mở cửa sổ và chạy kịch bản kiểm thử nhân sử giao diện.
     * @param stage cửa sổ JavaFX của ứng dụng
     */
    public void start(Stage stage)throws Exception {
        this.stage=stage;
        check(Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_037_"),"Isolated DB only");
        var watchdog=new Thread(()->{try{Thread.sleep(180000);}catch(Exception e){}System.err.println("Staff UI timeout");System.exit(2);});watchdog.setDaemon(true);watchdog.start();
        main.App.session=ql;var loader=new FXMLLoader(main.App.class.getResource("/gui/GD_Chinh.fxml"));root=loader.load();controller=loader.getController();
        var scene=new Scene(root,1440,900);main.App.ganTheme(scene);stage.setScene(scene);stage.show();
        later(()->{
            screen("GD_QLNhanVien");var v=nodes(root,NhanVienView.class).getFirst();
            check(v.table.getItems().isEmpty(),"Staff table does not load-all without search or filter");capture(root,"staff-list");
            later(()->{
                var p=dialog();press(p,"Lưu nhân viên");check(p.lookup("#reception-form-error").isVisible(),"Required fields inline error");
                at(p,"staff-name",TextField.class).setText("Đặng Nhân Viên UI "+token);at(p,"staff-phone",TextField.class).setText(phone);
                at(p,"staff-birth",DatePicker.class).setValue(LocalDate.now().minusYears(28));at(p,"staff-role",ComboBox.class).setValue(ChucVu.BAC_SI);
                capture(p,"staff-add");press(p,"Lưu nhân viên");
            });press(v,"+ Thêm");
            id=v.table.getSelectionModel().getSelectedItem().nhanVien().getMaNhanVien();
            check(NhanVien_BUS.layTaiKhoan(ql,id)==null,"Add employee does not silently create account");
            later(()->{
                var p=dialog();at(p,"account-name",TextField.class).setText("staffui"+token);at(p,"account-password",PasswordField.class).setText("TestPassword2026");
                at(p,"account-repeat",PasswordField.class).setText("NotMatching");press(p,"Tạo tài khoản");
                check(p.lookup("#reception-form-error").isVisible(),"Repeat mismatch inline error");
                at(p,"account-repeat",PasswordField.class).setText("TestPassword2026");capture(p,"staff-create-account");press(p,"Tạo tài khoản");
            });rowAction(v,"Tạo tài khoản");
            check(TaiKhoan_BUS.dangNhap("staffui"+token,"TestPassword2026").getMaNhanVien().equals(id),"Created account login maps to employee");
            later(()->{
                var p=dialog();at(p,"account-name",TextField.class).setText("renamedui"+token);capture(p,"staff-edit-account");press(p,"Lưu tài khoản");
            });rowAction(v,"Sửa tài khoản");
            check(TaiKhoan_BUS.dangNhap("renamedui"+token,"TestPassword2026").getMaNhanVien().equals(id),"Blank password preserves login on edit");
            later(()->{var p=dialog();at(p,"staff-working",CheckBox.class).setSelected(false);capture(p,"staff-edit-employee");press(p,"Lưu nhân viên");});
            var row=v.table.getItems().getFirst();v.employee(row.nhanVien());
            check(v.xemNghi.isSelected()&&v.table.getSelectionModel().getSelectedItem().nhanVien().getMaNhanVien().equals(id),"Inactive employee remains selected after save");
            check(NhanVien_BUS.layTaiKhoan(ql,id).getTrangThai()==TrangThaiTaiKhoan.BI_KHOA,"Inactive disables login");
            v.tim.clear();v.load(null);capture(root,"staff-inactive-list");
            root.resize(980,620);root.applyCss();root.layout();capture(root,"staff-list-980");
            check(v.table.getColumnResizePolicy()==TableView.UNCONSTRAINED_RESIZE_POLICY,"Compact staff table scrolls");
            root.resize(1440,900);
            main.App.session=lt;screen("GD_QLBenhNhan");var patients=nodes(root,HoSoBenhNhanView.class).getFirst();
            var patient=BenhNhan_BUS.taoHoSo(lt,"Đỗ Ánh UI "+token,LocalDate.now().minusYears(22),phone,null,null,null);
            var criterion=at(patients,"patient-criterion",ComboBox.class);var search=at(patients,"patient-search",TextField.class);
            criterion.setValue(TiepNhan_BUS.TieuChiHoSo.HO_TEN);search.setText("do anh ui "+token);press(patients,"Tìm kiếm");
            check(patients.table.getItems().size()==1&&patients.table.getItems().getFirst().getFirst().equals(patient.getMaBenhNhan()),"Name button searches accents correctly");
            capture(root,"patient-name-search");
            criterion.setValue(TiepNhan_BUS.TieuChiHoSo.SDT);search.setText(phone);search.fireEvent(new javafx.event.ActionEvent());
            check(patients.table.getItems().size()==1,"Enter phone searches");
            capture(root,"patient-phone-search");
            search.setText("not a phone");press(patients,"Tìm kiếm");check(patients.table.getItems().isEmpty(),"Invalid search clears stale rows");
            check(nodes(patients,Label.class).stream().anyMatch(l->l.getText().contains("chữ số")),"Search validation visible");
            criterion.setValue(TiepNhan_BUS.TieuChiHoSo.MA_BENH_NHAN);search.setText(patient.getMaBenhNhan());press(patients,"Tìm kiếm");
            patients.table.getSelectionModel().selectFirst();
            check(!nodes(patients,Button.class).stream().filter(b->b.getText().equals("Chi tiết và lịch sử")).findFirst().orElseThrow().isDisabled(),"History action enabled on result");
            later(()->{var p=dialog();capture(p,"patient-history");((Button)p.lookupButton(ButtonType.CLOSE)).fire();});press(patients,"Chi tiết và lịch sử");
            criterion.setValue(TiepNhan_BUS.TieuChiHoSo.HO_TEN);
            later(()->{
                var p=dialog();var fields=nodes(p,TextField.class).stream().filter(t->!(t.getParent() instanceof DatePicker)).toList();
                fields.stream().filter(t->"Họ tên".equals(t.getPromptText())).findFirst().orElseThrow().setText("Mới UI "+token);
                fields.stream().filter(t->"Số điện thoại".equals(t.getPromptText())).findFirst().orElseThrow().setText("08"+phone.substring(2));
                nodes(p,DatePicker.class).getFirst().setValue(LocalDate.now().minusYears(20));nodes(p,ComboBox.class).getFirst().setValue("Nữ");
                later(()->{var receive=dialog();capture(receive,"patient-new-reception");press(receive,"Hủy");});
                press(p,"Lưu & Tiếp nhận khám");
            });press(patients,"+ Thêm");
            check(criterion.getValue()==TiepNhan_BUS.TieuChiHoSo.MA_BENH_NHAN,"New patient switches criterion to stable patient ID");
            check(patients.table.getItems().size()==1,"New patient remains in results");
            root.resize(980,620);root.applyCss();root.layout();capture(root,"patient-search-980");
            System.out.println("PASS staff/patient JavaFX: actual navigation; add modal validation/selection; row account create/edit; repeat validation; login/rename; employee inactive; search button/Enter/criteria; history; new profile reception; compact layouts.");
            stage.close();Platform.exit();
        });
    }
    /**
     * Chạy kịch bản kiểm thử nhân sử giao diện.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args){launch(args);}
}
