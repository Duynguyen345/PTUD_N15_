package gui;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.stage.FileChooser;
import main.App;
import bus.BaoCao_BUS;
import util.AlertUtil;
import util.BaoCaoCsv;
import util.FormatUtil;

/** UC008 - Bao cao luot kham + tan suat dich vu + xuat CSV (UTF-8 BOM, ';'). */
public class GD_BaoCao_Controller {

    @FXML private DatePicker dp_tuNgay;
    @FXML private DatePicker dp_denNgay;
    @FXML private ComboBox<String> cbb_bacSi;
    @FXML private ComboBox<String> cbb_phong;
    @FXML private ComboBox<String> cbb_trangThai;
    @FXML private Label lb_kpiTongLuot, lb_kpiHoanTat, lb_kpiTrungBinh, lb_kpiTongDichVu, lb_kpiTopDichVu;
    @FXML private BarChart<String, Number> chart_luotKham;
    @FXML private BarChart<String, Number> chart_dichVu;
    @FXML private NumberAxis yAxisLuotKham;
    @FXML private NumberAxis yAxisDichVu;
    @FXML private TableView<Object[]> table_luotKham;
    @FXML private TableView<Object[]> table_tanSuat;
    @FXML private TableColumn<Object[], String> cl_ngay, cl_soLuot, cl_hoanTat, cl_chuaXong;
    @FXML private TableColumn<Object[], String> cl_dv, cl_soLan, cl_soPhieu, cl_tyLe;

    private final Map<String, String> mapBacSi = new LinkedHashMap<>();
    private final Map<String, String> mapPhong = new LinkedHashMap<>();
    private ArrayList<Object[]> duLieuLuotKham = new ArrayList<>();
    private ArrayList<Object[]> duLieuTanSuat = new ArrayList<>();
    private int tongSoLuongDichVu = 0;

    @FXML
    private void initialize() {
        BacSiDialog.dinhDangNgay(dp_tuNgay);
        BacSiDialog.dinhDangNgay(dp_denNgay);

        cl_ngay.setCellValueFactory(cd -> new SimpleStringProperty(FormatUtil.ngay((LocalDate) cd.getValue()[0])));
        cl_soLuot.setCellValueFactory(cd -> new SimpleStringProperty(String.valueOf(cd.getValue()[1])));
        cl_hoanTat.setCellValueFactory(cd -> new SimpleStringProperty(String.valueOf(cd.getValue()[2])));
        cl_chuaXong.setCellValueFactory(cd -> new SimpleStringProperty(String.valueOf(cd.getValue()[3])));

        cl_dv.setCellValueFactory(cd -> new SimpleStringProperty(String.valueOf(cd.getValue()[0])));
        cl_soLan.setCellValueFactory(cd -> new SimpleStringProperty(String.valueOf(cd.getValue()[1])));
        cl_soPhieu.setCellValueFactory(cd -> new SimpleStringProperty(String.valueOf(cd.getValue()[2])));
        cl_tyLe.setCellValueFactory(cd -> {
            int sl = ((Number) cd.getValue()[1]).intValue();
            String pct = tongSoLuongDichVu == 0 ? "0.0%" : String.format(Locale.US, "%.1f%%", sl * 100.0 / tongSoLuongDichVu);
            return new SimpleStringProperty(pct);
        });

        table_luotKham.setPlaceholder(new Label("Chưa có dữ liệu lượt khám trong khoảng thời gian đã chọn."));
        table_tanSuat.setPlaceholder(new Label("Chưa có dữ liệu chỉ định dịch vụ trong khoảng thời gian đã chọn."));

        napBoLoc();
        dp_tuNgay.setValue(LocalDate.now().minusDays(6));
        dp_denNgay.setValue(LocalDate.now());
        cbb_bacSi.setOnAction(e -> xemImLang());
        cbb_phong.setOnAction(e -> xemImLang());
        cbb_trangThai.setOnAction(e -> xemImLang());
        xemImLang();
    }

