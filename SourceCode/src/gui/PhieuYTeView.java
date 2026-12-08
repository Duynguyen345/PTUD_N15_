package gui;

import bus.KhamBenh_BUS;
import entity.*;
import main.App;
import util.FormatUtil;
import javafx.print.*;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.text.*;
import javafx.scene.transform.Scale;
import javafx.stage.Screen;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Supplier;

/** Dàn trang phiếu khám và đơn thuốc để xem trước, in hoặc xuất tệp. */
final class PhieuYTeView {
    /** Dùng lớp qua các thành viên tĩnh. */
    private PhieuYTeView() {}

    /**
     * Dàn trang đơn thuốc từ thông tin bệnh nhân và các thuốc đã kê.
     * @param owner cửa sổ chủ của hộp thoại
     * @param p phiếu khám
     * @param bn bệnh nhân
     * @param drugs danh sách thuốc đã kê
     */
    static void donThuoc(Window owner, PhieuKham p, BenhNhan bn, List<ChiTietCapThuoc> drugs) {
        if (drugs.isEmpty()) throw new IllegalArgumentException("Đơn thuốc chưa có thuốc.");
        preview(owner,"In đơn thuốc",() -> {
            var form = new Form("ĐƠN THUỐC", "DT-"+p.getMaPhieuKham(), p, bn);
            form.field("Chẩn đoán",p.getChanDoan());
            form.heading("Thuốc kê đơn");
            int index=0;
            for (var drug : drugs) {
                form.pair((++index)+". "+drug.getTenThuoc(),drug.getSoLuong()+" "+drug.getDonViTinh());
                form.paragraph(drug.getHuongDanString(),false);
                form.gap(5);
            }
            form.field("Lời dặn",p.getDanDo());
            form.field("Ghi chú đơn thuốc",p.getGhiChuThuocTuMua());
            form.signature("Bác sĩ kê đơn",p);
            return form.pages();
        });
    }

    /**
     * Dựng bản xem trước phiếu khám với thông tin điều trị của lượt khám.
     * @param owner cửa sổ chủ của hộp thoại
     * @param visit phiếu khám dùng để in
     */
    static void phieuKham(Window owner, PhieuKham visit) {
        String id=visit.getMaPhieuKham();
        var p=KhamBenh_BUS.layPhieuLichSu(App.session,id);
        var patient=KhamBenh_BUS.layBenhNhan(App.session,p.getMaBenhNhan());
        var findings=KhamBenh_BUS.layGhiNhan(App.session,id);
        var services=KhamBenh_BUS.layDieuTriLichSu(App.session,id);
        var drugs=KhamBenh_BUS.layThuocLichSu(App.session,id);
        var results=bus.KetQuaKham_BUS.danhSach(App.session,id);
        var invoice=bus.SoThu_BUS.hoaDonCuaPhieu(App.session,id);
        var billed=invoice==null?List.<List<String>>of():bus.SoThu_BUS.dong(App.session,invoice).rows();
        preview(owner,"In phiếu khám",() -> {
            var form=new Form("PHIẾU KHÁM VÀ ĐIỀU TRỊ",id,p,patient);
            form.field("Lý do khám",p.getLyDoKham());
            form.field("Tiền sử",p.getTienSuTaiLanKham());
            form.field("Dị ứng",p.getDiUngTaiLanKham());
            form.field("Thuốc đang dùng",p.getThuocDangDung());
            form.field("Triệu chứng",p.getTrieuChung());
            form.field("Khám lâm sàng",p.getKhamLamSang());
            form.field("Chẩn đoán",p.getChanDoan());
            for (var finding : findings) {
                String prefix=finding.getDsRang().isEmpty()?"Ghi nhận":"Răng "+String.join(", ",finding.getDsRang());
                var details=new LinkedHashSet<String>();
                for(String value:Arrays.asList(finding.getChanDoan(),finding.getNoiDung(),finding.getKetQua()))
                    if (value!=null && !value.isBlank()) details.add(value);
                form.field(prefix,String.join(" · ",details));
            }
            if (!services.isEmpty()) form.heading("Kế hoạch và kết quả điều trị");
            for (var service : services) {
                if (service.getChiTietRang().isEmpty()) form.field(service.getTenDichVu(),FormatUtil.tien(service.getThanhTien()));
                for (var row : service.getChiTietRang().values()) {
                    String tooth=row.getRang().isBlank()?"":" · Răng "+row.getRang();
                    String step=row.getBuoiLieuTrinh()>0?" · Buổi "+row.getBuoiLieuTrinh():"";
                    form.pair(service.getTenDichVu()+tooth+step, row.getTrangThai().toString());
                    form.field("Tình trạng răng",row.getTinhTrang());
                    form.field("Giá kế hoạch",FormatUtil.tien(row.getGia()));
                    for (var progress : row.getTienTrinh())
                        form.paragraph(FormatUtil.ngay(progress.ngay())+" · "+progress.trangThai()+
                                (progress.ghiChu()==null || progress.ghiChu().isBlank()?"":" · "+progress.ghiChu()),false);
                }
            }
            for (var result : results)
                form.field("Kết quả khảo sát "+FormatUtil.ngayGio(result.getNgayThucHien()),result.getNhanXet());
            if (!billed.isEmpty()) {
                form.heading("Chi phí đã lập hóa đơn");
                var total=java.math.BigDecimal.ZERO;
                for (var item : billed) {
                    var amount=new java.math.BigDecimal(item.get(4));
                    String location=item.get(1).isBlank()?"":" · Răng "+item.get(1);
                    form.pair(item.get(0)+location,FormatUtil.tien(amount));
                    total=total.add(amount);
                }
                form.pair("Tổng điều trị",FormatUtil.tien(total));
            }
            if (!drugs.isEmpty()) form.heading("Đơn thuốc của lượt khám");
            for (var drug : drugs) {
                form.pair(drug.getTenThuoc(),drug.getSoLuong()+" "+drug.getDonViTinh());
                form.paragraph(drug.getHuongDanString(),false);
            }
            form.field("Kết quả",p.getKetQuaDieuTri());
            form.field("Phác đồ",p.getPhacDieuTri());
            form.field("Lời dặn",p.getDanDo());
            if (p.getNgayHenTiep()!=null) form.field("Ngày tái khám",FormatUtil.ngay(p.getNgayHenTiep()));
            form.signature("Bác sĩ khám",p);
            return form.pages();
        });
    }

