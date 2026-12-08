package gui;

import bus.*;
import dao.Sql;
import entity.*;
import javafx.fxml.FXML;
import javafx.collections.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import main.App;
import util.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;

public class GD_KhamBenh_Controller {
    @FXML private BorderPane pn_noiDung,pn_chiTiet;
    @FXML private VBox pn_danhSach,pn_dieuTri;
    @FXML private TableView<PhieuKham> table_danhSach,table_donThuoc,table_lichSu;
    @FXML private Label lb_bn,lb_thongTin,lb_trangThai,lb_daLuu,lb_hangCho,lb_diUng;
    @FXML private Button btn_luu,btn_hoanTat,btn_batDau,btn_donThuoc,btn_thongTin,btn_lichHen;
    @FXML private DatePicker dp_ngay;
    @FXML private TextArea ta_chanDoan,ta_danDo,ta_lichSu;
    private final List<GhiNhanKham> dsGhiNhan=new ArrayList<>();
    private final ObservableList<ChiDinhDichVu> dsChiDinh=FXCollections.observableArrayList();
    private final List<ChiTietCapThuoc> dsThuoc=new ArrayList<>();
    private PhieuKham phieu;
    private DieuTriView dieuTri;
    private boolean dangNap,daSua;
    private int trangLichSu,trangDonThuoc;
    private Window owner(){return pn_chiTiet.getScene().getWindow();}
    private boolean duocSua(){return phieu!=null&&phieu.getTrangThai()==TrangThaiPhieuKham.DANG_KHAM;}
    private void dirty(){if(!dangNap&&duocSua()){daSua=true;lb_daLuu.setText("Có thay đổi chưa lưu");}}
    public boolean choPhepRoi(){return !daSua||AlertUtil.xacNhan("Các thay đổi chưa được lưu. Rời phiếu khám này?");}
    @FXML private void initialize(){
        BacSiUI.table(table_danhSach,"Chưa có phiếu. Kiểm tra lịch trực và phiếu tiếp nhận của lễ tân.");table_danhSach.setFixedCellSize(96);
        BacSiDialog.cot(table_danhSach,"STT",p->Integer.toString(p.getSoThuTu()),45);
        BacSiDialog.cot(table_danhSach,"Bệnh nhân / mã phiếu",p->p.getTenBenhNhan()+"\n"+p.getMaBenhNhan()+"\n"+p.getMaPhieuKham(),210);
        table_danhSach.getSelectionModel().selectedItemProperty().addListener((o,old,p)->{
            if(dangNap||p==null)return;if(!choPhepRoi()){dangNap=true;table_danhSach.getSelectionModel().select(old);dangNap=false;return;}thucHien(()->napPhieu(p.getMaPhieuKham()));
        });
        BacSiUI.table(table_donThuoc,"Chưa có đơn thuốc. Thêm đơn thuốc cho lượt khám đang thực hiện.");
        BacSiDialog.cot(table_donThuoc,"Ngày điều trị",p->FormatUtil.ngay(p.getNgayKham()),120);
        BacSiDialog.cot(table_donThuoc,"Mã đơn thuốc",p->"DT-"+p.getMaPhieuKham(),190);
        BacSiDialog.cot(table_donThuoc,"Tên đơn thuốc",p->Objects.toString(p.getTenDonThuoc(),"Đơn thuốc theo lượt khám"),280);
        BacSiDialog.cot(table_donThuoc,"Bác sĩ kê đơn",PhieuKham::getTenBacSi,170);
        BacSiUI.actions(table_donThuoc,"Thao tác",195,p->{
            var print=BacSiUI.link("Xem / in",()->inDon(p));var edit=BacSiUI.link("Sửa",this::suaDonThuoc);var del=BacSiUI.link("Bỏ",this::xoaDonThuoc);
            boolean enabled=duocSua()&&phieu.getMaPhieuKham().equals(p.getMaPhieuKham());edit.setDisable(!enabled);del.setDisable(!enabled);return new HBox(4,print,edit,del);
        });
        BacSiUI.table(table_lichSu,"Chưa có lịch sử khám");
        BacSiDialog.cot(table_lichSu,"Ngày khám",p->FormatUtil.ngay(p.getNgayKham()),110);
        BacSiDialog.cot(table_lichSu,"Mã phiếu",PhieuKham::getMaPhieuKham,180);
        BacSiDialog.cot(table_lichSu,"Bác sĩ",PhieuKham::getTenBacSi,180);
        BacSiDialog.cot(table_lichSu,"Chẩn đoán",PhieuKham::getChanDoan,350);
        table_lichSu.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(b!=null)thucHien(()->ta_lichSu.setText(chiTiet(b)));});
        ta_chanDoan.textProperty().addListener((o,a,b)->dirty());ta_danDo.textProperty().addListener((o,a,b)->dirty());
        BacSiDialog.dinhDangNgay(dp_ngay);dp_ngay.setValue(LocalDate.now());
        dieuTri=new DieuTriView(dsChiDinh,dsGhiNhan,this::dirty);pn_dieuTri.getChildren().setAll(dieuTri);
        pn_chiTiet.setOnKeyPressed(e->{if(e.isControlDown()&&e.getCode()==javafx.scene.input.KeyCode.S){luu();e.consume();}});
        taiLai();
    }
    @FXML private void doiDanhSach(){pn_noiDung.setLeft(pn_noiDung.getLeft()==null?pn_danhSach:null);}
    /** Nạp danh sách khám của bác sĩ theo ngày đang chọn. */
    @FXML private void taiLai(){if(!choPhepRoi())return;thucHien(()->{
        dangNap=true;try{var day=BangNghiepVu.date(dp_ngay);table_danhSach.getItems().setAll(KhamBenh_BUS.danhSachKhamCuaToi(App.session,day));
            phieu=null;daSua=false;pn_chiTiet.setDisable(true);btn_batDau.setDisable(true);lb_bn.setText("Chọn bệnh nhân để bắt đầu khám");lb_thongTin.setText("Danh sách theo thứ tự tiếp nhận của lễ tân");lb_trangThai.setText("");lb_daLuu.setText("");
            boolean shift=!Sql.read("SELECT 1 FROM LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",App.session.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(LocalTime.now())).rows().isEmpty();
            lb_hangCho.setText(table_danhSach.getItems().size()+" phiếu · "+(shift?"Đã có lịch trực hiện tại":"Chưa phân ca hiện tại"));
        }finally{dangNap=false;}
    });}
    @FXML private void caDangMo(){if(!choPhepRoi())return;thucHien(()->{
        var rows=Sql.read("SELECT TOP 1 maPhieuKham,ngayKham FROM PhieuKham WHERE maNhanVien=? AND trangThai='DANG_KHAM' ORDER BY ngayKham,thoiDiemTiepNhan",App.session.getMaNhanVien()).rows();
        if(rows.isEmpty())throw new IllegalArgumentException("Bạn không có ca đang khám.");dp_ngay.setValue(LocalDate.parse(rows.getFirst().get(1)));taiLai();
        table_danhSach.getItems().stream().filter(p->p.getMaPhieuKham().equals(rows.getFirst().getFirst())).findFirst().ifPresent(table_danhSach.getSelectionModel()::select);
    });}
    private void napPhieu(String id){dangNap=true;try{
        phieu=KhamBenh_BUS.layPhieuCuaToi(App.session,id);var bn=KhamBenh_BUS.layBenhNhan(App.session,phieu.getMaBenhNhan());
        lb_bn.setText(bn.getHoTen()+"   ·   "+bn.getMaBenhNhan());lb_thongTin.setText("Phiếu "+id+"   ·   "+FormatUtil.ngay(phieu.getNgayKham())+"   ·   "+phieu.getTenPhong()+"   ·   Bác sĩ "+phieu.getTenBacSi());
        lb_trangThai.setText(phieu.getTrangThai().toString());lb_diUng.setText("Dị ứng: "+Objects.toString(phieu.getDiUngTaiLanKham(),Objects.toString(bn.getTienSuDiUng(),"Chưa khai thác")));
        dsGhiNhan.clear();dsGhiNhan.addAll(KhamBenh_BUS.layGhiNhan(App.session,id));dsChiDinh.setAll(KhamBenh_BUS.layChiDinhCuaToi(App.session,id));
        for(var d:dsChiDinh)d.setDsGhiNhan(d.getDsGhiNhan().stream().map(ref->dsGhiNhan.stream().filter(g->Objects.equals(g.getMaGhiNhan(),ref.getMaGhiNhan())).findFirst().orElse(ref)).toList());
        dsThuoc.clear();dsThuoc.addAll(KhamBenh_BUS.layThuocCapCuaToi(App.session,id));ta_chanDoan.setText(Objects.toString(phieu.getChanDoan(),""));ta_danDo.setText(Objects.toString(phieu.getDanDo(),""));
        dieuTri.nap(phieu);pn_chiTiet.setDisable(false);ta_chanDoan.setEditable(duocSua());ta_danDo.setEditable(duocSua());
        for(var b:List.of(btn_luu,btn_hoanTat,btn_donThuoc,btn_thongTin,btn_lichHen))b.setDisable(!duocSua());
        btn_batDau.setDisable(phieu.getTrangThai()!=TrangThaiPhieuKham.CHO_KHAM||!phieu.getNgayKham().equals(LocalDate.now()));
        trangLichSu=0;trangDonThuoc=0;taiLichSu();taiDonThuoc();daSua=false;lb_daLuu.setText(duocSua()?"Đang khám · Có thể chỉnh sửa":"Chờ nhận khám · Chỉ xem");
    }finally{dangNap=false;}}
    /** Mời bệnh nhân đang chọn và mở phiếu sau khi chuyển trạng thái thành công. */
    @FXML private void batDauKham(){var p=table_danhSach.getSelectionModel().getSelectedItem();if(p==null||!choPhepRoi())return;thucHien(()->{HangCho_BUS.tiepNhanVaoKham(App.session,p.getMaPhieuKham());p.setTrangThai(TrangThaiPhieuKham.DANG_KHAM);napPhieu(p.getMaPhieuKham());table_danhSach.refresh();pn_noiDung.setLeft(null);});}
    private void syncInput(){
        var diagnosis=ta_chanDoan.getText().trim();if(diagnosis.isBlank()){
            var parts=new LinkedHashSet<String>();for(var g:dsGhiNhan)if(g.getChanDoan()!=null&&!g.getChanDoan().isBlank())parts.add(g.getChanDoan());
            dsChiDinh.stream().flatMap(d->d.getChiTietRang().values().stream()).map(DieuTriRang::getTinhTrang).filter(t->t!=null&&!t.isBlank()).forEach(parts::add);diagnosis=String.join("; ",parts);
        }phieu.setChanDoan(diagnosis);phieu.setDanDo(ta_danDo.getText());
    }
    @FXML private void luu(){thucHien(()->luuPhieu(false));}
    @FXML private void hoanTat(){thucHien(()->luuPhieu(true));}
    /**
     * Lưu kết quả khám. Khi kết thúc lượt, bác sĩ xác nhận khoản chuyển thu trước khi gửi phiếu sang lễ tân.
     * @param finish true khi hoàn tất lượt khám, false khi lưu để tiếp tục khám
     * @return true nếu đã lưu phiếu thành công
     */
    private boolean luuPhieu(boolean finish){
        if(!duocSua())return false;syncInput();BigDecimal total=null;
        if(finish){var lines=SoThu_BUS.tachDong(dsChiDinh);total=SoThu_BUS.tongChuyen(App.session,phieu,lines,Map.of());
            var ok=new ButtonType("Lưu và chuyển quầy",ButtonBar.ButtonData.OK_DONE);var back=new ButtonType("Tiếp tục khám",ButtonBar.ButtonData.CANCEL_CLOSE);
            var alert=new Alert(Alert.AlertType.CONFIRMATION,phieu.getTenBenhNhan()+" · "+phieu.getMaBenhNhan()+"\nPhiếu "+phieu.getMaPhieuKham()+"\n"+lines.size()+" dòng thủ thuật hoàn thành\nKhoản chuyển thu: "+FormatUtil.tien(total)+"\n\nSau khi chuyển, kết quả lượt khám sẽ được khóa. Kế hoạch chưa thực hiện được giữ cho lần sau.",back,ok);
            alert.initOwner(owner());alert.setHeaderText("Gửi kết quả khám sang quầy thanh toán");if(alert.showAndWait().orElse(back)!=ok)return false;
        }
        KhamBenh_BUS.luuKham(App.session,phieu,new ArrayList<>(dsGhiNhan),new ArrayList<>(dsChiDinh),new ArrayList<>(dsThuoc),finish,Map.of(),total);
        daSua=false;String id=phieu.getMaPhieuKham();
        if(finish){taiLai();pn_noiDung.setLeft(pn_danhSach);lb_daLuu.setText("Đã gửi phiếu "+id+" sang lễ tân");}else{napPhieu(id);lb_daLuu.setText("Đã lưu kết quả khám");}return true;
    }
    @FXML private void chonChanDoan(){if(duocSua())DieuTriView.chonTinhTrang(owner(),ta_chanDoan.getText()).ifPresent(ta_chanDoan::setText);}
    /** Ghi tiền sử, dị ứng, thuốc đang dùng và triệu chứng vào phiếu đang chỉnh sửa. */
    @FXML private void thongTinKham(){if(!duocSua())return;thucHien(()->{
        var history=BacSiDialog.area(phieu.getTienSuTaiLanKham(),2);var allergy=BacSiDialog.area(phieu.getDiUngTaiLanKham(),2);var medication=BacSiDialog.area(phieu.getThuocDangDung(),2);var symptom=BacSiDialog.area(phieu.getTrieuChung(),2);
        BacSiUI.dialog(owner(),"THÔNG TIN KHÁM",new VBox(8,new Label("Tiền sử"),history,new Label("Dị ứng"),allergy,new Label("Thuốc đang dùng"),medication,new Label("Triệu chứng bổ sung"),symptom),700,"Ghi nhận",()->{
            phieu.setTienSuTaiLanKham(history.getText());phieu.setDiUngTaiLanKham(allergy.getText());phieu.setThuocDangDung(medication.getText());phieu.setTrieuChung(symptom.getText());lb_diUng.setText("Dị ứng: "+allergy.getText());dirty();return Boolean.TRUE;
        }).showAndWait();
    });}
    /** Lưu danh sách thuốc, chẩn đoán và lời dặn vào phiếu khi bác sĩ xác nhận đơn. */
    @FXML private void suaDonThuoc(){if(!duocSua())return;thucHien(()->{
        syncInput();KeDonThuocDialog.mo(owner(),phieu,dsThuoc).ifPresent(d->{phieu.setTenDonThuoc(d.ten());phieu.setGhiChuThuocTuMua(d.ghiChu());ta_chanDoan.setText(d.chanDoan());ta_danDo.setText(d.danDo());dsThuoc.clear();dsThuoc.addAll(d.thuoc());dirty();luuPhieu(false);});
    });}
    /** Bỏ đơn thuốc của lượt khám đang sửa sau khi bác sĩ xác nhận. */
    private void xoaDonThuoc(){if(duocSua()&&AlertUtil.xacNhan("Bỏ đơn thuốc của lượt khám đang thực hiện?")){dsThuoc.clear();phieu.setTenDonThuoc(null);dirty();luu();}}
    /**
     * Mở bản xem trước từ đơn đã lưu. Nếu phiếu hiện tại còn thay đổi, lưu phiếu trước khi đọc lại đơn.
     * @param p phiếu khám có đơn thuốc cần xem hoặc in
     */
    private void inDon(PhieuKham p){thucHien(()->{if(phieu!=null&&p.getMaPhieuKham().equals(phieu.getMaPhieuKham())&&daSua&&!luuPhieu(false))return;var saved=KhamBenh_BUS.layPhieuLichSu(App.session,p.getMaPhieuKham());DonThuocView.xem(owner(),saved,KhamBenh_BUS.layBenhNhan(App.session,p.getMaBenhNhan()),KhamBenh_BUS.layThuocLichSu(App.session,p.getMaPhieuKham()));});}
    private void taiDonThuoc(){if(phieu!=null)table_donThuoc.getItems().setAll(KhamBenh_BUS.donThuocLichSu(App.session,phieu.getMaBenhNhan(),trangDonThuoc));}
    private void taiLichSu(){if(phieu!=null){table_lichSu.getItems().setAll(KhamBenh_BUS.lichSu(App.session,phieu.getMaBenhNhan(),null,null,trangLichSu));ta_lichSu.clear();}}
    @FXML private void donThuocTruoc(){if(trangDonThuoc>0){trangDonThuoc--;thucHien(this::taiDonThuoc);}}
    @FXML private void donThuocSau(){if(table_donThuoc.getItems().size()==30){trangDonThuoc++;thucHien(this::taiDonThuoc);}}
    @FXML private void lichSuTruoc(){if(trangLichSu>0){trangLichSu--;thucHien(this::taiLichSu);}}
    @FXML private void lichSuSau(){if(table_lichSu.getItems().size()==30){trangLichSu++;thucHien(this::taiLichSu);}}
    @FXML private void datLich(){if(phieu==null)return;thucHien(()->{
        var date=new DatePicker(LocalDate.now().plusDays(1));BacSiDialog.dinhDangNgay(date);
        var doctors=BangNghiepVu.choices(Sql.read("SELECT n.maNhanVien,n.hoTen FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.chucVu='BAC_SI' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG' ORDER BY n.hoTen"));doctors.getItems().stream().filter(d->d.ma().equals(App.session.getMaNhanVien())).findFirst().ifPresent(doctors::setValue);
        var time=new ComboBox<String>();for(int h=7;h<21;h++)for(int m:List.of(0,15,30,45))time.getItems().add(String.format("%02d:%02d",h,m));time.setValue("09:00");
        var duration=new ComboBox<Integer>(FXCollections.observableArrayList(15,30,45,60,90,120));duration.setValue(30);var info=new Label();info.setWrapText(true);
        var note=new TextField("Tái khám: "+phieu.getMaPhieuKham());
        Runnable check=()->{var start=BangNghiepVu.date(date).atTime(LocalTime.parse(time.getValue()));info.setText(DieuHanh_BUS.kiemTraLichTrong(App.session,null,BangNghiepVu.ma(doctors),start,start.plusMinutes(duration.getValue())));};
        BacSiUI.dialog(owner(),"ĐẶT LỊCH TÁI KHÁM",new VBox(12,new Label(phieu.getTenBenhNhan()+" · "+phieu.getMaBenhNhan()),new Label("Ngày hẹn"),date,new Label("Bác sĩ"),doctors,new HBox(12,new Label("Bắt đầu"),time,new Label("Thời lượng (phút)"),duration),note,BacSiUI.button("Kiểm tra lịch trống",check),info),740,"Đặt lịch",()->{
            var start=BangNghiepVu.date(date).atTime(LocalTime.parse(time.getValue()));DieuHanh_BUS.henTaiKhamCoGio(App.session,phieu.getMaPhieuKham(),BangNghiepVu.ma(doctors),start,start.plusMinutes(duration.getValue()),note.getText());phieu.setNgayHenTiep(start.toLocalDate());return Boolean.TRUE;
        }).showAndWait().ifPresent(ok->lb_daLuu.setText("Đã đặt lịch tái khám "+FormatUtil.ngay(date.getValue())+" "+time.getValue()));
    });}
    static String chiTiet(PhieuKham p) {
        StringBuilder s = new StringBuilder(p.getMaBenhNhan() + " · " + p.getTenBenhNhan() + "\n" + p.getMaPhieuKham() + " · " + FormatUtil.ngay(p.getNgayKham()) + " · "
                + p.getTenBacSi() + "\n" + p.getTrangThai() + "\n");
        themThongTin(s, "Lý do khám", p.getLyDoKham());
        themThongTin(s, "Tiền sử", p.getTienSuTaiLanKham());
        themThongTin(s, "Dị ứng", p.getDiUngTaiLanKham());
        themThongTin(s, "Thuốc đang dùng", p.getThuocDangDung());
        themThongTin(s, "Triệu chứng", p.getTrieuChung());
        themThongTin(s, "Khám lâm sàng", p.getKhamLamSang());
        themThongTin(s, "Nhận định chung", p.getChanDoan());
        themThongTin(s, "Kết quả", p.getKetQuaDieuTri());
        themThongTin(s, "Phác đồ", p.getPhacDieuTri());
        themThongTin(s, "Thuốc tự mua", p.getGhiChuThuocTuMua());
        for (GhiNhanKham g : KhamBenh_BUS.layGhiNhan(App.session, p.getMaPhieuKham()))
            s.append(g.getViTriString()).append(" | ").append(Objects.toString(g.getChanDoan(), "")).append(" | ")
                    .append(Objects.toString(g.getNoiDung(), "")).append(" | ").append(g.getTrangThai()).append(" | ")
                    .append(Objects.toString(g.getKetQua(), "")).append("\n");
        String hd=bus.SoThu_BUS.hoaDonCuaPhieu(App.session,p.getMaPhieuKham());
        for (var d : KhamBenh_BUS.layDieuTriLichSu(App.session,p.getMaPhieuKham()))
            for (var r : d.getChiTietRang().values()) {
                s.append("\n").append(d.getTenDichVu()).append(" · ").append(r.getRang().isEmpty()?"Toàn hàm":r.getRang())
                        .append(" · ").append(r.getTinhTrang()).append(" · ").append(r.getTrangThai())
                        .append(" · ").append(FormatUtil.tien(r.getGia())).append("\n");
                for(var t:r.getTienTrinh()) s.append(FormatUtil.ngay(t.ngay())).append(" · Bác sĩ ").append(t.bacSi())
                        .append(" · Người ghi ").append(t.nguoiGhi()).append(" · ").append(t.trangThai())
                        .append(" · ").append(t.ghiChu()).append("\n");
            }
        if(hd!=null) {
            java.math.BigDecimal tong=java.math.BigDecimal.ZERO;
            for(var row:bus.SoThu_BUS.dong(App.session,hd).rows()) {
                s.append(row.get(0)).append(row.get(1).isEmpty()?"":" · răng "+row.get(1))
                    .append(" · ").append(row.get(2)).append(" × ").append(row.get(3)).append(" = ").append(row.get(4)).append("\n");
                tong=tong.add(new java.math.BigDecimal(row.get(4)));
            }
            s.append("Tổng điều trị: ").append(FormatUtil.tien(tong)).append("\n");
        } else {
            for(var d:PhieuKham_BUS.layChiDinhTheoPhieu(App.session,p.getMaPhieuKham()))
                s.append(d.getTenDichVu()).append(" · ").append(FormatUtil.tien(d.getThanhTien())).append("\n");
        }
        for (ChiTietCapThuoc t : KhamBenh_BUS.layThuocLichSu(App.session, p.getMaPhieuKham()))
            s.append("Thuốc: ").append(t.getTenThuoc()).append(" × ").append(t.getSoLuong()).append(" ")
                    .append(t.getDonViTinh()).append(" · ").append(t.getHuongDanString()).append("\n");
        for (KetQuaKham k : KetQuaKham_BUS.danhSach(App.session, p.getMaPhieuKham()))
            s.append("Kết quả khảo sát: ").append(k.getNgayThucHien()).append(" · ").append(k.getNguoiGhi().getHoTen())
                    .append(" · ").append(k.getNhanXet()).append(" · ")
                    .append(Objects.toString(k.getTenTep(), "Không có tệp")).append("\n");
        s.append("Dặn dò: ").append(Objects.toString(p.getDanDo(), "")).append("\nNgày tái khám: ")
                .append(p.getNgayHenTiep() == null ? "Không ghi" : FormatUtil.ngay(p.getNgayHenTiep()));
        return s.toString();
    }

    private static void themThongTin(StringBuilder s, String nhan, String noiDung) {
        if (noiDung != null && !noiDung.isBlank())
            s.append(nhan).append(": ").append(noiDung).append("\n");
    }

    private void thucHien(Runnable r){try{r.run();}catch(RuntimeException ex){AlertUtil.baoLoi(ex.getMessage());}}
}