    private void napBoLoc() {
        mapBacSi.clear();
        cbb_bacSi.getItems().setAll("Tất cả bác sĩ");
        try {
            for (String[] bs : BaoCao_BUS.danhSachBacSi(App.session)) {
                String label = bs[0] + " · " + bs[1];
                mapBacSi.put(label, bs[0]);
                cbb_bacSi.getItems().add(label);
            }
        } catch (RuntimeException ignored) { }
        cbb_bacSi.getSelectionModel().selectFirst();

        mapPhong.clear();
        cbb_phong.getItems().setAll("Tất cả phòng");
        try {
            for (String[] p : BaoCao_BUS.danhSachPhong(App.session)) {
                String label = p[0] + " · " + p[1];
                mapPhong.put(label, p[0]);
                cbb_phong.getItems().add(label);
            }
        } catch (RuntimeException ignored) { }
        cbb_phong.getSelectionModel().selectFirst();

        cbb_trangThai.getItems().setAll("Tất cả trạng thái", "Hoàn tất", "Đang khám", "Chờ khám");
        cbb_trangThai.getSelectionModel().selectFirst();
    }

    @FXML private void chonHomNay() {
        LocalDate n = LocalDate.now();
        dp_tuNgay.setValue(n); dp_denNgay.setValue(n);
        xemImLang();
    }

    @FXML private void chon7Ngay() {
        LocalDate n = LocalDate.now();
        dp_tuNgay.setValue(n.minusDays(6)); dp_denNgay.setValue(n);
        xemImLang();
    }

    @FXML private void chonThangNay() {
        LocalDate n = LocalDate.now();
        dp_tuNgay.setValue(n.withDayOfMonth(1)); dp_denNgay.setValue(n.withDayOfMonth(n.lengthOfMonth()));
        xemImLang();
    }

    @FXML private void xem() {
        taiBaoCao(true);
    }

    private void xemImLang() {
        taiBaoCao(false);
    }

    private String maTrangThai() {
        return switch (cbb_trangThai.getSelectionModel().getSelectedIndex()) {
            case 1 -> "HOAN_TAT";
            case 2 -> "DANG_KHAM";
            case 3 -> "CHO_KHAM";
            default -> null;
        };
    }

    private void taiBaoCao(boolean thongBaoRong) {
        try {
            LocalDate tu = dp_tuNgay.getValue();
            LocalDate den = dp_denNgay.getValue();
            String maBs = mapBacSi.get(cbb_bacSi.getValue());
            String maPhong = mapPhong.get(cbb_phong.getValue());
            String tt = maTrangThai();

            duLieuLuotKham = BaoCao_BUS.thongKeLuotKham(App.session, tu, den, maBs, maPhong, tt);
            duLieuTanSuat = BaoCao_BUS.thongKeTanSuatDichVu(App.session, tu, den, maBs, maPhong, tt);
            tongSoLuongDichVu = duLieuTanSuat.stream().mapToInt(r -> ((Number) r[1]).intValue()).sum();

            nap(table_luotKham, duLieuLuotKham);
            nap(table_tanSuat, duLieuTanSuat);
            napKpi(tu, den);
            napChartLuotKham();
            napChartDichVu();

            if (thongBaoRong && duLieuLuotKham.isEmpty() && duLieuTanSuat.isEmpty()) {
                AlertUtil.baoThongTin("Không có dữ liệu trong khoảng đã chọn.");
            }
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }

    private void napKpi(LocalDate tu, LocalDate den) {
        int tongLuot = duLieuLuotKham.stream().mapToInt(r -> ((Number) r[1]).intValue()).sum();
        int hoanTat = duLieuLuotKham.stream().mapToInt(r -> ((Number) r[2]).intValue()).sum();
        long soNgay = Math.max(1, ChronoUnit.DAYS.between(tu, den) + 1);
        double tb = tongLuot / (double) soNgay;

        lb_kpiTongLuot.setText(String.valueOf(tongLuot));
        lb_kpiHoanTat.setText(hoanTat + (tongLuot > 0 ? String.format(Locale.US, " (%.0f%%)", hoanTat * 100.0 / tongLuot) : ""));
        lb_kpiTrungBinh.setText(String.format(Locale.US, "%.1f", tb));
        lb_kpiTongDichVu.setText(String.valueOf(tongSoLuongDichVu));
        lb_kpiTopDichVu.setText(duLieuTanSuat.isEmpty() ? "—"
                : duLieuTanSuat.get(0)[0] + " (" + duLieuTanSuat.get(0)[1] + ")");
    }

    private void nap(TableView<Object[]> table, ArrayList<Object[]> ds) {
        table.getItems().clear();
        table.setItems(FXCollections.observableArrayList(ds));
    }

    private void cauHinhTrucNguyen(NumberAxis axis, int maxVal) {
        int step = maxVal <= 5 ? 1 : maxVal <= 15 ? 2 : maxVal <= 50 ? 5 : Math.max(10, ((maxVal / 5) + 4) / 5 * 5);
        int upper = Math.max(step, ((maxVal / step) + 1) * step);
        axis.setLowerBound(0);
        axis.setUpperBound(upper);
        axis.setTickUnit(step);
    }

    private void napChartLuotKham() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Lượt khám");
        int maxVal = 0;
        for (Object[] row : duLieuLuotKham) {
            String ngayStr = FormatUtil.ngay((LocalDate) row[0]);
            int tong = ((Number) row[1]).intValue();
            int ht = ((Number) row[2]).intValue();
            int chua = ((Number) row[3]).intValue();
            maxVal = Math.max(maxVal, tong);
            XYChart.Data<String, Number> point = new XYChart.Data<>(ngayStr, tong);
            point.nodeProperty().addListener((o, cu, node) -> {
                if (node != null) {
                    Tooltip.install(node, new Tooltip(ngayStr + "\nTổng: " + tong + " lượt · Hoàn tất: " + ht + " · Đang/Chờ: " + chua));
                }
            });
            series.getData().add(point);
        }
        cauHinhTrucNguyen(yAxisLuotKham, maxVal);
        chart_luotKham.getData().clear();
        chart_luotKham.getData().add(series);
    }

