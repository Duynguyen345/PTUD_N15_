package gui;

import entity.*;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.print.PrinterJob;
import javafx.stage.Window;
import java.util.*;
import util.FormatUtil;

final class DonThuocView {
    private DonThuocView() {}
    static void xem(Window owner, PhieuKham phieu, BenhNhan benhNhan, List<ChiTietCapThuoc> thuoc) {
        if (thuoc.isEmpty()) throw new IllegalArgumentException("Đơn thuốc chưa có thuốc.");
        var page = trang(phieu,benhNhan,thuoc);
        var dialog = new Dialog<Void>();
        dialog.initOwner(owner);dialog.setTitle("Đơn thuốc · DT-"+phieu.getMaPhieuKham());
        var print = BangNghiepVu.button("In đơn thuốc", () -> {
            var job = PrinterJob.createPrinterJob();
            if (job == null) throw new IllegalStateException("Chưa có máy in.");
            if (!job.showPrintDialog(dialog.getDialogPane().getScene().getWindow())) return;
            var layout = job.getJobSettings().getPageLayout();
            var content = trang(phieu,benhNhan,thuoc);
            content.setPrefWidth(layout.getPrintableWidth());
            content.setMaxWidth(layout.getPrintableWidth());
            new javafx.scene.Scene(content);content.applyCss();content.layout();
            var nodes = new ArrayList<>(content.getChildren());content.getChildren().clear();
            var sheet = new VBox(8);sheet.setPrefWidth(layout.getPrintableWidth());
            double height = 0;
            for (var node : nodes) {
                double h = node.prefHeight(layout.getPrintableWidth()) + 8;
                if (height+h>layout.getPrintableHeight() && !sheet.getChildren().isEmpty()) {
                    if (!job.printPage(sheet)) { job.cancelJob(); return; }
                    sheet.getChildren().clear();height=0;
                }
                sheet.getChildren().add(node);height+=h;
            }
            if (!job.printPage(sheet)) {job.cancelJob();return;}
            job.endJob();
        });
        var scroll = new ScrollPane(page);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(650);
        dialog.getDialogPane().setContent(new VBox(10,print,scroll));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);dialog.showAndWait();
    }
    private static Label text(String value, String style) {
        var label = new Label(value);label.setWrapText(true);label.setMaxWidth(Double.MAX_VALUE);label.setStyle(style);return label;
    }
    private static VBox trang(PhieuKham p, BenhNhan b,List<ChiTietCapThuoc> thuoc) {
        var page = new VBox(12);page.setPadding(new Insets(24));page.setPrefWidth(650);
        page.setStyle("-fx-background-color: white; -fx-font-family: 'Times New Roman'; -fx-font-size: 14; -fx-text-fill: #111;");
        page.getChildren().addAll(text("PHÒNG KHÁM NHA KHOA SÀI GÒN", "-fx-font-weight: bold;"),
                text("ĐƠN THUỐC", "-fx-font-size: 24; -fx-font-weight: bold; -fx-alignment: center;"),
                text(Objects.toString(p.getTenDonThuoc(),""),"-fx-alignment: center;"),
                text("Mã đơn DT-"+p.getMaPhieuKham()+"     Ngày khám "+FormatUtil.ngay(p.getNgayKham()),""),
                text("Hồ sơ "+b.getMaBenhNhan()+"     Họ tên "+b.getHoTen(),""),
                text("Ngày sinh "+FormatUtil.ngay(b.getNgaySinh())+"     Điện thoại "+Objects.toString(b.getSoDienThoai(),""),""),
                text("Địa chỉ "+Objects.toString(b.getDiaChi(),""),""),
                text("Chẩn đoán  "+Objects.toString(p.getChanDoan(),""),"-fx-font-weight: bold;"));
        for (int i=0;i<thuoc.size();i++) {
            var t=thuoc.get(i);
            page.getChildren().add(text((i+1)+". "+t.getTenThuoc()+"   "+Objects.toString(t.getHamLuongDangDung(),"")
                    +"     "+t.getSoLuong()+" "+t.getDonViTinh()+"\n     "+t.getHuongDanString(),""));
        }
        page.getChildren().addAll(text("Lời dặn", "-fx-font-weight: bold;"),
                text(Objects.toString(p.getDanDo(),""),""),text(Objects.toString(p.getGhiChuThuocTuMua(),""),""),
                text("Bác sĩ kê đơn\n\n\n"+p.getTenBacSi(),"-fx-alignment: center-right;"));
        return page;
    }
}
