package gui;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javafx.fxml.FXML;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import entity.DuToanDichVu;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import bus.KeHoachDieuTri_BUS;
import bus.KhamBenh_BUS;
import entity.BenhNhan;
import entity.GhiNhanKham;
import entity.KeHoachDieuTri;
import entity.NhanVien;
import entity.PhieuKham;
import entity.TrangThaiPhieuKham;
import entity.KeHoachDieuTri.HangMuc;
import main.App;
import util.AlertUtil;
import util.FormatUtil;
import util.MaThongBao;
import util.ValidateUtil;

/** Thành phần bên trong màn khám/hồ sơ, không tạo menu điều hướng khác. */
public class GD_KeHoachDieuTri_Controller {
    /** Bảng kế hoạch. */
    @FXML
    private TableView<KeHoachDieuTri> table_keHoach;
    /** Bảng hạng mục. */
    @FXML
    private TableView<HangMuc> table_hangMuc;
    /** Nhãn tóm tất. */
    @FXML
    private Label lb_tomTat;
    /** Ô văn bản tiền do. */
    @FXML
    private TextArea ta_tienDo;
    /** Nút bộ kế hoạch. */
    @FXML
    private Button btn_boKeHoach;
    /** Phiếu. */
    private PhieuKham phieu;
    /** Mã định danh của bệnh nhân. */
    private String maBenhNhan;
    /** kế hoạch. */
    private KeHoachDieuTri keHoach;