    /**
     * Mở bản xem trước chứng từ theo từng trang.
     * @param owner cửa sổ chủ của hộp thoại
     * @param action thao tác cần thực hiện
     * @param render hàm dựng các trang chứng từ
     */
    private static void preview(Window owner,String action,Supplier<List<Pane>> render) {
        var pages=render.get();
        var dialog=new Dialog<Void>();
        if (owner!=null) dialog.initOwner(owner);
        dialog.setTitle("Xem trước · "+action);
        dialog.setResizable(true);
        var screens=owner==null?List.of(Screen.getPrimary()):Screen.getScreensForRectangle(owner.getX(),owner.getY(),owner.getWidth(),owner.getHeight());
        var bounds=(screens.isEmpty()?Screen.getPrimary():screens.getFirst()).getVisualBounds();
        var pager=new Pagination(pages.size(),0);
        // Size against the owner's monitor before showing the dialog. Paper has no layout influence.
        double height = bounds.getHeight() - 115;
        pager.setPrefSize(Math.min(bounds.getWidth() - 48, height * Form.WIDTH / Form.HEIGHT + 48),height);
        pager.setMinSize(0,0);
        pager.setPageFactory(i -> {
            var paper = pages.get(i);
            var scale = new Scale();
            paper.getTransforms().setAll(scale);
            paper.setManaged(false);
            var viewport = new Pane(paper) {
                /** Bố trí lại nội dung theo kích thước vùng hiển thị. */
                @Override protected void layoutChildren() {
                    double factor = Math.max(0,Math.min((getWidth()-16)/Form.WIDTH,(getHeight()-12)/Form.HEIGHT));
                    scale.setX(factor);
                    scale.setY(factor);
                    paper.relocate((getWidth()-Form.WIDTH*factor)/2,(getHeight()-Form.HEIGHT*factor)/2);
                }
            };
            viewport.setMinSize(0,0);
            viewport.getStyleClass().add("print-viewport");
            return viewport;
        });
        var print=new ButtonType(action,ButtonBar.ButtonData.OK_DONE);
        var pane=dialog.getDialogPane();
        pane.getButtonTypes().addAll(print,ButtonType.CLOSE);
        ((Button)pane.lookupButton(ButtonType.CLOSE)).setText("Đóng");
        pane.setContent(pager);
        pane.getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        pane.lookupButton(print).addEventFilter(javafx.event.ActionEvent.ACTION,e -> {
            e.consume();
            BangNghiepVu.run(() -> print(pane.getScene().getWindow(),render,action));
        });
        dialog.showAndWait();
    }

