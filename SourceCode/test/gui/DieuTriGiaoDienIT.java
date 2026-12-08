package gui;

import javafx.application.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import javafx.collections.*;
import entity.*;
import bus.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import java.nio.file.*;

/** Thao tác trên giao diện JavaFX để kiểm tra luồng khám và điều trị. */
public class DieuTriGiaoDienIT extends Application {
    /**
     * Dừng kịch bản và báo lỗi khi điều kiện kiểm tra không đạt.
     * @param ok điều kiện cần thỏa mãn
     * @param msg nội dung báo lỗi nếu kiểm thử thất bại
     */
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    /**
     * Thu thập các thành phần giao diện phù hợp với kiểu cần tìm.
     * @param <T> kiểu thành phần giao diện cần tìm
     * @param p thành phần giao diện gốc
     * @param type kiểu đối tượng cần dùng
     * @return các thành phần khớp kiểu trong cây giao diện
     */
    static <T extends Node> List<T> nodes(Parent p,Class<T> type){var list=new ArrayList<T>();if(type.isInstance(p))list.add(type.cast(p));for(var n:p.getChildrenUnmodifiable()){if(type.isInstance(n))list.add(type.cast(n));if(n instanceof Parent q)list.addAll(nodes(q,type));}return list.stream().distinct().toList();}
    /**
     * Tìm hộp thoại JavaFX đang hiển thị để thao tác.
     * @return nội dung hộp thoại
     */
    static DialogPane dialog(){var p=Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot()).flatMap(x->nodes(x,DialogPane.class).stream()).reduce((a,b)->b).orElseThrow();p.applyCss();p.layout();return p;}
    /**
     * Kích hoạt nút tương ứng trong màn hình kiểm thử.
     * @param p thành phần giao diện gốc
     * @param text nội dung văn bản
     */
    static void press(Parent p,String text){nodes(p,Button.class).stream().filter(b->b.getText().equals(text)).findFirst().orElseThrow(()->new AssertionError("Missing button "+text)).fire();}
    /**
     * Xếp bước kiểm thử vào hàng đợi của luồng JavaFX.
     * @param r thao tác cần thực hiện
     */
    static void later(Runnable r){Platform.runLater(()->{try{r.run();}catch(Throwable e){e.printStackTrace();System.exit(1);}});}
    /**
     * Đọc trường của đối tượng giao diện trong kịch bản kiểm thử.
     * @param o đối tượng cần xét
     * @param n tên trường cần đọc
     * @return đối tượng
     */
    static Object field(Object o,String n){try{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new RuntimeException(e);}}
    /**
     * Gọi phương thức của thành phần đang kiểm thử.
     * @param o đối tượng cần xét
     * @param n tên phương thức cần gọi
     * @param args đối số của phương thức được gọi
     * @return đối tượng
     */
    static Object invoke(Object o,String n,Object...args){try{var m=Arrays.stream(o.getClass().getDeclaredMethods()).filter(x->x.getName().equals(n)&&x.getParameterCount()==args.length).findFirst().orElseThrow();m.setAccessible(true);return m.invoke(o,args);}catch(Exception e){throw new RuntimeException(e);}}
    /**
     * Tìm bảng đầu tiên trong vùng giao diện cần kiểm tra.
     * @param p thành phần giao diện gốc
     * @return bảng dữ liệu
     */
    static TableView table(Parent p){return nodes(p,TableView.class).getFirst();}
    /**
     * Lấy thành phần giao diện được gắn trong ô bảng cần kiểm thử.
     * @param t bảng dữ liệu
     * @param index chỉ số của phần tử
     * @param column tên cột cần tìm
     * @return thành phần giao diện
     */
    static Node graphic(TableView t,int index,String column){
        t.scrollTo(index);t.applyCss();t.layout();
        return nodes(t,TableCell.class).stream().filter(c->!c.isEmpty()&&c.getIndex()==index&&c.getTableColumn()!=null&&c.getTableColumn().getText().equals(column)).map(TableCell::getGraphic).filter(Objects::nonNull).findFirst().orElseThrow(()->new AssertionError("Missing cell "+column+" at "+index));
    }
    /**
     * Chụp giao diện để đối chiếu kết quả kiểm thử.
     * @param root gốc
     * @param name tên dùng cho thao tác
     */
    static void capture(Parent root,String name){try{
        root.applyCss();root.layout();var img=root.snapshot(null,null);int w=(int)img.getWidth(),h=(int)img.getHeight();var bi=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)bi.setRGB(x,y,img.getPixelReader().getArgb(x,y));
        javax.imageio.ImageIO.write(bi,"png",Path.of("SourceCode/target/doctor-redesign/"+name+".png").toFile());
    }catch(Exception e){throw new RuntimeException(e);}}
    /** Bộ điều khiển màn hình trong kịch bản kiểm thử. */
    Object controller;
        /** Thành phần gốc của màn hình kiểm thử. */
        Parent root;
        /** Giao diện. */
        DieuTriView view;
        /** Danh mục dịch vụ dùng cho ca kiểm thử. */
        ObservableList<ChiDinhDichVu> services;
        /** Các ghi nhận khám dùng trong kịch bản. */
        List<GhiNhanKham> findings;
        /** Dữ liệu ban đầu để đối chiếu sau khi sửa. */
        PhieuKham initial;
        /** Bác sĩ. */
        SessionContext bs;
        /** Dịch vụ được chọn cho kịch bản. */
        DichVu service;
    /** Gọi thao tác lưu nháp và kiểm tra cờ dữ liệu chưa lưu. */
    void save(){invoke(controller,"luu");check(!((Boolean)field(controller,"daSua")),"Controller saved draft");}
    /**
     * Đếm các dòng điều trị đã hoàn thành.
     * @return số nguyên
     */
    int completedRows() {
        Parent progress = (Parent)field(view,"tienTrinh");
        return nodes(progress,TableView.class).stream().mapToInt(t -> t.getItems().size()).sum();
    }
    /**
     * Đổi trạng thái dòng điều trị trong kịch bản giao diện.
     * @param plan kế hoạch điều trị
     * @param status trạng thái được chọn
     */
    void changeStatus(TableView plan, DieuTriRang.TrangThai status) {
        changeStatus(plan,0,status);
    }
    /**
     * Tìm vị trí của dòng cần thao tác trong bảng kiểm thử.
     * @param plan kế hoạch điều trị
     * @param id mã định danh cần tra cứu
     * @return số nguyên
     */
    int findRow(TableView plan,String id) {
        for (int i=0;i<plan.getItems().size();i++)
            if (id.equals(((DieuTriRang)field(plan.getItems().get(i),"rang")).getMaKeHoach())) return i;
        throw new AssertionError("Plan ID not found: "+id);
    }
    /**
     * Đổi trạng thái dòng điều trị trong kịch bản giao diện.
     * @param plan kế hoạch điều trị
     * @param index chỉ số của phần tử
     * @param status trạng thái được chọn
     */
    void changeStatus(TableView plan,int index,DieuTriRang.TrangThai status) {
        later(() -> {
            var p = dialog();
            var select = (ComboBox<DieuTriRang.TrangThai>)nodes(p,ComboBox.class).stream()
                    .filter(box -> box.getItems().contains(status)).findFirst().orElseThrow();
            select.setValue(status);
            press(p,"Lưu tiến trình");
        });
        ((Button)graphic(plan,index,"Trạng thái")).fire();
    }
    /**
     * Chọn phần tử cần dùng trong bước kiểm thử giao diện.
     * @param configure thao tác thiết lập cho bước kiểm thử
     */
    void choose(Runnable configure){
        later(()->{var p=dialog();nodes(p,TextField.class).getFirst().setText(service.getMaDichVu());var t=table(p);check(t.getItems().size()==1,"Procedure search");((CheckBox)graphic(t,0,"Chọn")).fire();capture(p,"procedure-chooser");later(configure);press(p,"Chọn thủ thuật");});
    }
    /**
     * Chọn các răng dùng trong kịch bản điều trị.
     * @param codes các mã được chọn
     * @param prices các đơn giá tương ứng
     */
    void addTeeth(List<String> codes,String...prices){
        choose(()->{
            var p=dialog();var t=table(p);
            later(()->{var c=dialog();nodes(c,SoDoRang.class).getFirst().setDsChon(codes);capture(c,"tooth-picker");press(c,"Chọn răng");});
            ((Button)graphic(t,0,"Răng số")).fire();
            check(t.getItems().size()==codes.size(),"One row per selected tooth");
            check(t.getColumns().stream().anyMatch(col -> ((TableColumn)col).getText().equals("Giá niêm yết")), "Catalog price column");
            capture(p,"plan-editor");press(p,"Lưu kế hoạch");
        });invoke(view,"them",false);
    }
    /** Mong đợi lỗi. */
    private String expectedError;
    /**
     * Mở cửa sổ và chạy kịch bản kiểm thử điều trị giao diện.
     * @param stage cửa sổ JavaFX của ứng dụng
     */
    public void start(Stage stage)throws Exception {
        Window.getWindows().addListener((javafx.collections.ListChangeListener<Window>) change -> {
            while(change.next()) for (var w : change.getAddedSubList()) {
                if (!(w instanceof Stage dialogStage)) continue;
                Platform.runLater(() -> {
                    if (!dialogStage.isShowing() || dialogStage.getScene()==null) return;
                    var root=dialogStage.getScene().getRoot();
                    for (var pane : nodes(root,DialogPane.class)) {
                        if (!pane.getStyleClass().contains("error")) continue;
                        var message=((Label)pane.getContent()).getText();
                        if (expectedError!=null && message.contains(expectedError)) {
                            expectedError=null;
                            ((Button)pane.lookupButton(ButtonType.OK)).fire();
                            return;
                        }
                        System.err.println("Unexpected error dialog: "+message);
                        System.exit(1);
                    }
                });
            }
        });
        var watchdog=new Thread(()->{try{Thread.sleep(180000);}catch(InterruptedException e){}System.err.println("UI test timed out");System.exit(2);});watchdog.setDaemon(true);watchdog.start();
        check(dao.Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_037_"),"Test database only");
        var lt=new SessionContext("NV0001","LT",ChucVu.LE_TAN);var ql=new SessionContext("NV0007","QL",ChucVu.QUAN_LY);
        String token=UUID.randomUUID().toString().substring(0,8),phone="09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));
        var nv=NhanVien_BUS.themNhanVien(ql,"Bác sĩ UI "+token,phone,LocalDate.now().minusYears(30),true,null,ChucVu.BAC_SI);NhanVien_BUS.taoTaiKhoan(ql,nv,nv.getMaNhanVien(),token);
        bs=new SessionContext(nv.getMaNhanVien(),nv.getHoTen(),ChucVu.BAC_SI);main.App.session=bs;
        String room=dao.Sql.transaction(c->{String r="U"+token.substring(0,3);dao.Sql.update(c,"INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)",r,"Phòng UI "+token,nv.getMaNhanVien());return r;});
        DieuHanh_BUS.xepCa(ql,nv.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(LocalTime.now()),"",room);
        var bn=BenhNhan_BUS.taoHoSo(lt,"Khách kiểm thử UI "+token,LocalDate.now().minusYears(20),phone,null,"Hồ sơ kiểm thử","Penicillin");
        initial=PhieuKham_BUS.lapPhieuKham(lt,bn,bs.getMaNhanVien(),room,"UI test",null);
        service=DichVu_BUS.themDichVu(ql,"Thủ thuật UI "+token,"310000","Demo",DichVu.PhamViApDung.THEO_RANG);
        dao.Sql.transaction(c->dao.Sql.update(c,"INSERT GiaDichVuViTri(maDichVu,viTri,gia) VALUES(?,'12',270000),(?,'48',850000),(?,'14',335000)",service.getMaDichVu(),service.getMaDichVu(),service.getMaDichVu()));
        for (var user : List.of(lt,bs,ql)) {
            main.App.session=user;
            var shellLoader=new FXMLLoader(main.App.class.getResource("/gui/GD_Chinh.fxml"));
            Parent shell=shellLoader.load();
            var nav=(Map<String,Button>)field(shellLoader.getController(),"nutMap");
            String expected=switch (user.getChucVu()) {
                case LE_TAN -> "GD_QLBenhNhan";
                case BAC_SI -> "GD_KhamBenh";
                case QUAN_LY -> "ThuChi";
            };
            check(nav.get(expected).getStyleClass().contains("active"),"Original landing screen for "+user.getChucVu());
            check(!nav.containsKey("GD_TongQuan"),"Original navigation");
            var homeScene=new Scene(shell,1440,900);
            main.App.ganTheme(homeScene);
            stage.setScene(homeScene);
            stage.show();
            check(!nodes(shell,TableView.class).isEmpty(),"Role workspace contains its original table");
            capture(shell,"home-"+user.getChucVu().name());
        }
        main.App.session=bs;
        var loader=new FXMLLoader(main.App.class.getResource("/gui/GD_KhamBenh.fxml"));root=loader.load();controller=loader.getController();
        var scene=new Scene(root,1440,900);main.App.ganTheme(scene);stage.setScene(scene);stage.setTitle("Kiểm thử giao diện bác sĩ — CSDL riêng");stage.show();
        view=(DieuTriView)field(controller,"dieuTri");services=(ObservableList<ChiDinhDichVu>)field(controller,"dsChiDinh");findings=(List<GhiNhanKham>)field(controller,"dsGhiNhan");
        later(()->{
            var queue=(TableView<PhieuKham>)field(controller,"table_danhSach");queue.getSelectionModel().selectFirst();capture(root,"queue");
            check(nodes(root,Button.class).stream().noneMatch(b->"Cập nhật nhiều thủ thuật".equals(b.getText())),"No duplicate progress button");
            check(nodes(root,Button.class).stream().filter(b->"Chọn liệu trình".equals(b.getText())).allMatch(Button::isDisabled),"Read-only queue actions");
            check(queue.getColumns().stream().map(TableColumn::getText).toList().equals(List.of("STT","Bệnh nhân","Trạng thái")),"Separate queue columns");
            var allergy = (Label)root.lookup("#lb_diUng");
            var warning = javafx.css.PseudoClass.getPseudoClass("warning");
            check(allergy.getText().contains("Penicillin") && allergy.getPseudoClassStates().contains(warning),"Allergy warning on load");
            press(root,"Mời bệnh nhân vào khám");check(((PhieuKham)field(controller,"phieu")).getTrangThai()==TrangThaiPhieuKham.DANG_KHAM,"Explicit invitation");
            check(((Button)field(view,"tiepKeHoach")).isDisabled(),"No previous plan for a new patient");
            later(() -> {
                var p = dialog();
                nodes(p,TextArea.class).get(1).setText("Không có dị ứng");
                press(p,"Ghi nhận");
            });
            press(root,"Thông tin khám");
            check(allergy.getPseudoClassStates().contains(warning) && allergy.getText().contains("Penicillin")
                    && allergy.getText().contains("Không có dị ứng"),"Visit note preserves allergy history");
            press(root,"☰ Bệnh nhân");
            root.applyCss();
            root.layout();
            var activeBadge=(Label)graphic(queue,0,"Trạng thái");
            for (var badge : List.of(activeBadge,(Label)root.lookup("#lb_trangThai")))
                check(badge.getBackground().getFills().getFirst().getFill().equals(javafx.scene.paint.Color.web("#ffdfaa")),"Active visit warning color");
            capture(root,"queue-active");
            press(root,"☰ Bệnh nhân");
            later(()->{
                var d=dialog();var choice=(ComboBox<DichVu>)nodes(d,ComboBox.class).getFirst();
                var sample=choice.getItems().stream().filter(dv->dv.getMaDichVu().equals("DV0902")).findFirst().orElseThrow();
                choice.setValue(sample);
                check(nodes(d,Label.class).stream().anyMatch(l->l.getText().contains("mão tạm")),"New template shows stage details");
                capture(d,"courses");press(d,"Hủy bỏ");
            });press(root,"Chọn liệu trình");
            ((SoDoRang)field(view,"soDo")).setDsChon(List.of("11"));
            later(()->{var p=dialog();nodes(p,TextField.class).getFirst().setText("sau");var c=nodes(p,CheckBox.class).getFirst();check(c.getText().equals("Sâu răng"),"Accent insensitive condition search");c.fire();capture(p,"conditions");press(p,"Lưu tình trạng");});
            invoke(view,"chanDoanRang");check(findings.size()==1&&services.isEmpty(),"Tooth-first diagnosis without procedure");save();
            check(KhamBenh_BUS.layGhiNhan(bs,initial.getMaPhieuKham()).size()==1,"Diagnosis persisted without service");
            var plan=(TableView)field(view,"keHoach");
            choose(()->{var p=dialog();press(p,"Lưu kế hoạch");});
            invoke(view,"doiThuThuat",plan.getItems().getFirst());save();
            String planId=services.getFirst().getChiTietRang().get("11").getMaKeHoach();
            choose(()->press(dialog(),"Lưu kế hoạch"));invoke(view,"doiThuThuat",plan.getItems().getFirst());save();
            check(planId.equals(services.getFirst().getChiTietRang().get("11").getMaKeHoach()),"Stable plan identity after procedure edit");
            addTeeth(List.of("12","48"),"270000","850000");save();
            check(services.size()==1&&services.getFirst().getChiTietRang().size()==3,"Procedure-first multi-tooth rows");
            check(services.getFirst().getChiTietRang().get("48").getGia().compareTo(new BigDecimal("850000"))==0,"Independent persisted price");
            // Cancel staged planning and nested progress must leave the plan unchanged.
            choose(()->press(dialog(),"Hủy bỏ"));invoke(view,"them",false);check(services.getFirst().getChiTietRang().size()==3,"Cancel plan");
            later(()->{var p=dialog();addTeeth(List.of("13"),"420000");press(p,"Hủy bỏ");});((Button)graphic(plan,0,"Trạng thái")).fire();
            check(services.getFirst().getChiTietRang().size()==3&&!((Boolean)field(controller,"daSua")),"Cancel progress rolls back nested added procedures");
            later(()->{var p=dialog();check(((CheckBox)graphic(table(p),0,"Chọn")).isSelected(),"Clicked row selected");nodes(p,TextArea.class).getFirst().setText("");capture(p,"progress-editor");press(p,"Lưu tiến trình");});
            ((Button)graphic(plan,0,"Trạng thái")).fire();save();
            check(services.getFirst().getThanhTien().compareTo(new BigDecimal("310000"))==0,"Only completed tooth billable");
            check(completedRows()==1,"Completed procedure shown once");
            changeStatus(plan,DieuTriRang.TrangThai.DANG);
            check(completedRows()==0,"Reopened procedure disappears immediately");
            save();
            check(completedRows()==0,"Reopened procedure stays hidden after reload");
            changeStatus(plan,DieuTriRang.TrangThai.CHO);
            check(completedRows()==0,"Pending procedure is hidden");
            changeStatus(plan,DieuTriRang.TrangThai.XONG);
            save();
            check(completedRows()==1 && services.getFirst().getChiTietRang().get("11").getTienTrinh().size()>=4,
                    "Latest completion only, with stored history preserved");
            changeStatus(plan,DieuTriRang.TrangThai.DANG);
            save();
            later(()->{
                var editor=dialog();
                later(()->{var picker=dialog();nodes(picker,SoDoRang.class).getFirst().setDsChon(List.of("12"));press(picker,"Chọn răng");});
                ((Button)graphic(table(editor),0,"Răng số")).fire();
                expectedError="Đã có thủ thuật này";
                press(editor,"Lưu kế hoạch");
                check(expectedError==null,"Cannot overwrite another plan row");
                press(editor,"Hủy bỏ");
            });
            ((Button)graphic(plan,0,"Răng số")).fire();
            check(!((Boolean)field(controller,"daSua")) && services.getFirst().getChiTietRang().size()==3,
                    "Canceled tooth correction preserves all rows");
            var events=List.copyOf(services.getFirst().getChiTietRang().get("11").getTienTrinh());
            later(()->{
                var p=dialog();var t=table(p);
                later(()->{var c=dialog();nodes(c,SoDoRang.class).getFirst().setDsChon(List.of("14"));press(c,"Chọn răng");});
                ((Button)graphic(t,0,"Răng số")).fire();
                press(p,"Lưu kế hoạch");
            });
            ((Button)graphic(plan,0,"Răng số")).fire();
            save();
            var moved=services.getFirst().getChiTietRang().get("14");
            check(moved!=null && moved.getGia().compareTo(new BigDecimal("335000"))==0 && moved.getMaKeHoach().equals(planId) && moved.getTienTrinh().equals(events),"Saved tooth change preserves progress");
            check(moved.getTrangThai()==DieuTriRang.TrangThai.DANG && completedRows()==0,"Editing active line keeps it out of completed progress");
            check(findings.getFirst().getDsRang().equals(Set.of("11")) && services.getFirst().getDsGhiNhan().isEmpty(),
                    "Tooth correction preserves the original chart finding without linking it to the new tooth");
            service=DichVu_BUS.themDichVu(ql,"Dịch vụ thay thế "+token,"460000","Demo",DichVu.PhamViApDung.THEO_RANG);
            int row=findRow(plan,planId);
            choose(()->press(dialog(),"Lưu kế hoạch"));
            ((Button)graphic(plan,row,"Tên thủ thuật")).fire();
            save();
            var updated=services.stream().filter(d->d.getMaDichVu().equals(service.getMaDichVu())).findFirst().orElseThrow().getChiTietRang().get("14");
            check(updated.getMaKeHoach().equals(planId) && updated.getTienTrinh().equals(events)
                    && updated.getTrangThai()==DieuTriRang.TrangThai.DANG && updated.getGia().compareTo(new BigDecimal("460000"))==0
                    && completedRows()==0,"Edited procedure, price and history after reload");
            int newIndex=findRow(plan,planId);
            later(()->{var p=dialog();nodes(p,CheckBox.class).stream().filter(b->"Mẻ răng".equals(b.getText())).findFirst().orElseThrow().fire();press(p,"Lưu tình trạng");});
            ((Button)graphic(plan,newIndex,"Tình trạng răng")).fire();
            save();
            check(KhamBenh_BUS.layChiDinhCuaToi(bs,initial.getMaPhieuKham()).stream().filter(d->d.getMaDichVu().equals(service.getMaDichVu())).findFirst().orElseThrow()
                    .getChiTietRang().get("14").getTinhTrang().contains("Mẻ răng"),"Edited condition persists on the new tooth");
            changeStatus(plan,findRow(plan,planId),DieuTriRang.TrangThai.XONG);
            save();
            ((TitledPane)view.getChildren().getFirst()).setExpanded(false);capture(root,"treatment-plan");
            var tabs=(TabPane)root.lookup(".doctor-tabs");check(tabs.getTabs().size()==2,"History has a single navigation entry");tabs.getSelectionModel().select(1);
            later(()->{
                var p=dialog();
                later(()->{var d=dialog();var drug=(ComboBox<Thuoc>)d.lookup("#cbb_thuoc");drug.getSelectionModel().selectFirst();
                    var route=(ComboBox<String>)d.lookup("#cbb_duongDung");
                    route.getEditor().setText("Đường dùng thử");
                    check(route.getEditor().getBorder()==null || route.getEditor().getBorder().getStrokes().stream().allMatch(x -> x.getWidths().getTop()==0),"Single route border");
                    ((TextArea)d.lookup("#ta_huongDanThuoc")).setText("Hướng dẫn kiểm thử mẫu");capture(d,"quick-medication");((Button)d.lookup("#btn_ghiThuoc")).fire();});
                press(p,"+ Thêm thuốc");check(table(p).getItems().size()==1,"Quick medication added");capture(p,"prescription-editor");press(p,"Lưu đơn thuốc");
            });invoke(controller,"suaDonThuoc");
            check("Đường dùng thử".equals(KhamBenh_BUS.layThuocLichSu(bs,initial.getMaPhieuKham()).getFirst().getDuongDung()),"Custom route persists");capture(root,"prescriptions");
            later(()->{var p=dialog();press(p,"Bỏ");press(p,"Hủy bỏ");});invoke(controller,"suaDonThuoc");
            check(KhamBenh_BUS.layThuocLichSu(bs,initial.getMaPhieuKham()).size()==1,"Cancel prescription keeps saved medication");
            later(()->{var p=dialog();var template=(ComboBox)nodes(p,ComboBox.class).getFirst();later(()->{var confirm=dialog();((Button)confirm.lookupButton(ButtonType.OK)).fire();});template.getSelectionModel().selectFirst();check(table(p).getItems().size()==1,"Reuse prescription template");press(p,"Lưu đơn thuốc");});invoke(controller,"suaDonThuoc");

            later(()->{var p=dialog();capture(p,"prescription-print");((Button)p.lookupButton(ButtonType.CLOSE)).fire();});press(root,"In đơn thuốc");
            later(()->{var p=dialog();var frame=(javafx.scene.layout.Pane)p.lookup(".print-viewport");
                var page=frame.getChildren().getFirst();
                var paper=page.getBoundsInParent();
                check(paper.getMinX()>=0 && paper.getMinY()>=0 && paper.getMaxX()<=frame.getWidth()+1 && paper.getMaxY()<=frame.getHeight()+1
                        && paper.getHeight()>frame.getHeight()*.94,"Full A4 on opening");
                p.layout();
                check(paper.equals(page.getBoundsInParent()),"Stable scale after layout");capture(p,"clinical-print");((Button)p.lookupButton(ButtonType.CLOSE)).fire();});press(root,"In phiếu khám");
            var longForm=KhamBenh_BUS.layPhieuLichSu(bs,initial.getMaPhieuKham());
            longForm.setDanDo("Nội dung nhiều trang để kiểm tra ngắt dòng. ".repeat(500)+"Hết lời dặn.");
            later(()->{
                var p=dialog();var pages=nodes(p,Pagination.class).getFirst();
                check(pages.getPageCount()>1,"Long prescription paginates");
                pages.setCurrentPageIndex(pages.getPageCount()-1);
                ((Button)p.lookupButton(ButtonType.CLOSE)).fire();
            });
            PhieuYTeView.donThuoc(stage,longForm,bn,KhamBenh_BUS.layThuocLichSu(bs,initial.getMaPhieuKham()));
            // Old saved plans may have a final state without an event, date or performer.
            var legacyService=new ChiDinhDichVu(initial.getMaPhieuKham(), service.getMaDichVu());
            legacyService.setDichVu(service);
            var legacy=new DieuTriRang("28",BigDecimal.TEN);
            legacy.setTrangThai(DieuTriRang.TrangThai.XONG);
            legacyService.getChiTietRang().put("28",legacy);
            services.add(legacyService);
            invoke(view,"hien");
            check(completedRows()==2 && legacy.getTienTrinh().isEmpty(),"Legacy completion displayed without manufacturing an event");
            services.removeLast();
            invoke(view,"hien");
            // Confirmation can be canceled without completing the visit.
            later(()->press(dialog(),"Tiếp tục khám"));invoke(controller,"hoanTat");check(KhamBenh_BUS.layPhieuCuaToi(bs,initial.getMaPhieuKham()).getTrangThai()==TrangThaiPhieuKham.DANG_KHAM,"Cancel handoff");
            BigDecimal expected=SoThu_BUS.tongChuyen(bs,(PhieuKham)field(controller,"phieu"),SoThu_BUS.tachDong(services),Map.of());
            later(()->{var p=dialog();capture(p,"handoff");press(p,"Lưu và chuyển quầy");});invoke(controller,"hoanTat");
            check(KhamBenh_BUS.layPhieuCuaToi(bs,initial.getMaPhieuKham()).getTrangThai()==TrangThaiPhieuKham.HOAN_TAT,"Completed and locked");
            check(queue.getItems().stream().noneMatch(v -> v.getMaPhieuKham().equals(initial.getMaPhieuKham())),"Completed visit removed from queue");
            try {
                var historyLoader = new FXMLLoader(main.App.class.getResource("/gui/GD_LichSuKham.fxml"));
                Parent history = historyLoader.load();
                stage.getScene().setRoot(history);
                var historyTable=(TableView<PhieuKham>)history.lookup("#table_lichSu");
                check(historyTable.getItems().isEmpty() && !history.lookup("#pn_chiTiet").isManaged(),"History starts empty");
                capture(history,"history-empty");
                var search=(TextField)history.lookup("#txt_tim");
                search.setText(initial.getMaPhieuKham());
                invoke(historyLoader.getController(),"loc");
                check(historyTable.getItems().stream().anyMatch(v -> v.getMaPhieuKham().equals(initial.getMaPhieuKham())),"Completed visit loaded on history entry");
                check(nodes(history,Button.class).stream().noneMatch(b -> "In phiếu khám".equals(b.getText())),"No duplicate print action in history");
                capture(history,"history");
                search.clear();
                var from=(DatePicker)history.lookup("#dp_tuNgay");
                var to=(DatePicker)history.lookup("#dp_denNgay");
                from.setValue(LocalDate.now()); to.setValue(LocalDate.now());
                invoke(historyLoader.getController(),"loc");
                check(!historyTable.getItems().isEmpty() && historyTable.getItems().stream().allMatch(p->LocalDate.now().equals(p.getNgayKham())),"Date-only history search");
                from.setValue(null); to.setValue(null);
                search.setText("no-match-"+token);
                invoke(historyLoader.getController(),"loc");
                check(historyTable.getItems().isEmpty() && !history.lookup("#pn_chiTiet").isManaged(),"No stale history details");
                search.clear();
                invoke(historyLoader.getController(),"loc");
                check(historyTable.getItems().isEmpty() && !history.lookup("#pn_chiTiet").isManaged(),"Blank search keeps history empty");
            } catch (java.io.IOException ex) { throw new AssertionError(ex); }
            String invoice=SoThu_BUS.hoaDonCuaPhieu(bs,initial.getMaPhieuKham());
            BigDecimal total=SoThu_BUS.dong(lt,invoice).rows().stream().map(r->new BigDecimal(r.get(4))).reduce(BigDecimal.ZERO,BigDecimal::add);
            check(total.compareTo(expected)==0,"Dentist confirmation matches receptionist invoice");
            check(dao.Sql.read("SELECT COUNT(*) FROM HoaDon WHERE maPhieuKham=?",initial.getMaPhieuKham()).rows().getFirst().getFirst().equals("1"),"Exactly one invoice");
            var next = PhieuKham_BUS.lapPhieuKham(lt,bn,bs.getMaNhanVien(),room,"Tái khám kiểm thử",null);
            invoke(controller,"taiLai");
            queue.getSelectionModel().selectFirst();
            invoke(controller,"batDauKham");
            var resume=(Button)field(view,"tiepKeHoach");
            check(!resume.isDisabled(),"Previous unfinished procedures available");
            resume.fire();
            check(resume.isDisabled() && services.getFirst().getChiTietRang().keySet().equals(Set.of("12","48")),
                    "Only unfinished teeth imported once");
            save();
            check(resume.isDisabled() && KhamBenh_BUS.layChiDinhCuaToi(bs,next.getMaPhieuKham()).size()==1,"Resume state survives save");
            System.out.println("PASS history, queue, allergy, status reversals, legacy plans, continuing plans, full-page preview and custom drug route");
            System.out.println("PASS actual JavaFX FXML, queue invitation, tooth-first and procedure-first workflows, presets, separate prices, stable IDs, staged cancel, progress, prescription quick entry/template/print preview, handoff confirmation and checkout amount");
            stage.close();Platform.exit();
        });
    }
    /**
     * Chạy kịch bản kiểm thử điều trị giao diện.
     * @param args tham số dòng lệnh
     */
    public static void main(String[] args){launch(args);}
}
