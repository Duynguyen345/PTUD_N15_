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

/** Điều khiển bộ lọc, biểu đồ lượt khám và xuất báo cáo dịch vụ. */
public class GD_BaoCao_Controller {

    /** Ô chọn ngày từ ngày. */
    @FXML private DatePicker dp_tuNgay;
    /** Ô chọn ngày ngày kết thúc. */
    @FXML private DatePicker dp_denNgay;
    /** Hộp chọn bác sĩ. */
    @FXML private ComboBox<String> cbb_bacSi;
    /** Hộp chọn phòng. */
    @FXML private ComboBox<String> cbb_phong;
    /** Hộp chọn trạng thái. */
    @FXML private ComboBox<String> cbb_trangThai;
    /** Các nhãn hiển thị của báo cáo. */
    @FXML private Label lb_kpiTongLuot, lb_kpiHoanTat, lb_kpiTrungBinh, lb_kpiTongDichVu, lb_kpiTopDichVu;
    /** Biểu đồ lượt khám. */
    @FXML private BarChart<String, Number> chart_luotKham;
    /** Biểu đồ dịch vụ. */
    @FXML private BarChart<String, Number> chart_dichVu;
    /** Trục tung biểu diễn số lượt khám. */
    @FXML private NumberAxis yAxisLuotKham;
    /** Trục tung biểu diễn tần suất dịch vụ. */
    @FXML private NumberAxis yAxisDichVu;
    /** Bảng lượt khám. */
    @FXML private TableView<Object[]> table_luotKham;
    /** Bảng tần suất. */
    @FXML private TableView<Object[]> table_tanSuat;
    /** Cột ngày, cột số lượt, cột hoàn tất và cột chưa hoàn tất. */
    @FXML private TableColumn<Object[], String> cl_ngay, cl_soLuot, cl_hoanTat, cl_chuaXong;
    /** Cột dịch vụ, cột số lần, cột số phiếu và cột tỷ lệ. */
    @FXML private TableColumn<Object[], String> cl_dv, cl_soLan, cl_soPhieu, cl_tyLe;

    /** Bảng ánh xạ bác sĩ. */
    private final Map<String, String> mapBacSi = new LinkedHashMap<>();
    /** Bảng ánh xạ phòng. */
    private final Map<String, String> mapPhong = new LinkedHashMap<>();
    /** Dữ liệu lượt khám. */
    private ArrayList<Object[]> duLieuLuotKham = new ArrayList<>();
    /** Dữ liệu tần suất. */
    private ArrayList<Object[]> duLieuTanSuat = new ArrayList<>();
    /** Tổng số lượng dịch vụ. */
    private int tongSoLuongDichVu = 0;

    /** Thiết lập dữ liệu và gắn sự kiện cho màn hình báo cáo. */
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

    /** Nạp bộ lọc. */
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

    /** Đặt ngày bắt đầu và ngày kết thúc báo cáo là hôm nay. */
    @FXML private void chonHomNay() {
        LocalDate n = LocalDate.now();
        dp_tuNgay.setValue(n); dp_denNgay.setValue(n);
        xemImLang();
    }

    /** Đặt bộ lọc báo cáo cho bảy ngày gần nhất. */
    @FXML private void chon7Ngay() {
        LocalDate n = LocalDate.now();
        dp_tuNgay.setValue(n.minusDays(6)); dp_denNgay.setValue(n);
        xemImLang();
    }

    /** Đặt bộ lọc báo cáo cho tháng hiện tại. */
    @FXML private void chonThangNay() {
        LocalDate n = LocalDate.now();
        dp_tuNgay.setValue(n.withDayOfMonth(1)); dp_denNgay.setValue(n.withDayOfMonth(n.lengthOfMonth()));
        xemImLang();
    }

    /** Áp dụng bộ lọc đang chọn và hiển thị số liệu báo cáo. */
    @FXML private void xem() {
        taiBaoCao(true);
    }

    /** Cập nhật báo cáo theo bộ lọc và xử lý lỗi khi nạp tự động. */
    private void xemImLang() {
        taiBaoCao(false);
    }

    /**
     * Chuyển trạng thái được chọn thành mã dùng để lọc dữ liệu.
     * @return mã trạng thái
     */
    private String maTrangThai() {
        return switch (cbb_trangThai.getSelectionModel().getSelectedIndex()) {
            case 1 -> "HOAN_TAT";
            case 2 -> "DANG_KHAM";
            case 3 -> "CHO_KHAM";
            default -> null;
        };
    }

    /**
     * Đọc số liệu theo bộ lọc và cập nhật màn hình báo cáo.
     * @param thongBaoRong thông báo rỗng
     */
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

    /**
     * Tổng hợp các chỉ số hiển thị từ dữ liệu báo cáo.
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     */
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

    /**
     * Thay các dòng của bảng bằng kết quả báo cáo mới.
     * @param table bảng hiển thị dữ liệu
     * @param ds các dòng báo cáo theo thứ tự cột của bảng
     */
    private void nap(TableView<Object[]> table, ArrayList<Object[]> ds) {
        table.getItems().clear();
        table.setItems(FXCollections.observableArrayList(ds));
    }

    /**
     * Thiết lập trục số nguyên cho biểu đồ lượt khám.
     * @param axis trục số cần định dạng
     * @param maxVal giá trị lớn nhất trong chuỗi số liệu
     */
    private void cauHinhTrucNguyen(NumberAxis axis, int maxVal) {
        int step = maxVal <= 5 ? 1 : maxVal <= 15 ? 2 : maxVal <= 50 ? 5 : Math.max(10, ((maxVal / 5) + 4) / 5 * 5);
        int upper = Math.max(step, ((maxVal / step) + 1) * step);
        axis.setLowerBound(0);
        axis.setUpperBound(upper);
        axis.setTickUnit(step);
    }

    /** Nạp biểu đồ lượt khám. */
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

    /** Nạp biểu đồ dịch vụ. */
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

    /** Xuất số liệu báo cáo đang hiển thị ra tệp CSV. */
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
