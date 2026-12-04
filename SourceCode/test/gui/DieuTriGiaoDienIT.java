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

/** Actual JavaFX controls + persistence, guarded against the live database. */
public class DieuTriGiaoDienIT extends Application {
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static <T extends Node> List<T> nodes(Parent p,Class<T> type){var list=new ArrayList<T>();if(type.isInstance(p))list.add(type.cast(p));for(var n:p.getChildrenUnmodifiable()){if(type.isInstance(n))list.add(type.cast(n));if(n instanceof Parent q)list.addAll(nodes(q,type));}return list.stream().distinct().toList();}
    static DialogPane dialog(){var p=Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot()).flatMap(x->nodes(x,DialogPane.class).stream()).reduce((a,b)->b).orElseThrow();p.applyCss();p.layout();return p;}
    static void press(Parent p,String text){nodes(p,Button.class).stream().filter(b->b.getText().equals(text)).findFirst().orElseThrow(()->new AssertionError("Missing button "+text)).fire();}
    static void later(Runnable r){Platform.runLater(()->{try{r.run();}catch(Throwable e){e.printStackTrace();System.exit(1);}});}
    static Object field(Object o,String n){try{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new RuntimeException(e);}}
    static Object invoke(Object o,String n,Object...args){try{var m=Arrays.stream(o.getClass().getDeclaredMethods()).filter(x->x.getName().equals(n)&&x.getParameterCount()==args.length).findFirst().orElseThrow();m.setAccessible(true);return m.invoke(o,args);}catch(Exception e){throw new RuntimeException(e);}}
    static TableView table(Parent p){return nodes(p,TableView.class).getFirst();}
    static Node graphic(TableView t,int index,String column){
        t.scrollTo(index);t.applyCss();t.layout();
        return nodes(t,TableCell.class).stream().filter(c->!c.isEmpty()&&c.getIndex()==index&&c.getTableColumn()!=null&&c.getTableColumn().getText().equals(column)).map(TableCell::getGraphic).filter(Objects::nonNull).findFirst().orElseThrow(()->new AssertionError("Missing cell "+column+" at "+index));
    }
    static void capture(Parent root,String name){try{
        root.applyCss();root.layout();var img=root.snapshot(null,null);int w=(int)img.getWidth(),h=(int)img.getHeight();var bi=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)bi.setRGB(x,y,img.getPixelReader().getArgb(x,y));
        javax.imageio.ImageIO.write(bi,"png",Path.of("SourceCode/target/doctor-redesign/"+name+".png").toFile());
    }catch(Exception e){throw new RuntimeException(e);}}
    Object controller;Parent root;DieuTriView view;ObservableList<ChiDinhDichVu> services;List<GhiNhanKham> findings;PhieuKham initial;SessionContext bs;DichVu service;
    void save(){invoke(controller,"luu");check(!((Boolean)field(controller,"daSua")),"Controller saved draft");}
    void choose(Runnable configure){
        later(()->{var p=dialog();nodes(p,TextField.class).getFirst().setText(service.getMaDichVu());var t=table(p);check(t.getItems().size()==1,"Procedure search");((CheckBox)graphic(t,0,"Chọn")).fire();capture(p,"procedure-chooser");later(configure);press(p,"Chọn thủ thuật");});
    }
    void addTeeth(List<String> codes,String...prices){
        choose(()->{
            var p=dialog();var t=table(p);
            later(()->{var c=dialog();nodes(c,SoDoRang.class).getFirst().setDsChon(codes);capture(c,"tooth-picker");press(c,"Chọn răng");});
            ((Button)graphic(t,0,"Răng số")).fire();
            check(t.getItems().size()==codes.size(),"One row per selected tooth");
            for(int i=0;i<prices.length;i++)((TextField)graphic(t,i,"Đơn giá từng răng")).setText(prices[i]);
            capture(p,"plan-editor");press(p,"Lưu kế hoạch");
        });invoke(view,"them",false);
    }
    public void start(Stage stage)throws Exception {
        var watchdog=new Thread(()->{try{Thread.sleep(180000);}catch(InterruptedException e){}System.err.println("UI test timed out");System.exit(2);});watchdog.setDaemon(true);watchdog.start();
        check(dao.Sql.read("SELECT DB_NAME()").rows().getFirst().getFirst().startsWith("N15_Plan_Test_037_"),"Test database only");
        var lt=new SessionContext("NV0001","LT",ChucVu.LE_TAN);var ql=new SessionContext("NV0007","QL",ChucVu.QUAN_LY);
        String token=UUID.randomUUID().toString().substring(0,8),phone="09"+String.format("%08d",new java.security.SecureRandom().nextInt(100000000));
        var nv=NhanVien_BUS.themNhanVien(ql,"Bác sĩ UI "+token,phone,LocalDate.now().minusYears(30),true,null,ChucVu.BAC_SI);NhanVien_BUS.taoTaiKhoan(ql,nv,nv.getMaNhanVien(),token);
        bs=new SessionContext(nv.getMaNhanVien(),nv.getHoTen(),ChucVu.BAC_SI);main.App.session=bs;
        String room=dao.Sql.transaction(c->{String r="U"+token.substring(0,3);dao.Sql.update(c,"INSERT PhongKham(maPhong,tenPhong,dangNhanBenh,maBacSi) VALUES(?,?,1,?)",r,"Phòng UI "+token,nv.getMaNhanVien());return r;});
        DieuHanh_BUS.xepCa(ql,nv.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(LocalTime.now()),"",room);
        var bn=BenhNhan_BUS.taoHoSo(lt,"Khách kiểm thử UI "+token,LocalDate.now().minusYears(20),phone,null,"Hồ sơ kiểm thử",null);
        initial=PhieuKham_BUS.lapPhieuKham(lt,bn,bs.getMaNhanVien(),room,"UI test",null);
        service=DichVu_BUS.danhSachDichVuDangPhucVu(bs).stream().filter(d->d.getPhamViApDung()==DichVu.PhamViApDung.THEO_RANG).findFirst().orElseThrow();
        var loader=new FXMLLoader(main.App.class.getResource("/gui/GD_KhamBenh.fxml"));root=loader.load();controller=loader.getController();
        var scene=new Scene(root,1440,900);main.App.ganTheme(scene);stage.setScene(scene);stage.setTitle("Kiểm thử giao diện bác sĩ — CSDL riêng");stage.show();
        view=(DieuTriView)field(controller,"dieuTri");services=(ObservableList<ChiDinhDichVu>)field(controller,"dsChiDinh");findings=(List<GhiNhanKham>)field(controller,"dsGhiNhan");
        later(()->{
            var queue=(TableView<PhieuKham>)field(controller,"table_danhSach");queue.getSelectionModel().selectFirst();capture(root,"queue");
            press(root,"Mời bệnh nhân vào khám");check(((PhieuKham)field(controller,"phieu")).getTrangThai()==TrangThaiPhieuKham.DANG_KHAM,"Explicit invitation");
            ((SoDoRang)field(view,"soDo")).setDsChon(List.of("11"));
            later(()->{var p=dialog();nodes(p,TextField.class).getFirst().setText("sau");var c=nodes(p,CheckBox.class).getFirst();check(c.getText().equals("Sâu răng"),"Accent insensitive condition search");c.fire();capture(p,"conditions");press(p,"Lưu tình trạng");});
            invoke(view,"chanDoanRang");check(findings.size()==1&&services.isEmpty(),"Tooth-first diagnosis without procedure");save();
            check(KhamBenh_BUS.layGhiNhan(bs,initial.getMaPhieuKham()).size()==1,"Diagnosis persisted without service");
            var plan=(TableView)field(view,"keHoach");
            choose(()->{var p=dialog();((TextField)graphic(table(p),0,"Đơn giá từng răng")).setText("310000");press(p,"Lưu kế hoạch");});
            invoke(view,"doiThuThuat",plan.getItems().getFirst());save();
            String planId=services.getFirst().getChiTietRang().get("11").getMaKeHoach();
            choose(()->press(dialog(),"Lưu kế hoạch"));invoke(view,"doiThuThuat",plan.getItems().getFirst());save();
            check(planId.equals(services.getFirst().getChiTietRang().get("11").getMaKeHoach()),"Stable plan identity after procedure edit");
            addTeeth(List.of("12","48"),"270000","850000");save();
            check(services.size()==1&&services.getFirst().getChiTietRang().size()==3,"Procedure-first multi-tooth rows");
            check(services.getFirst().getChiTietRang().get("48").getGia().compareTo(new BigDecimal("850000"))==0,"Independent persisted price");
            // Cancel staged planning and nested progress must leave the plan unchanged.
            choose(()->press(dialog(),"Hủy bỏ"));invoke(view,"them",false);check(services.getFirst().getChiTietRang().size()==3,"Cancel plan");
            later(()->{var p=dialog();addTeeth(List.of("13"),"420000");press(p,"Hủy bỏ");});invoke(view,"themNgay",(Object)null);
            check(services.getFirst().getChiTietRang().size()==3&&!((Boolean)field(controller,"daSua")),"Cancel progress rolls back nested added procedures");
            later(()->{var p=dialog();((CheckBox)graphic(table(p),0,"Chọn")).fire();nodes(p,TextArea.class).getFirst().setText("");capture(p,"progress-editor");press(p,"Lưu tiến trình");});
            invoke(view,"themNgay",(Object)null);save();
            check(services.getFirst().getThanhTien().compareTo(new BigDecimal("310000"))==0,"Only completed tooth billable");
            ((TitledPane)view.getChildren().getFirst()).setExpanded(false);capture(root,"treatment-plan");
            var tabs=(TabPane)root.lookup(".doctor-tabs");tabs.getSelectionModel().select(1);
            later(()->{
                var p=dialog();
                later(()->{var d=dialog();var drug=(ComboBox<Thuoc>)d.lookup("#cbb_thuoc");drug.getSelectionModel().selectFirst();((TextArea)d.lookup("#ta_huongDanThuoc")).setText("Hướng dẫn kiểm thử mẫu");capture(d,"quick-medication");((Button)d.lookup("#btn_ghiThuoc")).fire();});
                press(p,"+ Thêm thuốc");check(table(p).getItems().size()==1,"Quick medication added");capture(p,"prescription-editor");press(p,"Lưu đơn thuốc");
            });invoke(controller,"suaDonThuoc");
            check(KhamBenh_BUS.layThuocLichSu(bs,initial.getMaPhieuKham()).size()==1,"Prescription persisted");capture(root,"prescriptions");
            later(()->{var p=dialog();press(p,"Bỏ");press(p,"Hủy bỏ");});invoke(controller,"suaDonThuoc");
            check(KhamBenh_BUS.layThuocLichSu(bs,initial.getMaPhieuKham()).size()==1,"Cancel prescription keeps saved medication");
            later(()->{var p=dialog();var template=(ComboBox)nodes(p,ComboBox.class).getFirst();later(()->{var confirm=dialog();((Button)confirm.lookupButton(ButtonType.OK)).fire();});template.getSelectionModel().selectFirst();check(table(p).getItems().size()==1,"Reuse prescription template");press(p,"Lưu đơn thuốc");});invoke(controller,"suaDonThuoc");
            var prescription=((TableView<PhieuKham>)field(controller,"table_donThuoc")).getItems().getFirst();
            later(()->{var p=dialog();capture(p,"prescription-print");((Button)p.lookupButton(ButtonType.CLOSE)).fire();});invoke(controller,"inDon",prescription);
            // Confirmation can be canceled without completing the visit.
            later(()->press(dialog(),"Tiếp tục khám"));invoke(controller,"hoanTat");check(KhamBenh_BUS.layPhieuCuaToi(bs,initial.getMaPhieuKham()).getTrangThai()==TrangThaiPhieuKham.DANG_KHAM,"Cancel handoff");
            BigDecimal expected=SoThu_BUS.tongChuyen(bs,(PhieuKham)field(controller,"phieu"),SoThu_BUS.tachDong(services),Map.of());
            later(()->{var p=dialog();capture(p,"handoff");press(p,"Lưu và chuyển quầy");});invoke(controller,"hoanTat");
            check(KhamBenh_BUS.layPhieuCuaToi(bs,initial.getMaPhieuKham()).getTrangThai()==TrangThaiPhieuKham.HOAN_TAT,"Completed and locked");
            String invoice=SoThu_BUS.hoaDonCuaPhieu(bs,initial.getMaPhieuKham());
            BigDecimal total=SoThu_BUS.dong(lt,invoice).rows().stream().map(r->new BigDecimal(r.get(4))).reduce(BigDecimal.ZERO,BigDecimal::add);
            check(total.compareTo(expected)==0,"Dentist confirmation matches receptionist invoice");
            check(dao.Sql.read("SELECT COUNT(*) FROM HoaDon WHERE maPhieuKham=?",initial.getMaPhieuKham()).rows().getFirst().getFirst().equals("1"),"Exactly one invoice");
            System.out.println("PASS actual JavaFX FXML, queue invitation, tooth-first and procedure-first workflows, presets, separate prices, stable IDs, staged cancel, progress, prescription quick entry/template/print preview, handoff confirmation and checkout amount");
            stage.close();Platform.exit();
        });
    }
    public static void main(String[] args){launch(args);}
}