    /**
     * Gửi các trang chứng từ đến máy in đã chọn.
     * @param owner cửa sổ chủ của hộp thoại
     * @param render hàm dựng các trang chứng từ
     * @param name tên dùng cho thao tác
     */
    private static void print(Window owner,Supplier<List<Pane>> render,String name) {
        var job=PrinterJob.createPrinterJob();
        if(job==null) throw new IllegalStateException("Chưa tìm thấy máy in.");
        var initial=job.getPrinter().createPageLayout(Paper.A4,PageOrientation.PORTRAIT,Printer.MarginType.DEFAULT);
        job.getJobSettings().setPageLayout(initial);
        job.getJobSettings().setJobName(name);
        if(!job.showPrintDialog(owner)) {job.cancelJob();return;}
        var layout=job.getJobSettings().getPageLayout();
        double scale=Math.min(layout.getPrintableWidth()/Form.WIDTH,layout.getPrintableHeight()/Form.HEIGHT);
        var pages=render.get();
        var ranges=job.getJobSettings().getPageRanges();
        for(int i=0;i<pages.size();i++) {
            final int number=i+1;
            if(ranges!=null && ranges.length>0 && Arrays.stream(ranges).noneMatch(r->r.getStartPage()<=number && number<=r.getEndPage())) continue;
            var page=pages.get(i);
            page.getTransforms().setAll(new Scale(scale,scale));
            var root=new Group(page);
            new Scene(root);
            root.applyCss();root.layout();
            if(!job.printPage(layout,root)) {job.cancelJob();throw new IllegalStateException("Máy in chưa nhận được trang "+number+".");}
        }
        if(!job.endJob()) throw new IllegalStateException("Lệnh in chưa hoàn tất.");
    }

    /** Dàn các trường trên chứng từ và ngắt trang khi hết chỗ. */
    private static final class Form {
        /** Các kích thước của phiếu trục tung te. */
        static final double WIDTH=595, HEIGHT=842, MARGIN=36, RIGHT=WIDTH-MARGIN, BOTTOM=HEIGHT-49, BODY=WIDTH-2*MARGIN;
        /** Danh sách các trang chứng từ đã dàn. */
        private final List<Pane> sheets=new ArrayList<>();
        /** Tiêu đề và mã. */
        private final String title, code;
        /** Trang đang nhận nội dung in. */
        private Pane sheet;
        /** Tọa độ dọc của dòng kế tiếp. */
        private double y;