    private void napChartDichVu() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Tổng số lượng");
        int maxVal = 0;
        int limit = Math.min(10, duLieuTanSuat.size());
        for (int i = 0; i < limit; i++) {
            Object[] row = duLieuTanSuat.get(i);
            String tenDayDu = String.valueOf(row[0]);
            String nhan = tenDayDu.length() > 20 ? tenDayDu.substring(0, 19) + "…" : tenDayDu;
            int sl = ((Number) row[1]).intValue();
            int soPhieu = ((Number) row[2]).intValue();
            maxVal = Math.max(maxVal, sl);
            String pct = tongSoLuongDichVu == 0 ? "0.0%" : String.format(Locale.US, "%.1f%%", sl * 100.0 / tongSoLuongDichVu);
            XYChart.Data<String, Number> point = new XYChart.Data<>(nhan, sl);
            point.nodeProperty().addListener((o, cu, node) -> {
                if (node != null) {
                    Tooltip.install(node, new Tooltip(tenDayDu + "\nTổng số lượng: " + sl + " · Số phiếu: " + soPhieu + " (" + pct + ")"));
                }
            });
            series.getData().add(point);
        }
        cauHinhTrucNguyen(yAxisDichVu, maxVal);
        chart_dichVu.getData().clear();
        chart_dichVu.getData().add(series);
    }

    @FXML
    private void xuatCsv() {
        if (duLieuLuotKham.isEmpty() && duLieuTanSuat.isEmpty()) {
            AlertUtil.baoLoi("Chưa có dữ liệu - bấm Xem trước khi xuất CSV.");
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Xuất báo cáo CSV");
        fc.setInitialFileName("baocao_luotkham_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = fc.showSaveDialog(chart_luotKham.getScene() == null ? null
                : chart_luotKham.getScene().getWindow());
        if (file == null) return;
        try {
            String noiDung = BaoCaoCsv.taoNoiDung(dp_tuNgay.getValue(), dp_denNgay.getValue(),
                    cbb_bacSi.getValue(), cbb_phong.getValue(), cbb_trangThai.getValue(),
                    duLieuLuotKham, duLieuTanSuat);
            Files.writeString(file.toPath(), noiDung, StandardCharsets.UTF_8);
            AlertUtil.baoThongTin("Đã xuất CSV: " + file.getAbsolutePath());
        } catch (IOException ex) {
            AlertUtil.baoLoi("Lỗi ghi file CSV: " + ex.getMessage());
        }
    }
}
