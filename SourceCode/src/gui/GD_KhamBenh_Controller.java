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

/** Điều phối hàng chờ, nhập kết quả khám và hoàn tất phiếu của bác sĩ. */
public class GD_KhamBenh_Controller {
    /** Khung nội dung và khung chi tiết. */
    @FXML private BorderPane pn_noiDung,pn_chiTiet;
    /** Khung danh sách và khung điều trị. */
    @FXML private VBox pn_danhSach,pn_dieuTri;
    /** Bảng danh sách và bảng đơn thuốc. */
    @FXML private TableView<PhieuKham> table_danhSach,table_donThuoc;
    /** Các nhãn hiển thị của khám bệnh. */
    @FXML private Label lb_bn,lb_thongTin,lb_trangThai,lb_daLuu,lb_hangCho,lb_diUng;
    /** Các nút thao tác của khám bệnh. */
    @FXML private Button btn_hoanTat,btn_batDau,btn_donThuoc,btn_thongTin,btn_lichHen,btn_inDon,btn_inPhieu;
    /** Ô chọn ngày ngày. */
    @FXML private DatePicker dp_ngay;
    /** Ô văn bản dẫn do. */
    @FXML private TextArea ta_danDo;
    /** Danh sách ghi nhận. */
    private final List<GhiNhanKham> dsGhiNhan=new ArrayList<>();
    /** Danh sách chỉ định. */
    private final ObservableList<ChiDinhDichVu> dsChiDinh=FXCollections.observableArrayList();
    /** Danh sách thuốc. */
    private final List<ChiTietCapThuoc> dsThuoc=new ArrayList<>();
    /** Phiếu. */
    private PhieuKham phieu;
    /** Điều trị. */
    private DieuTriView dieuTri;
    /** Đánh dấu đang điền biểu mẫu từ dữ liệu đã lưu và đánh dấu phiếu có thay đổi chưa lưu. */
    private boolean dangNap,daSua;
    /** Trang đơn thuốc. */
    private int trangDonThuoc;
    /** Dị ứng hồ sơ. */
    private String diUngHoSo;
    /**
     * Xác định cửa sổ chủ của màn hình đang mở.
     * @return cửa sổ chủ
     */
    private Window owner(){return pn_chiTiet.getScene().getWindow();}
    /**
     * Kiểm tra điều kiện chỉnh sửa của hồ sơ đang mở.
     * @return true nếu có thể chỉnh sửa phiếu đang mở
     */
    private boolean duocSua(){return phieu!=null&&phieu.getTrangThai()==TrangThaiPhieuKham.DANG_KHAM&&LocalDate.now().equals(phieu.getNgayKham());}
    /** Đánh dấu phiếu đang có thay đổi chưa lưu. */
    private void dirty(){if(!dangNap&&duocSua()){daSua=true;lb_daLuu.setText("Có thay đổi chưa lưu");}}
    /**
     * Kiểm tra có thể rời màn hình khi còn dữ liệu chưa lưu.
     * @return true nếu được phép rời màn hình
     */
    public boolean choPhepRoi(){return !daSua||AlertUtil.xacNhan("Các thay đổi chưa được lưu. Rời phiếu khám này?");}
    /** Thiết lập dữ liệu và gắn sự kiện cho màn hình khám bệnh. */
    @FXML private void initialize(){
        BacSiUI.actions(table_danhSach,"STT",48,p -> BacSiUI.label(String.valueOf(p.getSoThuTu()),"queue-number"));
        BacSiUI.actions(table_danhSach,"Bệnh nhân",156,p -> {
            var name = BacSiUI.label(p.getTenBenhNhan(),"queue-name");
            var id = BacSiUI.label(p.getMaBenhNhan(),"queue-id");
            var patient = new VBox(3,name,id);
            patient.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            Tooltip.install(patient,new Tooltip(p.getTenBenhNhan()+" · "+p.getMaPhieuKham()));
            return patient;
        });
        BacSiUI.actions(table_danhSach,"Trạng thái",100,p -> {
            boolean active = p.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM;
            var badge = new Label(active ? "Đang khám" : "Chờ khám");
            badge.getStyleClass().addAll("queue-state",active ? "badge-dang" : "badge-cho");
            return badge;
        });
        BacSiUI.table(table_danhSach,"Chưa có bệnh nhân chờ khám hoặc đang khám trong ngày.");
        table_danhSach.setFixedCellSize(68);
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
            del.getStyleClass().add("doctor-remove");boolean enabled=duocSua()&&phieu.getMaPhieuKham().equals(p.getMaPhieuKham());edit.setDisable(!enabled);del.setDisable(!enabled);return new HBox(4,print,edit,del);
        });
        ta_danDo.textProperty().addListener((o,a,b)->dirty());
        BacSiDialog.dinhDangNgay(dp_ngay);dp_ngay.setValue(LocalDate.now());
        dieuTri=new DieuTriView(dsChiDinh,dsGhiNhan,this::dirty);pn_dieuTri.getChildren().setAll(dieuTri);
        pn_chiTiet.setOnKeyPressed(e->{if(e.isControlDown()&&e.getCode()==javafx.scene.input.KeyCode.S){luu();e.consume();}});
        taiLai();
    }
    /** Đổi danh sách. */
    @FXML private void doiDanhSach(){pn_noiDung.setLeft(pn_noiDung.getLeft()==null?pn_danhSach:null);}
    /** Nạp lại khám bệnh. */
    @FXML private void taiLai(){if(!choPhepRoi())return;thucHien(()->{
        dangNap=true;try{var day=BangNghiepVu.date(dp_ngay);table_danhSach.getItems().setAll(KhamBenh_BUS.danhSachKhamCuaToi(App.session,day));
            lb_diUng.setVisible(false);lb_diUng.setManaged(false);
            phieu=null;daSua=false;pn_chiTiet.setVisible(false);pn_chiTiet.setDisable(true);btn_batDau.setDisable(true);lb_bn.setText("Chọn bệnh nhân để bắt đầu khám");lb_thongTin.setText("Danh sách theo thứ tự tiếp nhận của lễ tân");lb_trangThai.setText("");lb_daLuu.setText("");
            boolean shift=!Sql.read("SELECT 1 FROM LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",App.session.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(LocalTime.now())).rows().isEmpty();
            lb_hangCho.setText(table_danhSach.getItems().size()+" phiếu · "+(shift?"Đã có lịch trực hiện tại":"Chưa phân ca hiện tại"));
        }finally{dangNap=false;}
    });}
    /**
     * Điền dữ liệu phiếu khám được chọn vào màn hình bác sĩ.
     * @param id mã định danh cần tra cứu
     */
    private void napPhieu(String id){dangNap=true;try{
        phieu=KhamBenh_BUS.layPhieuCuaToi(App.session,id);var bn=KhamBenh_BUS.layBenhNhan(App.session,phieu.getMaBenhNhan());
        lb_bn.setText(bn.getHoTen()+"   ·   "+bn.getMaBenhNhan());lb_thongTin.setText("Phiếu "+id+"   ·   "+FormatUtil.ngay(phieu.getNgayKham())+"   ·   "+phieu.getTenPhong()+"   ·   Bác sĩ "+phieu.getTenBacSi());
        boolean quaKhu = phieu.getNgayKham() != null && phieu.getNgayKham().isBefore(LocalDate.now());
        lb_trangThai.getStyleClass().removeAll("badge-cho", "badge-dang", "badge-hoan", "badge-qua-han");
        if (quaKhu && phieu.getTrangThai() != TrangThaiPhieuKham.HOAN_TAT && phieu.getTrangThai() != TrangThaiPhieuKham.DA_THU_DU) {
            lb_trangThai.setText("Quá hạn · Chỉ xem");
            lb_trangThai.getStyleClass().add("badge-qua-han");
        } else {
            lb_trangThai.setText(phieu.getTrangThai().toString());
            lb_trangThai.getStyleClass().add(switch (phieu.getTrangThai()) {
                case DANG_KHAM -> "badge-dang";
                case CHO_KHAM -> "badge-cho";
                default -> "badge-hoan";
            });
        }
        diUngHoSo=bn.getTienSuDiUng();
        hienDiUng();
        dsGhiNhan.clear();dsGhiNhan.addAll(KhamBenh_BUS.layGhiNhan(App.session,id));dsChiDinh.setAll(KhamBenh_BUS.layChiDinhCuaToi(App.session,id));
        for(var d:dsChiDinh)d.setDsGhiNhan(d.getDsGhiNhan().stream().map(ref->dsGhiNhan.stream().filter(g->Objects.equals(g.getMaGhiNhan(),ref.getMaGhiNhan())).findFirst().orElse(ref)).toList());
        dsThuoc.clear();dsThuoc.addAll(KhamBenh_BUS.layThuocCapCuaToi(App.session,id));ta_danDo.setText(Objects.toString(phieu.getDanDo(),""));
        dieuTri.nap(phieu);pn_chiTiet.setVisible(true);pn_chiTiet.setDisable(false);ta_danDo.setEditable(duocSua());
        for(var b:List.of(btn_hoanTat,btn_donThuoc,btn_thongTin,btn_lichHen))b.setDisable(!duocSua());
        btn_inDon.setDisable(dsThuoc.isEmpty());
        btn_inPhieu.setDisable(phieu.getTrangThai()==TrangThaiPhieuKham.CHO_KHAM);
        btn_batDau.setDisable(quaKhu||phieu.getTrangThai()!=TrangThaiPhieuKham.CHO_KHAM||!LocalDate.now().equals(phieu.getNgayKham()));
        trangDonThuoc=0;taiDonThuoc();daSua=false;
        lb_daLuu.setText(quaKhu?"Phiếu ngày quá khứ ("+FormatUtil.ngay(phieu.getNgayKham())+") · Chỉ xem, không được khám":
                duocSua()?"Đang khám · Có thể chỉnh sửa":"Chờ nhận khám · Bấm Mời bệnh nhân vào khám để bắt đầu");
    }finally{dangNap=false;}}
    /** Nhận lượt chờ đã chọn vào khám. */
    @FXML private void batDauKham(){var p=table_danhSach.getSelectionModel().getSelectedItem();if(p==null||!choPhepRoi())return;thucHien(()->{HangCho_BUS.tiepNhanVaoKham(App.session,p.getMaPhieuKham());p.setTrangThai(TrangThaiPhieuKham.DANG_KHAM);napPhieu(p.getMaPhieuKham());table_danhSach.refresh();pn_noiDung.setLeft(null);});}
    /** Chép nội dung biểu mẫu vào phiếu khám đang chỉnh sửa. */
    private void syncInput(){
        var parts=new LinkedHashSet<String>();
        for (var g:dsGhiNhan) if (g.getChanDoan()!=null && !g.getChanDoan().isBlank()) parts.add(g.getChanDoan());
        dsChiDinh.stream().flatMap(d->d.getChiTietRang().values().stream())
                .map(DieuTriRang::getTinhTrang).filter(t->t!=null && !t.isBlank()).forEach(parts::add);
        if (!parts.isEmpty()) phieu.setChanDoan(String.join("; ",parts));
        phieu.setDanDo(ta_danDo.getText());
    }
    /** Lưu khám bệnh. */
    @FXML private void luu(){thucHien(()->luuPhieu(false));}
    /** Hoàn tất lượt khám sau khi kiểm tra thông tin bắt buộc. */
    @FXML private void hoanTat(){thucHien(()->luuPhieu(true));}
    /**
     * Gửi dữ liệu đang nhập cho tầng nghiệp vụ để lưu hoặc hoàn tất phiếu.
     * @param finish hoàn tất lượt khám sau khi lưu
     * @return true nếu lưu phiếu thành công
     */
    private boolean luuPhieu(boolean finish){
        if(!duocSua())return false;syncInput();BigDecimal total=null;
        if(finish){
            if (dieuTri.canHenBuoiSau() && phieu.getNgayHenTiep()==null && !chonNgayHen()) return false;
            var allDoneOrActive=SoThu_BUS.tachDong(dsChiDinh);
            var lines=SoThu_BUS.tachDongChuaLapHoaDon(App.session,phieu,dsChiDinh);
            total=SoThu_BUS.tongChuyen(App.session,phieu,lines,Map.of());
            long soCho=dsChiDinh.stream().flatMap(d->d.getChiTietRang().values().stream())
                    .filter(r->r.getTrangThai()==DieuTriRang.TrangThai.CHO).count();
            long daLapTruoc=allDoneOrActive.size()-lines.size();
            var back=new ButtonType("Tiếp tục khám",ButtonBar.ButtonData.CANCEL_CLOSE);
            if(lines.isEmpty()){
                if(daLapTruoc>0){
                    var ok=new ButtonType("Hoàn tất lượt tái khám",ButtonBar.ButtonData.OK_DONE);
                    String msg=phieu.getTenBenhNhan()+" · "+phieu.getMaBenhNhan()+"\nPhiếu "+phieu.getMaPhieuKham()+"\n\n"
                            +daLapTruoc+" liệu trình trong lượt này đã được phát hành hóa đơn ở buổi đầu.\n"
                            +"Lượt tái khám này KHÔNG lập hóa đơn trùng (0 đ). Nếu còn công nợ, lễ tân thu tiếp trực tiếp ở tab Còn nợ.";
                    var alert=new Alert(Alert.AlertType.CONFIRMATION,msg,back,ok);
                    alert.initOwner(owner());alert.setHeaderText("Hoàn tất buổi tái khám theo liệu trình");
                    if(alert.showAndWait().orElse(back)!=ok)return false;
                } else {
                    var ok=new ButtonType("Vẫn hoàn tất (không tạo hóa đơn)",ButtonBar.ButtonData.OK_DONE);
                    String msg=phieu.getTenBenhNhan()+" · "+phieu.getMaBenhNhan()+"\nPhiếu "+phieu.getMaPhieuKham()+"\n\n"
                            +(soCho>0?"Hiện còn "+soCho+" thủ thuật đang ở trạng thái Chờ thực hiện (chưa làm buổi này).\n"
                                    +"Nếu hoàn tất ngay, lượt khám sẽ KHÔNG tạo hóa đơn (0 đ) và KHÔNG chuyển sang quầy Lễ tân.\n\n"
                                    +"Bấm \"Tiếp tục khám\" để cập nhật thủ thuật đã hoàn thành hoặc ghi nhận buổi đang thực hiện của gói liệu trình."
                                    :"Chưa có thủ thuật hoàn thành hoặc liệu trình đang điều trị nào (0 đ). Lượt khám sẽ kết thúc mà không tạo hóa đơn chuyển quầy Lễ tân.");
                    var alert=new Alert(Alert.AlertType.WARNING,msg,back,ok);
                    alert.initOwner(owner());alert.setHeaderText("Cảnh báo: Chưa có thủ thuật tính tiền (0 đ)");
                    if(alert.showAndWait().orElse(back)!=ok)return false;
                }
            } else {
                long soDang=lines.stream().filter(SoThu_BUS.Dong::dangDieuTri).count();
                long soXong=lines.size()-soDang;
                StringBuilder summary=new StringBuilder();
                if(soXong>0) summary.append("- ").append(soXong).append(" thủ thuật đã Hoàn thành (thu đủ 100%)\n");
                if(soDang>0) summary.append("- ").append(soDang).append(" liệu trình Đang điều trị (cho phép đặt cọc / thu theo đợt tại Lễ tân)\n");
                if(daLapTruoc>0) summary.append("- ").append(daLapTruoc).append(" liệu trình đã lập hóa đơn ở buổi trước (không tính trùng)\n");
                var ok=new ButtonType("Lưu và chuyển quầy",ButtonBar.ButtonData.OK_DONE);
                var alert=new Alert(Alert.AlertType.CONFIRMATION,phieu.getTenBenhNhan()+" · "+phieu.getMaBenhNhan()+"\nPhiếu "+phieu.getMaPhieuKham()+"\n\n"
                        +summary+"\nKhoản chuyển thu: "+FormatUtil.tien(total)+"\n\nSau khi chuyển, kết quả lượt khám sẽ được khóa. Thủ thuật Chờ thực hiện được giữ cho lần khám sau.",back,ok);
                alert.initOwner(owner());alert.setHeaderText("Gửi kết quả khám sang quầy thanh toán");
                if(alert.showAndWait().orElse(back)!=ok)return false;
            }
        }
        KhamBenh_BUS.luuKham(App.session,phieu,new ArrayList<>(dsGhiNhan),new ArrayList<>(dsChiDinh),new ArrayList<>(dsThuoc),finish,Map.of(),total);
        daSua=false;String id=phieu.getMaPhieuKham();
        if(finish){
            taiLai();pn_noiDung.setLeft(pn_danhSach);
            lb_daLuu.setText(total!=null&&total.signum()==0?"Đã hoàn tất phiếu "+id+" (không phát sinh hóa đơn)":"Đã gửi phiếu "+id+" sang lễ tân");
        } else {napPhieu(id);lb_daLuu.setText("Đã lưu kết quả khám");}
        return true;
    }
    /** Hiện dị ứng. */
    private void hienDiUng() {
        String profile = Objects.toString(diUngHoSo,"").strip();
        String visit = Objects.toString(phieu.getDiUngTaiLanKham(),"").strip();
        String text = "Tiền sử dị ứng: " + (profile.isEmpty() ? "Chưa ghi nhận" : profile);
        if (!visit.isEmpty() && !visit.equalsIgnoreCase(profile)) text += "   ·   Dị ứng tại lượt khám: " + visit;
        lb_diUng.setManaged(true);
        lb_diUng.setVisible(true);
        lb_diUng.setText(text);
        lb_diUng.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("warning"),
                coCanhBaoDiUng(profile) || coCanhBaoDiUng(visit));
    }
    /**
     * Kiểm tra hồ sơ có thông tin dị ứng cần hiển thị.
     * @param value giá trị cần xử lý
     * @return true nếu hồ sơ có thông tin dị ứng cần lưu ý
     */
    private static boolean coCanhBaoDiUng(String value) {
        if (value.isBlank()) return false;
        String normalized = GoiTuKhoa.chuanHoa(value).replaceFirst("[.!]+$","").strip();
        return !Set.of("khong","khong co","khong di ung","khong co di ung","khong co tien su di ung",
                "chua ghi nhan","chua ghi nhan di ung","chua khai thac","chua ro").contains(normalized);
    }
    /** Mở phần thông tin khám của phiếu đang chọn. */
    @FXML private void thongTinKham(){if(!duocSua())return;thucHien(()->{
        var history=BacSiDialog.area(phieu.getTienSuTaiLanKham(),2);var allergy=BacSiDialog.area(phieu.getDiUngTaiLanKham(),2);var medication=BacSiDialog.area(phieu.getThuocDangDung(),2);var symptom=BacSiDialog.area(phieu.getTrieuChung(),2);
        BacSiUI.dialog(owner(),"THÔNG TIN KHÁM",new VBox(8,BacSiUI.field("Tiền sử dị ứng trong hồ sơ",new Label(diUngHoSo==null || diUngHoSo.isBlank() ? "Chưa ghi nhận" : diUngHoSo)),new Label("Tiền sử tại lượt khám"),history,new Label("Dị ứng tại lượt khám"),allergy,new Label("Thuốc đang dùng"),medication,new Label("Triệu chứng bổ sung"),symptom),700,"Ghi nhận",()->{
            phieu.setTienSuTaiLanKham(history.getText());phieu.setDiUngTaiLanKham(allergy.getText());phieu.setThuocDangDung(medication.getText());phieu.setTrieuChung(symptom.getText());hienDiUng();dirty();return Boolean.TRUE;
        }).showAndWait();
    });}
    /** Sửa đơn thuốc. */
    @FXML private void suaDonThuoc(){if(!duocSua())return;thucHien(()->{
        syncInput();KeDonThuocDialog.mo(owner(),phieu,dsThuoc).ifPresent(d->{phieu.setTenDonThuoc(d.ten());phieu.setGhiChuThuocTuMua(d.ghiChu());ta_danDo.setText(d.danDo());dsThuoc.clear();dsThuoc.addAll(d.thuoc());dirty();luuPhieu(false);});
    });}
    /** Xóa đơn thuốc. */
    private void xoaDonThuoc(){if(duocSua()&&AlertUtil.xacNhan("Bỏ đơn thuốc của lượt khám đang thực hiện?")){dsThuoc.clear();phieu.setTenDonThuoc(null);dirty();luu();}}
    /** Mở bản in của đơn thuốc đang xem. */
    @FXML private void inDonHienTai(){if(phieu!=null && !dsThuoc.isEmpty())inDon(phieu);}
    /**
     * Dựng bản in đơn thuốc của lượt khám.
     * @param p phiếu khám
     */
    private void inDon(PhieuKham p){thucHien(()->{if(phieu!=null&&p.getMaPhieuKham().equals(phieu.getMaPhieuKham())&&daSua&&!luuPhieu(false))return;var saved=KhamBenh_BUS.layPhieuLichSu(App.session,p.getMaPhieuKham());PhieuYTeView.donThuoc(owner(),saved,KhamBenh_BUS.layBenhNhan(App.session,p.getMaBenhNhan()),KhamBenh_BUS.layThuocLichSu(App.session,p.getMaPhieuKham()));});}
    /** Nạp đơn thuốc của lượt khám vào bảng. */
    private void taiDonThuoc(){if(phieu!=null)table_donThuoc.getItems().setAll(KhamBenh_BUS.donThuocLichSu(App.session,phieu.getMaBenhNhan(),trangDonThuoc));}
    /** Xem trang đơn thuốc liền trước. */
    @FXML private void donThuocTruoc(){if(trangDonThuoc>0){trangDonThuoc--;thucHien(this::taiDonThuoc);}}
    /** Xem trang đơn thuốc kế tiếp. */
    @FXML private void donThuocSau(){if(table_donThuoc.getItems().size()==30){trangDonThuoc++;thucHien(this::taiDonThuoc);}}
    /** Mở bản in phiếu khám đang chọn. */
    @FXML private void inPhieuKham() {
        thucHien(() -> {
            if (phieu == null || (daSua && !luuPhieu(false))) return;
            PhieuYTeView.phieuKham(owner(),phieu);
        });
    }
    /** Mở biểu mẫu hẹn tái khám cho bệnh nhân. */
    @FXML private void datLich() {
        if (duocSua()) thucHien(() -> chonNgayHen());
    }
    /**
     * Chọn ngày hẹn.
     * @return true nếu chọn ngày hẹn
     */
    private boolean chonNgayHen() {
        var date = new DatePicker(phieu.getNgayHenTiep() == null ? LocalDate.now().plusDays(1) : phieu.getNgayHenTiep());
        BacSiDialog.dinhDangNgay(date);
        return BacSiUI.dialog(owner(), "Hẹn buổi tiếp theo",
                new VBox(14, BacSiUI.field("Bệnh nhân", new Label(phieu.getTenBenhNhan())), BacSiUI.field("Ngày tái khám",date)),
                360, "Lưu ngày hẹn", () -> {
                    var ngay = BangNghiepVu.date(date);
                    if (!ngay.isAfter(LocalDate.now())) throw new IllegalArgumentException("Chọn ngày sau buổi khám hiện tại.");
                    phieu.setNgayHenTiep(ngay);
                    dirty();
                    return luuPhieu(false);
                }).showAndWait().orElse(false);
    }
    /**
     * Lấy chi tiết.
     * @param p phiếu khám
     * @return bản tóm tắt thông tin và kết quả khám của phiếu
     */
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
                s.append("\n").append(d.getTenDichVu()).append(" · ").append(r.getRang().isEmpty()?"—":r.getRang())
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

    /**
     * Nối một trường có nội dung vào phần tóm tắt phiếu khám.
     * @param s bộ đệm văn bản
     * @param nhan nhãn hiển thị
     * @param noiDung nội dung cần hiển thị hoặc lưu
     */
    private static void themThongTin(StringBuilder s, String nhan, String noiDung) {
        if (noiDung != null && !noiDung.isBlank())
            s.append(nhan).append(": ").append(noiDung).append("\n");
    }

    /**
     * Thực hiện thao tác trên phiếu khám và hiển thị lỗi nghiệp vụ cho bác sĩ.
     * @param r thao tác cần thực hiện
     */
    private void thucHien(Runnable r){try{r.run();}catch(RuntimeException ex){AlertUtil.baoLoi(ex.getMessage());}}
}