        /**
         * Tạo biểu mẫu y tế từ phiếu khám và hồ sơ bệnh nhân.
         * @param title tiêu đề hiển thị
         * @param code mã định danh
         * @param p phiếu khám
         * @param bn bệnh nhân
         */
        Form(String title,String code,PhieuKham p,BenhNhan bn) {
            this.title=title;this.code=code;
            next();
            var logo=new ImageView(App.class.getResource("/pic/logo_crop.png").toExternalForm());
            logo.setFitWidth(38);logo.setFitHeight(38);logo.setPreserveRatio(true);logo.relocate(MARGIN,y);
            sheet.getChildren().add(logo);
            put("NHA KHOA SÀI GÒN",MARGIN+48,y,245,13,true,TextAlignment.LEFT);
            put("Mã "+(title.equals("ĐƠN THUỐC")?"đơn":"phiếu")+"  "+code,RIGHT-220,y,220,11,true,TextAlignment.RIGHT);
            put("397 Nguyễn Kiệm, Phường Đức Nhuận, TP. Hồ Chí Minh",MARGIN+48,y+18,BODY-48,10,false,TextAlignment.LEFT);
            put("Điện thoại  028 6263 6464",MARGIN+48,y+32,BODY-48,10,false,TextAlignment.LEFT);
            y+=54;line();
            y+=10;put(title,MARGIN,y,BODY,21,true,TextAlignment.CENTER);y+=29;
            put("Ngày khám  "+FormatUtil.ngay(p.getNgayKham()),MARGIN,y,BODY,12,false,TextAlignment.CENTER);y+=29;
            meta("Họ và tên",bn.getHoTen(),"Mã bệnh nhân",bn.getMaBenhNhan());
            meta("Ngày sinh",FormatUtil.ngay(bn.getNgaySinh()),"Giới tính",bn.getGioiTinh());
            meta("Điện thoại",bn.getSoDienThoai(),"Mã phiếu",p.getMaPhieuKham());
            field("Địa chỉ",bn.getDiaChi());gap(6);line();gap(8);
        }
        /** Thêm trang chứng từ và đặt lại vị trí bắt đầu in. */
        private void next() {
            sheet=new Pane();sheet.setMinSize(WIDTH,HEIGHT);sheet.setPrefSize(WIDTH,HEIGHT);sheet.setMaxSize(WIDTH,HEIGHT);
            sheet.resize(WIDTH,HEIGHT);sheet.setStyle("-fx-background-color:white;");
            sheets.add(sheet);y=MARGIN;
            if(sheets.size()>1) {
                put(title+"  ·  "+code,MARGIN,y,BODY,12,true,TextAlignment.LEFT);y+=19;line();y+=10;
            }
        }
        /**
         * Ngắt sang trang mới nếu phần nội dung sắp in không còn đủ chỗ.
         * @param h chiều cao cần dành trên trang
         */
        private void ensure(double h) {if(y+h>BOTTOM)next();}
        /**
         * Chừa khoảng trống dọc trên trang in.
         * @param h khoảng cách dọc cần chừa
         */
        void gap(double h) {y+=h;}
        /** Vẽ đường phân cách tại vị trí hiện tại trên trang in. */
        private void line() {var rule=new Line(MARGIN,y,RIGHT,y);rule.setStroke(Color.LIGHTGRAY);sheet.getChildren().add(rule);}
        /**
         * Tạo đoạn chữ với chiều rộng, cỡ chữ và căn lề dùng khi in.
         * @param value giá trị cần xử lý
         * @param width chiều rộng để ngắt dòng
         * @param size kích thước hiển thị
         * @param bold dùng chữ đậm
         * @param alignment cách căn văn bản
         * @return đoạn văn bản đã định dạng
         */
        private Text text(String value,double width,int size,boolean bold,TextAlignment alignment) {
            var t=new Text(value);t.setFont(Font.font("Times New Roman",bold?FontWeight.BOLD:FontWeight.NORMAL,size));
            t.setFill(Color.web("#17202a"));t.setWrappingWidth(width);t.setTextAlignment(alignment);return t;
        }
        /**
         * Đặt văn bản lên trang và đo chiều cao phần vừa đặt.
         * @param value giá trị cần xử lý
         * @param x tọa độ ngang
         * @param top tọa độ mép trên
         * @param width chiều rộng
         * @param size kích thước hiển thị
         * @param bold dùng chữ đậm
         * @param alignment cách căn văn bản
         * @return chiều cao phần nội dung vừa đặt
         */
        private double put(String value,double x,double top,double width,int size,boolean bold,TextAlignment alignment) {
            var t=text(value,width,size,bold,alignment);t.relocate(x,top);sheet.getChildren().add(t);return t.getLayoutBounds().getHeight();
        }
        /**
         * In các cặp nhãn và giá trị thông tin bệnh nhân trên một hàng.
         * @param l nhãn bên trái
         * @param a giá trị bên trái
         * @param r nhãn bên phải
         * @param b giá trị bên phải
         */
        private void meta(String l,String a,String r,String b) {
            double col=BODY*.54;
            double h=put(l+"   "+Objects.toString(a,""),MARGIN,y,col-10,12,false,TextAlignment.LEFT);
            double h2=put(r+"   "+Objects.toString(b,""),MARGIN+col,y,BODY-col,12,false,TextAlignment.LEFT);
            y+=Math.max(h,h2)+4;
        }
        /**
         * In tên mục và dành khoảng trống trước phần nội dung.
         * @param label nội dung nhãn
         */
        void heading(String label) {ensure(44);y+=6;y+=put(label,MARGIN,y,BODY,15,true,TextAlignment.LEFT)+5;}
        /**
         * In tên trường và nội dung lên chứng từ.
         * @param label nội dung nhãn
         * @param value giá trị cần xử lý
         */
        void field(String label,String value) {if(value!=null&&!value.isBlank())paragraph(label+"   "+value,false);}
        /**
         * In dòng thông tin có tên trường và giá trị tương ứng.
         * @param name tên dùng cho thao tác
         * @param value giá trị cần xử lý
         */
        void pair(String name,String value) {
            double col=BODY*.71;
            double h=Math.max(text(name,col-8,13,true,TextAlignment.LEFT).getLayoutBounds().getHeight(),
                    text(value,BODY-col,12,true,TextAlignment.RIGHT).getLayoutBounds().getHeight());
            ensure(h+22);put(name,MARGIN,y,col-8,13,true,TextAlignment.LEFT);
            put(value,MARGIN+col,y,BODY-col,12,true,TextAlignment.RIGHT);y+=h+4;
        }
        /**
         * Ngắt nội dung dài thành các dòng vừa chiều rộng trang in.
         * @param value giá trị cần xử lý
         * @param bold dùng chữ đậm
         */
        void paragraph(String value,boolean bold) {
            if(value==null||value.isBlank())return;
            // Wrap long notes before placing each line so that text can continue on a new page.
            for(String para:value.split("\\R",-1)) {
                var line=new StringBuilder();
                var breaks=java.text.BreakIterator.getLineInstance(Locale.forLanguageTag("vi"));
                breaks.setText(para);
                for(int start=breaks.first(),end=breaks.next();end!=java.text.BreakIterator.DONE;start=end,end=breaks.next()) {
                    String word=para.substring(start,end);
                    if(line.length()>0 && text(line+word,0,12,bold,TextAlignment.LEFT).getLayoutBounds().getWidth()>BODY) {
                        paragraphLine(line.toString().stripTrailing(),bold);line.setLength(0);
                    }
                    if(text(word,0,12,bold,TextAlignment.LEFT).getLayoutBounds().getWidth()>BODY) {
                        for(int cp:word.codePoints().toArray()) {
                            String ch=Character.toString(cp);
                            if(text(line+ch,0,12,bold,TextAlignment.LEFT).getLayoutBounds().getWidth()>BODY) {
                                paragraphLine(line.toString(),bold);line.setLength(0);
                            }
                            line.append(ch);
                        }
                    } else line.append(word);
                }
                paragraphLine(line.toString().stripTrailing(),bold);
            }
            y+=3;
        }
        /**
         * Đặt một dòng văn bản lên trang và cập nhật vị trí dòng kế tiếp.
         * @param value giá trị cần xử lý
         * @param bold dùng chữ đậm
         */
        private void paragraphLine(String value,boolean bold) {
            ensure(16);put(value,MARGIN,y,BODY+1,12,bold,TextAlignment.LEFT);y+=15;
        }
        /**
         * Dành chỗ cho ngày ký và chữ ký ở cuối chứng từ.
         * @param role chức danh hiển thị
         * @param p phiếu khám
         */
        void signature(String role,PhieuKham p) {
            ensure(102);y+=12;
            LocalDate date=p.getNgayKham();
            if(date!=null)put("Ngày "+date.getDayOfMonth()+" tháng "+date.getMonthValue()+" năm "+date.getYear(),RIGHT-210,y,210,12,false,TextAlignment.CENTER);
            put(role,RIGHT-210,y+18,210,13,true,TextAlignment.CENTER);
            put("(Ký, ghi rõ họ tên)",RIGHT-210,y+35,210,11,false,TextAlignment.CENTER);
            put(Objects.toString(p.getTenBacSi(),""),RIGHT-210,y+72,210,13,true,TextAlignment.CENTER);
        }
        /**
         * Lấy các trang đã dàn để xem trước hoặc in.
         * @return danh sách khung nội dung
         */
        List<Pane> pages() {
            for(int i=0;i<sheets.size();i++) {
                sheet=sheets.get(i);put(code+"   ·   "+(i+1)+" / "+sheets.size(),MARGIN,HEIGHT-30,BODY,10,false,TextAlignment.RIGHT);
            }
            return sheets;
        }
    }
}