    /** Thiết lập dữ liệu và gắn sự kiện cho màn hình kế hoạch điều trị. */
    @FXML
    private void initialize() {
        btn_boKeHoach.disableProperty().bind(table_keHoach.getSelectionModel().selectedItemProperty().isNull());
        BacSiDialog.cot(table_keHoach, "Kế hoạch", KeHoachDieuTri::getTenKeHoach, 260);
        BacSiDialog.cot(table_keHoach, "Bác sĩ", k -> k.getBacSi().getHoTen(), 160);
        BacSiDialog.cot(table_keHoach, "Trạng thái", k -> k.getTrangThai().toString(), 140);
        BacSiDialog.cot(table_keHoach, "Quyết định bệnh nhân", k -> k.getDongY().toString(), 150);
        BacSiDialog.cot(table_hangMuc, "Bước", h -> String.valueOf(h.getThuTu()), 55);
        BacSiDialog.cot(table_hangMuc, "Răng / vùng", HangMuc::getViTriString, 130);
        BacSiDialog.cot(table_hangMuc, "Dự kiến thực hiện", HangMuc::getNoiDung, 280);
        cotDichVuHangMuc(table_hangMuc);
        BacSiDialog.cot(table_hangMuc, "Dự toán", h -> FormatUtil.tien(h.getDuToan()), 130);
        BacSiDialog.cot(table_hangMuc, "Tiến độ", h -> h.getTrangThai().toString(), 140);
        table_keHoach.setPlaceholder(new Label("Chưa có kế hoạch điều trị"));
        table_keHoach.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null)
                chay(() -> nap(b));
        });
    }

    /**
     * Hiển thị kế hoạch điều trị.
     * @param p phiếu khám
     */
    public void hienThi(PhieuKham p) {
        phieu = p;
        maBenhNhan = p == null ? null : p.getMaBenhNhan();
        taiLai();
    }

    /**
     * Xem bệnh nhân.
     * @param ma mã định danh cần xử lý
     */
    public void xemBenhNhan(String ma) {
        phieu = null;
        maBenhNhan = ma;
        taiLai();
    }

    /**
     * Xác định cửa sổ chủ của màn hình đang mở.
     * @return cửa sổ chủ
     */
    private Window owner() {
        return table_keHoach.getScene().getWindow();
    }

    /**
     * Kiểm tra điều kiện chỉnh sửa của hồ sơ đang mở.
     * @return true nếu có thể chỉnh sửa phiếu đang mở
     */
    private boolean duocSua() {
        return phieu != null && phieu.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM
                && App.session.getMaNhanVien().equals(phieu.getMaNhanVien());
    }

    /** Nạp lại kế hoạch điều trị. */
    @FXML
    private void taiLai() {
        chay(() -> {
            keHoach = null;
            lb_tomTat.setText("");
            ta_tienDo.clear();
            table_hangMuc.getItems().clear();
            table_keHoach.setItems(FXCollections.observableArrayList(
                    maBenhNhan == null ? List.of() : KeHoachDieuTri_BUS.danhSach(App.session, maBenhNhan)));
        });
    }

    /**
     * Nạp kế hoạch điều trị.
     * @param k kế hoạch điều trị
     */
    private void nap(KeHoachDieuTri k) {
        keHoach = KeHoachDieuTri_BUS.chiTiet(App.session, maBenhNhan, k.getMaKeHoach());
        table_hangMuc.setItems(FXCollections.observableArrayList(keHoach.getDsHangMuc()));
        lb_tomTat.setText("Đã thực hiện " + keHoach.getSoBuoiDaThucHien() + " buổi · Dự kiến: "
                + Objects.toString(keHoach.getSoBuoiDuKien(), "Chưa xác định") + "\nVấn đề: "
                + Objects.toString(keHoach.getChanDoan(), "") + "\nMục tiêu: "
                + Objects.toString(keHoach.getMucTieu(), "") + "\nTư vấn: "
                + Objects.toString(keHoach.getTuVan(), ""));
        StringBuilder s = new StringBuilder();
        Map<String, Integer> soBuoi = new LinkedHashMap<>();
        for (GhiNhanKham g : keHoach.getDsThucHien())
            if (g.getTrangThai() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                    || g.getTrangThai() == GhiNhanKham.TrangThai.CO_KET_QUA)
                soBuoi.computeIfAbsent(g.getPhieuKham().getMaPhieuKham(), id -> soBuoi.size() + 1);
        for (GhiNhanKham g : keHoach.getDsThucHien())
            s.append(soBuoi.containsKey(g.getPhieuKham().getMaPhieuKham())
                    ? "Buổi " + soBuoi.get(g.getPhieuKham().getMaPhieuKham()) + " · "
                    : "").append(g.getPhieuKham().getMaPhieuKham()).append(" · ")
                    .append(g.getNgayThucHien() == null ? FormatUtil.ngayGio(g.getThoiDiem())
                            : FormatUtil.ngayGio(g.getNgayThucHien()))
                    .append(" · ").append(g.getViTriString()).append(" · ").append(g.getTrangThai()).append("\n")
                    .append(Objects.toString(g.getNoiDung(), "")).append(" — ")
                    .append(Objects.toString(g.getKetQua(), "")).append("\n");
        ta_tienDo.setText(s.toString());
    }

    /** Mở biểu mẫu lập kế hoạch điều trị khi người dùng có quyền sửa. */
    @FXML
    private void tao() {
        if (!duocSua())
            return;
        chay(() -> suaKeHoach(null));
    }

    /** Sửa kế hoạch điều trị. */
    @FXML
    private void sua() {
        if (!duocSua() || keHoach == null)
            return;
        chay(() -> suaKeHoach(KeHoachDieuTri_BUS.chiTiet(App.session, maBenhNhan, keHoach.getMaKeHoach())));
    }

    /** Bỏ kế hoạch điều trị khi thỏa các điều kiện nghiệp vụ. */
    @FXML
    private void boKeHoach() {
        if (!duocSua() || keHoach == null)
            return;
        if (!AlertUtil.xacNhan(MaThongBao.BS32))
            return;
        chay(() -> {
            KeHoachDieuTri_BUS.boKeHoach(App.session, phieu.getMaPhieuKham(),
                    keHoach.getMaKeHoach(), keHoach.getPhienBan());
            taiLai();
        });
    }

    /**
     * Sửa kế hoạch.
     * @param cu kế hoạch điều trị
     */
    private void suaKeHoach(KeHoachDieuTri cu) {
        KeHoachDieuTri k = cu == null ? new KeHoachDieuTri() : cu;
        if (cu == null) {
            k.setBenhNhan(new BenhNhan(maBenhNhan));
            k.setBacSi(new NhanVien(App.session.getMaNhanVien()));
        }
        TextField ten = new TextField(Objects.toString(k.getTenKeHoach(), "")),
                buoi = new TextField(Objects.toString(k.getSoBuoiDuKien(), ""));
        buoi.setPromptText("Để trống nếu chưa xác định");
        TextArea cd = BacSiDialog.area(k.getChanDoan(), 2), mt = BacSiDialog.area(k.getMucTieu(), 2),
                tv = BacSiDialog.area(k.getTuVan(), 2), lydo = BacSiDialog.area(null, 2),
                gc = BacSiDialog.area(k.getGhiChu(), 2);
        ComboBox<KeHoachDieuTri.DongY> dy = new ComboBox<>(
                FXCollections.observableArrayList(KeHoachDieuTri.DongY.DONG_Y, KeHoachDieuTri.DongY.TU_CHOI));
        dy.setPromptText("Chọn quyết định");
        dy.setValue(dy.getItems().contains(k.getDongY()) ? k.getDongY() : null);
        ComboBox<KeHoachDieuTri.TrangThai> tt = new ComboBox<>(
                FXCollections.observableArrayList(KeHoachDieuTri.TrangThai.values()));
        tt.setValue(k.getTrangThai());
        TableView<HangMuc> ds = new TableView<>(FXCollections.observableArrayList(k.getDsHangMuc()));
        ds.setPrefHeight(190);
        BacSiDialog.cot(ds, "Bước", h -> String.valueOf(h.getThuTu()), 55);
        BacSiDialog.cot(ds, "Răng / vùng", HangMuc::getViTriString, 130);
        BacSiDialog.cot(ds, "Hạng mục", HangMuc::getNoiDung, 300);
        cotDichVuHangMuc(ds);
        BacSiDialog.cot(ds, "Dự toán", h -> FormatUtil.tien(h.getDuToan()), 130);
        BacSiDialog.cot(ds, "Trạng thái", h -> h.getTrangThai().toString(), 130);
        Button them = new Button("Thêm hạng mục…"), sua = new Button("Sửa hạng mục…"),
                bo = new Button("Bỏ dòng mới");
        them.setOnAction(e -> suaHangMuc(null).ifPresent(ds.getItems()::add));
        sua.setOnAction(e -> {
            HangMuc h = ds.getSelectionModel().getSelectedItem();
            if (h != null)
                suaHangMuc(h).ifPresent(n -> {
                    ds.getItems().set(ds.getItems().indexOf(h), n);
                    ds.refresh();
                });
        });
        bo.setOnAction(e -> {
            HangMuc h = ds.getSelectionModel().getSelectedItem();
            if (h != null) {
                if (h.getMaHangMuc() != null)
                    AlertUtil.baoLoi(MaThongBao.BS13);
                else
                    ds.getItems().remove(h);
            }
        });
        Runnable docForm = () -> {
            if (!dy.getItems().contains(dy.getValue()))
                throw new IllegalArgumentException(MaThongBao.BS35);
            k.setTenKeHoach(ten.getText().trim());
            k.setChanDoan(cd.getText().trim());
            k.setMucTieu(mt.getText().trim());
            k.setTuVan(tv.getText().trim());
            k.setDongY(dy.getValue());
            k.setSoBuoiDuKien(buoi.getText().isBlank() ? null : ValidateUtil.soLuong(buoi.getText()));
            k.setTrangThai(tt.getValue());
            k.setLyDoThayDoi(lydo.getText().trim());
            k.setGhiChu(gc.getText().trim());
            k.setDsHangMuc(ds.getItems());
        };
        TitledPane tienDo = new TitledPane("Điều chỉnh tiến độ (khi cần)", BacSiDialog.form(tt));
        tienDo.setExpanded(false);
        tienDo.setVisible(cu != null);
        tienDo.setManaged(cu != null);
        VBox box = BacSiDialog.form(new Label("Tên kế hoạch"), ten, new Label("Vấn đề / chẩn đoán liên quan"), cd,
                new Label("Mục tiêu"), mt, new Label("Phương án đã tư vấn"), tv, new Label("Quyết định bệnh nhân"),
                dy,
                new Label("Số buổi dự kiến (tùy chọn, không tự tạo lịch hẹn)"), buoi, tienDo,
                new HBox(8, them, sua, bo), ds, new Label("Ghi chú"), gc, new Label("Lý do điều chỉnh (khi sửa)"),
                lydo);
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(1000);
        scroll.setPrefViewportHeight(640);
        Dialog<Boolean> d = BacSiDialog.tao(owner(), cu == null ? "Lập kế hoạch điều trị" : "Điều chỉnh kế hoạch",
                scroll);
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            try {
                docForm.run();
                KeHoachDieuTri_BUS.luu(App.session, phieu.getMaPhieuKham(), k);
            } catch (RuntimeException ex) {
                AlertUtil.baoLoi(ex.getMessage());
                e.consume();
            }
        });
        d.setResultConverter(b -> b == ButtonType.OK ? Boolean.TRUE : null);
        d.showAndWait().ifPresent(ok -> {
            taiLai();
            table_keHoach.getSelectionModel().select(table_keHoach.getItems().stream()
                    .filter(x -> x.getMaKeHoach().equals(k.getMaKeHoach())).findFirst().orElse(null));
        });
    }

    /**
     * Sửa hạng mục.
     * @param cu hạng mục
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    private Optional<HangMuc> suaHangMuc(HangMuc cu) {
        HangMuc h = new HangMuc(cu == null ? null : cu.getMaHangMuc());
        if (cu != null) {
            h.setMaKeHoach(cu.getMaKeHoach());
            h.setDsDichVu(cu.getDsDichVu());
        }
        Spinner<Integer> thuTu = new Spinner<>(1, 999, cu == null ? 1 : cu.getThuTu());
        GhiNhanKham viTri = new GhiNhanKham();
        viTri.setPhamVi(cu == null ? GhiNhanKham.PhamVi.THEO_RANG : cu.getPhamVi());
        viTri.setDsRang(
                cu == null || cu.getSoRang() == null ? List.of() : Arrays.asList(cu.getSoRang().split(",")));
        viTri.setViTriKhac(cu == null ? null : cu.getViTriKhac());
        Label lbViTri = new Label();
        lbViTri.setWrapText(true);
        Runnable hienViTri = () -> lbViTri.setText(viTri.getPhamVi() == GhiNhanKham.PhamVi.THEO_RANG
                && viTri.getDsRang().isEmpty() ? "Chưa chọn răng / vùng" : viTri.getViTriString());
        hienViTri.run();
        Button chonViTri = new Button("Chọn răng / vùng…");
        chonViTri.setOnAction(
                e -> BacSiDialog.chonViTri(chonViTri.getScene().getWindow(), viTri, List.of(), hienViTri));
        TextArea nd = BacSiDialog.area(cu == null ? null : cu.getNoiDung(), 2),
                gc = BacSiDialog.area(cu == null ? null : cu.getGhiChu(), 2);
        nd.setId("ta_congViecDuKien");
        nd.setPromptText("Nhập công việc dự kiến thực hiện trong hạng mục này");
        Label loi = new Label();
        loi.setId("lb_loiHangMuc");
        loi.setWrapText(true);
        loi.setStyle("-fx-text-fill: #b91c1c;");
        loi.setVisible(false);
        loi.setManaged(false);
        nd.textProperty().addListener((o, cuText, moiText) -> {
            loi.setVisible(false);
            loi.setManaged(false);
        });
        ComboBox<KeHoachDieuTri.TrangThai> tt = new ComboBox<>(
                FXCollections.observableArrayList(KeHoachDieuTri.TrangThai.values()));
        tt.setValue(cu == null ? KeHoachDieuTri.TrangThai.DU_KIEN : cu.getTrangThai());
        TableView<DuToanDichVu> dsDichVu = new TableView<>();
        dsDichVu.setId("table_duToan");
        dsDichVu.setPrefHeight(145);
        BacSiDialog.cot(dsDichVu, "Dịch vụ dự toán", DuToanDichVu::getTenDichVu, 240);
        BacSiDialog.cot(dsDichVu, "SL", dv -> dv.getSoLuong() + " " + Objects.toString(dv.getDonViTinh(), ""),
                100);
        BacSiDialog.cot(dsDichVu, "Đơn giá", dv -> FormatUtil.tien(dv.getDonGia()), 110);
        BacSiDialog.cot(dsDichVu, "Thành tiền", dv -> FormatUtil.tien(dv.getThanhTien()), 140);
        dsDichVu.setPlaceholder(new Label("Chưa chọn dịch vụ dự toán"));
        Label duToan = new Label();
        Runnable hienDichVu = () -> {
            dsDichVu.setItems(FXCollections.observableArrayList(h.getDsDichVu()));
            dsDichVu.refresh();
            duToan.setText("Tổng dự toán: " + FormatUtil.tien(h.getDuToan()));
        };
        hienDichVu.run();
        Button dichVu = new Button("Chọn dịch vụ dự toán…");
        dichVu.setOnAction(e -> chay(() -> BacSiDialog.chonDuToan(dichVu.getScene().getWindow(),
                h.getDsDichVu()).ifPresent(ds -> {
                    h.setDsDichVu(ds);
                    hienDichVu.run();
                })));
        TitledPane tienDo = new TitledPane("Điều chỉnh tiến độ (khi cần)", BacSiDialog.form(tt));
        tienDo.setExpanded(false);
        tienDo.setVisible(cu != null && cu.getMaHangMuc() != null);
        tienDo.setManaged(tienDo.isVisible());
        Label ghiChuPhi = new Label(
                "Dự toán để tham khảo. Dịch vụ thực hiện trong lượt khám được ghi ở tab Khám và điều trị.");
        ghiChuPhi.setWrapText(true);
        VBox box = BacSiDialog.form(new Label("Công việc dự kiến *"), nd, loi,
                new HBox(12, new Label("Bước / giai đoạn"), thuTu),
                new Label("Răng / vùng áp dụng"), chonViTri, lbViTri,
                tienDo,
                new Label("Ghi chú hạng mục (tùy chọn)"), gc, dichVu, dsDichVu, duToan, ghiChuPhi);
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(650);
        scroll.setPrefViewportHeight(620);
        Dialog<HangMuc> d = BacSiDialog.tao(owner(), "Hạng mục phác đồ", scroll);
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            try {
                h.setThuTu(thuTu.getValue());
                h.setPhamVi(viTri.getPhamVi());
                h.setSoRang(viTri.getPhamVi() == GhiNhanKham.PhamVi.THEO_RANG ? String.join(",", viTri.getDsRang())
                        : null);
                h.setViTriKhac(viTri.getViTriKhac());
                h.setNoiDung(nd.getText().trim());
                h.setGhiChu(gc.getText().trim());
                h.setTrangThai(tt.getValue());
                KeHoachDieuTri_BUS.kiemTraHangMuc(h);
            } catch (RuntimeException ex) {
                loi.setText(ex.getMessage());
                loi.setVisible(true);
                loi.setManaged(true);
                scroll.setVvalue(0);
                if (nd.getText().isBlank())
                    nd.requestFocus();
                e.consume();
            }
        });
        d.setResultConverter(b -> b == ButtonType.OK ? h : null);
        return d.showAndWait();
    }

    /**
     * Ghép tên dịch vụ của hạng mục để hiển thị.
     * @param h hạng mục
     * @return chuỗi mô tả các dịch vụ trong hạng mục
     */
    private String dichVuHangMuc(HangMuc h) {
        return h.getDsDichVu().isEmpty() ? "Chưa chọn dịch vụ"
                : h.getDsDichVu().stream().map(d -> d.getTenDichVu() + " × " + d.getSoLuong()
                        + " " + Objects.toString(d.getDonViTinh(), ""))
                        .collect(java.util.stream.Collectors.joining("\n"));
    }

    /**
     * Hiển thị danh sách dịch vụ trong cột hạng mục điều trị.
     * @param bang bảng
     */
    private void cotDichVuHangMuc(TableView<HangMuc> bang) {
        javafx.scene.control.TableColumn<HangMuc, String> cot = new javafx.scene.control.TableColumn<>(
                "Dịch vụ dự toán");
        cot.setPrefWidth(260);
        cot.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(dichVuHangMuc(d.getValue())));
        cot.setCellFactory(c -> new javafx.scene.control.TableCell<>() {
            /** Nội dung nghiệp vụ được ghi nhận. */
            private final Label noiDung = new Label();
            {
                noiDung.setWrapText(true);
                noiDung.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
                noiDung.prefWidthProperty().bind(c.widthProperty().subtract(24));
                setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
            }

            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param text nội dung văn bản
             * @param empty ô đang trống
             */
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                setText(null);
                noiDung.setText(text);
                setGraphic(empty ? null : noiDung);
            }

            /**
             * Tính chiều cao ưu tiên theo nội dung cần hiển thị.
             * @param width chiều rộng
             * @return kích thước
             */
            @Override
            protected double computePrefHeight(double width) {
                return isEmpty() ? 42 : Math.max(42, noiDung.prefHeight(Math.max(40, c.getWidth() - 24)) + 16);
            }
        });
        bang.setRowFactory(v -> {
            javafx.scene.control.TableRow<HangMuc> row = new javafx.scene.control.TableRow<>();
            row.setStyle("-fx-cell-size: -1;");
            return row;
        });
        bang.getColumns().add(cot);
    }

    /**
     * Thực hiện thao tác và hiển thị lỗi nghiệp vụ khi phát sinh.
     * @param r thao tác cần thực hiện
     */
    private void chay(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException ex) {
            AlertUtil.baoLoi(ex.getMessage());
        }
    }
}
