package gui;

import bus.SoThu_BUS;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Line;
import javafx.stage.Window;
import main.App;
import util.FormatUtil;

import java.math.BigDecimal;
import java.util.List;

/**
 * Mẫu Hóa đơn thanh toán chuẩn (tham khảo cấu trúc Bill.fxml / BillController Nhóm 11):
 * Render trực tiếp bằng JavaFX controls + TableView thật (không dùng ảnh tĩnh hay TextArea),
 * hỗ trợ đầy đủ tổng tiền dịch vụ, giảm giá, các đợt thanh toán, công nợ còn lại và in ấn.
 */
public final class HoaDonBillView {

    /** Dùng lớp qua các thành viên tĩnh. */
    private HoaDonBillView() {}

    /**
     * Hiển thị hóa đơn bill.
     * @param owner cửa sổ chủ của hộp thoại
     * @param phieu phiếu khám đang xử lý
     */
    public static void hienThi(Window owner, SoThu_BUS.PhieuThu phieu) {
        hienThi(owner, phieu, null, null);
    }

    /**
     * Hiển thị hóa đơn bill.
     * @param owner cửa sổ chủ của hộp thoại
     * @param phieu phiếu khám đang xử lý
     * @param tienKhachDua số tiền khách đã đưa
     * @param tienThua tiền thừa
     */
    public static void hienThi(Window owner, SoThu_BUS.PhieuThu phieu, BigDecimal tienKhachDua, BigDecimal tienThua) {
        String maHD = phieu.hoaDon().get(0);
        VBox billSheet = taoSheet(phieu, tienKhachDua, tienThua);

        // Ước lượng chiều cao nội dung để mở vừa khít 1 màn hình, không cần kéo cuộn với hóa đơn thông thường
        int soDongDv = Math.max(1, phieu.dichVu().rows().size());
        int soDongDot = phieu.dotThu().rows().size();
        boolean coTienKhach = tienKhachDua != null && tienKhachDua.signum() > 0;
        double estHeight = 415
                + soDongDv * 30
                + (soDongDot > 0 ? 78 + soDongDot * 28 : 0)
                + (coTienKhach ? 48 : 0);
        double maxViewport = Math.max(520, javafx.stage.Screen.getPrimary().getVisualBounds().getHeight() - 145);
        boolean needScroll = estHeight > maxViewport;

        Node content;
        if (needScroll) {
            ScrollPane scroll = new ScrollPane(billSheet);
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scroll.setPrefViewportWidth(670);
            scroll.setPrefViewportHeight(maxViewport);
            scroll.setStyle("-fx-background-color: #F1F5F9; -fx-padding: 10;");
            content = scroll;
        } else {
            StackPane frame = new StackPane(billSheet);
            frame.setPadding(new Insets(10, 12, 6, 12));
            frame.setStyle("-fx-background-color: #F1F5F9;");
            content = frame;
        }

        Dialog<Void> dlg = new Dialog<>();
        if (owner != null) dlg.initOwner(owner);
        dlg.setTitle("Hóa đơn thanh toán · " + maHD);
        dlg.setResizable(true);
        dlg.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        dlg.getDialogPane().getStyleClass().add("reception-dialog");
        dlg.getDialogPane().setContent(content);

        ButtonType printType = new ButtonType("In hóa đơn", ButtonBar.ButtonData.OTHER);
        dlg.getDialogPane().getButtonTypes().addAll(printType, ButtonType.CLOSE);
        Button btnIn = (Button) dlg.getDialogPane().lookupButton(printType);
        btnIn.getStyleClass().add("btn-primary");
        btnIn.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            e.consume();
            try {
                inBill(owner, phieu, tienKhachDua, tienThua);
            } catch (RuntimeException ex) {
                util.AlertUtil.baoLoi(ex.getMessage());
            }
        });
        Button btnClose = (Button) dlg.getDialogPane().lookupButton(ButtonType.CLOSE);
        if (btnClose != null) btnClose.setText("Đóng");
        dlg.showAndWait();
    }

    /**
     * In hóa đơn đang xem sau khi người dùng chọn máy in.
     * @param owner cửa sổ chủ của hộp thoại
     * @param phieu phiếu khám đang xử lý
     * @param tienKhachDua số tiền khách đã đưa
     * @param tienThua tiền thừa
     */
    private static void inBill(Window owner, SoThu_BUS.PhieuThu phieu, BigDecimal tienKhachDua, BigDecimal tienThua) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) throw new IllegalStateException("Chưa có máy in được cài đặt.");
        if (!job.showPrintDialog(owner)) return;
        VBox page = taoSheet(phieu, tienKhachDua, tienThua);
        new javafx.scene.Scene(page);
        page.applyCss();
        page.layout();
        var layout = job.getJobSettings().getPageLayout();
        double pw = page.getBoundsInParent().getWidth();
        double ph = page.getBoundsInParent().getHeight();
        double scale = Math.min(1.0, Math.min(layout.getPrintableWidth() / Math.max(1, pw),
                layout.getPrintableHeight() / Math.max(1, ph)));
        page.getTransforms().add(new javafx.scene.transform.Scale(scale, scale));
        if (job.printPage(layout, page)) job.endJob();
        else job.cancelJob();
    }

    /**
     * Tạo trang in.
     * @param phieu phiếu khám đang xử lý
     * @param tienKhachDua số tiền khách đã đưa
     * @param tienThua tiền thừa
     * @return khung bố trí theo chiều dọc
     */
    public static VBox taoSheet(SoThu_BUS.PhieuThu phieu, BigDecimal tienKhachDua, BigDecimal tienThua) {
        var h = phieu.hoaDon();
        String maHD = h.get(0);
        String ngayLap = h.size() > 9 && !h.get(9).isBlank() ? LeTanUI.thoiDiem(h.get(9)) : h.get(1);
        String tenBN = h.get(2);
        String maBN = h.get(3);
        String sdt = h.get(4);
        BigDecimal giamGia = new BigDecimal(h.get(5));
        BigDecimal tongThanhToan = new BigDecimal(h.get(6));
        BigDecimal daThu = new BigDecimal(h.get(7));
        BigDecimal conNo = new BigDecimal(h.get(8));
        BigDecimal tongDichVu = tongThanhToan.add(giamGia);
        String maPK = h.size() > 10 ? h.get(10) : "";
        String tenBS = h.size() > 11 ? h.get(11) : "";
        String trangThai = h.size() > 12 ? h.get(12)
                : (conNo.signum() == 0 ? "Đã thanh toán" : daThu.signum() > 0 ? "Còn nợ" : "Chưa thanh toán");
        String thuNgan = App.session != null ? App.session.getHoTen() : (h.size() > 13 ? h.get(13) : "—");

        VBox sheet = new VBox(8);
        sheet.setPrefWidth(650);
        sheet.setMaxWidth(650);
        sheet.setPadding(new Insets(16, 22, 14, 22));
        sheet.setStyle("-fx-background-color: white; -fx-border-color: #CBD5E1; -fx-border-width: 1; -fx-background-radius: 6; -fx-border-radius: 6;");

        // 1. Header phòng khám (theo mẫu Bill.fxml Nhóm 11)
        HBox clinicHeader = new HBox(12);
        clinicHeader.setAlignment(Pos.CENTER);
        var logoUrl = App.class.getResource("/pic/logo_glow.png");
        if (logoUrl != null) {
            ImageView logo = new ImageView(new Image(logoUrl.toString()));
            logo.setFitWidth(42);
            logo.setFitHeight(42);
            logo.setPreserveRatio(true);
            clinicHeader.getChildren().add(logo);
        }
        VBox clinicInfo = new VBox(1);
        clinicInfo.setAlignment(Pos.CENTER_LEFT);
        clinicInfo.getChildren().addAll(
                lbl("PHÒNG KHÁM NHA KHOA SÀI GÒN", 16.5, "#0F3D6E", true),
                lbl("397 Nguyễn Kiệm, Phường Đức Nhuận, TP. Hồ Chí Minh", 11.5, "#475569", false),
                lbl("TEL: 028 6263 6464  ·  Website: nhakhoasaigon.vn", 11.5, "#475569", false));
        clinicHeader.getChildren().add(clinicInfo);

        // 2. Tiêu đề + trạng thái
        Label title = lbl("HÓA ĐƠN THANH TOÁN", 17, "#0F172A", true);
        Label statusBadge = new Label(switch (trangThai) {
            case "Đã thanh toán" -> "ĐÃ THANH TOÁN ĐỦ";
            case "Còn nợ" -> "THANH TOÁN MỘT PHẦN - CÒN NỢ";
            default -> "CHƯA THANH TOÁN";
        });
        statusBadge.setStyle(switch (trangThai) {
            case "Đã thanh toán" -> "-fx-background-color: #DCFCE7; -fx-text-fill: #15803D; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 10; -fx-background-radius: 999;";
            case "Còn nợ" -> "-fx-background-color: #FEE2E2; -fx-text-fill: #B91C1C; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 10; -fx-background-radius: 999;";
            default -> "-fx-background-color: #FEF3C7; -fx-text-fill: #B45309; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 10; -fx-background-radius: 999;";
        });
        VBox titleBox = new VBox(3, title, statusBadge);
        titleBox.setAlignment(Pos.CENTER);

        // 3. Thông tin chung 2 cột
        GridPane meta = new GridPane();
        meta.setHgap(14);
        meta.setVgap(3);
        ColumnConstraints c0 = new ColumnConstraints(94);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints(94);
        ColumnConstraints c3 = new ColumnConstraints();
        c3.setHgrow(Priority.ALWAYS);
        meta.getColumnConstraints().addAll(c0, c1, c2, c3);

        meta.addRow(0, metaKey("Mã hóa đơn:"), metaVal(maHD), metaKey("Nhân viên:"), metaVal(thuNgan));
        meta.addRow(1, metaKey("Thời gian lập:"), metaVal(ngayLap), metaKey("Phiếu khám:"), metaVal(maPK.isBlank() ? "—" : maPK));
        meta.addRow(2, metaKey("Khách hàng:"), metaVal(tenBN), metaKey("Mã bệnh nhân:"), metaVal(maBN));
        meta.addRow(3, metaKey("Số điện thoại:"), metaVal(sdt.isBlank() ? "—" : sdt), metaKey("Bác sĩ ĐT:"), metaVal(tenBS.isBlank() ? "—" : tenBS));

        // 4. Bảng chi tiết dịch vụ (TableView thật)
        Label secDv = lbl("THÔNG TIN DỊCH VỤ ĐIỀU TRỊ", 12.5, "#0F3D6E", true);
        TableView<List<String>> tableDv = new TableView<>();
        tableDv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableDv.setStyle("-fx-font-size: 12px;");
        var rowsDv = phieu.dichVu().rows();
        tableDv.setItems(FXCollections.observableArrayList(rowsDv));
        tableDv.setFixedCellSize(30);
        tableDv.setPrefHeight(36 + Math.max(1, rowsDv.size()) * 30 + 6);
        tableDv.setMinHeight(tableDv.getPrefHeight());

        var colStt = col("STT", 46, r -> String.valueOf(rowsDv.indexOf(r) + 1), Pos.CENTER);
        var colTen = col("Tên dịch vụ", 215, r -> r.get(0), Pos.CENTER_LEFT);
        var colRang = col("Răng", 52, r -> r.get(1).isBlank() ? "—" : r.get(1), Pos.CENTER);
        var colSl = col("SL", 40, r -> r.get(2), Pos.CENTER);
        var colGia = col("Đơn giá", 108, r -> FormatUtil.tien(new BigDecimal(r.get(3))), Pos.CENTER_RIGHT);
        var colTT = col("Thành tiền", 116, r -> FormatUtil.tien(new BigDecimal(r.get(4))), Pos.CENTER_RIGHT);
        tableDv.getColumns().addAll(colStt, colTen, colRang, colSl, colGia, colTT);

        // 5. Khối tổng kết tài chính (căn phải gọn gàng như Bill.fxml)
        VBox summary = new VBox(3);
        summary.setPadding(new Insets(6, 12, 6, 12));
        summary.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 6; -fx-background-radius: 6;");
        summary.getChildren().add(summaryRow("Tổng tiền dịch vụ:", FormatUtil.tien(tongDichVu), "#334155", false, 12.5));
        if (giamGia.signum() > 0) {
            summary.getChildren().add(summaryRow("Giảm giá:", "- " + FormatUtil.tien(giamGia), "#15803D", false, 12.5));
        }
        summary.getChildren().add(divider("#CBD5E1"));
        summary.getChildren().add(summaryRow("TỔNG THANH TOÁN:", FormatUtil.tien(tongThanhToan), "#0F172A", true, 14));
        summary.getChildren().add(summaryRow("Đã thanh toán:", FormatUtil.tien(daThu), "#15803D", true, 13));
        summary.getChildren().add(summaryRow("Còn nợ:", FormatUtil.tien(conNo),
                conNo.signum() > 0 ? "#B91C1C" : "#15803D", true, 13.5));
        if (tienKhachDua != null && tienKhachDua.signum() > 0) {
            summary.getChildren().add(divider("#E2E8F0"));
            summary.getChildren().add(summaryRow("Tiền khách đưa (đợt này):", FormatUtil.tien(tienKhachDua), "#334155", false, 12.5));
            if (tienThua != null && tienThua.signum() >= 0) {
                summary.getChildren().add(summaryRow("Tiền thừa trả khách:", FormatUtil.tien(tienThua), "#0369A1", true, 12.5));
            }
        }

        sheet.getChildren().addAll(clinicHeader, divider("#0F3D6E"), titleBox, meta, divider("#E2E8F0"), secDv, tableDv, summary);

        // 6. Lịch sử các đợt thanh toán (nếu đã thu ít nhất 1 đợt)
        var rowsDot = phieu.dotThu().rows();
        if (!rowsDot.isEmpty()) {
            Label secDot = lbl("LỊCH SỬ CÁC ĐỢT THANH TOÁN (" + rowsDot.size() + " đợt)", 12, "#0F3D6E", true);
            TableView<List<String>> tableDot = new TableView<>();
            tableDot.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            tableDot.setStyle("-fx-font-size: 12px;");
            tableDot.setItems(FXCollections.observableArrayList(rowsDot));
            tableDot.setFixedCellSize(28);
            tableDot.setPrefHeight(36 + rowsDot.size() * 28 + 6);
            tableDot.setMinHeight(tableDot.getPrefHeight());
            tableDot.getColumns().addAll(
                    col("Đợt", 54, r -> "#" + (rowsDot.indexOf(r) + 1), Pos.CENTER),
                    col("Thời điểm", 150, r -> LeTanUI.thoiDiem(r.get(0)), Pos.CENTER_LEFT),
                    col("Hình thức", 120, r -> r.get(2), Pos.CENTER_LEFT),
                    col("Người thu", 96, r -> r.get(3), Pos.CENTER),
                    col("Số tiền", 136, r -> FormatUtil.tien(new BigDecimal(r.get(1))), Pos.CENTER_RIGHT));
            sheet.getChildren().addAll(secDot, tableDot);
        }

        // 7. Chân phiếu
        VBox footer = new VBox(1,
                lbl("CẢM ƠN QUÝ KHÁCH ĐÃ TIN TƯỞNG NHA KHOA SÀI GÒN", 12, "#0F172A", true),
                lbl("Hẹn gặp lại quý khách!", 11.5, "#64748B", false));
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(2, 0, 0, 0));
        sheet.getChildren().addAll(divider("#E2E8F0"), footer);
        return sheet;
    }

    /**
     * Tạo cột bảng để hiển thị một giá trị trên hóa đơn.
     * @param title tiêu đề hiển thị
     * @param width chiều rộng
     * @param extractor hàm lấy dữ liệu của cột
     * @param align cách căn lề
     * @return cột hiển thị
     */
    private static TableColumn<List<String>, String> col(String title, double width,
            java.util.function.Function<List<String>, String> extractor, Pos align) {
        TableColumn<List<String>, String> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        c.setSortable(false);
        c.setCellValueFactory(v -> new ReadOnlyStringWrapper(extractor.apply(v.getValue())));
        c.setCellFactory(tc -> new TableCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param item giá trị của dòng đang hiển thị
             * @param empty ô đang trống
             */
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(align);
            }
        });
        return c;
    }

    /**
     * Tạo dòng nhãn và số tiền trong phần tổng kết hóa đơn.
     * @param key khóa cần tra
     * @param value giá trị cần xử lý
     * @param color màu hiển thị
     * @param bold dùng chữ đậm
     * @param size kích thước hiển thị
     * @return khung bố trí theo chiều ngang
     */
    private static HBox summaryRow(String key, String value, String color, boolean bold, double size) {
        Label l = lbl(key, size, "#475569", bold);
        Label r = lbl(value, size, color, bold);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox box = new HBox(10, l, spacer, r);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /**
     * Tạo nhãn tên trường trong phần thông tin hóa đơn.
     * @param t văn bản
     * @return nhãn hiển thị
     */
    private static Label metaKey(String t) { return lbl(t, 12.5, "#64748B", false); }
    /**
     * Tạo nhãn giá trị trong phần thông tin hóa đơn.
     * @param t văn bản
     * @return nhãn hiển thị
     */
    private static Label metaVal(String t) { return lbl(t, 12.5, "#0F172A", true); }

    /**
     * Tạo đường phân cách giữa các phần trên hóa đơn.
     * @param color màu hiển thị
     * @return thành phần giao diện
     */
    private static Node divider(String color) {
        Line line = new Line(0, 0, 540, 0);
        line.setStyle("-fx-stroke: " + color + "; -fx-stroke-width: 1;");
        Region r = new Region();
        r.setPrefHeight(1);
        r.setMinHeight(1);
        r.setMaxHeight(1);
        r.setStyle("-fx-background-color: " + color + ";");
        return r;
    }

    /**
     * Tạo nhãn với màu và cỡ chữ dùng trên hóa đơn.
     * @param text nội dung văn bản
     * @param size kích thước hiển thị
     * @param color màu hiển thị
     * @param bold dùng chữ đậm
     * @return nhãn hiển thị
     */
    private static Label lbl(String text, double size, String color, boolean bold) {
        Label l = new Label(text == null ? "" : text);
        l.setWrapText(true);
        l.setStyle("-fx-font-size: " + size + "px; -fx-text-fill: " + color
                + "; -fx-font-weight: " + (bold ? "bold" : "normal") + ";");
        return l;
    }
}
