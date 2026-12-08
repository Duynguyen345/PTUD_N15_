package gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.stage.Window;
import entity.ChiDinhDichVu;
import entity.ChiTietCapThuoc;
import entity.DichVu;
import entity.DuToanDichVu;
import entity.KeHoachDieuTri;
import bus.KeHoachDieuTri_BUS;
import entity.GhiNhanKham;
import entity.KetQuaKham;
import entity.PhieuKham;
import entity.Thuoc;
import entity.TrangThaiPhieuKham;
import bus.KhamBenh_BUS;
import main.App;
import util.AlertUtil;
import util.FormatUtil;
import util.GoiTuKhoa;
import util.MaThongBao;
import util.ValidateUtil;

/** Các hộp nhập liệu nhỏ của màn bác sĩ; chỉ gọi BUS. */
public final class BacSiDialog {
    /**
     * Thêm cột văn bản vào bảng và gắn hàm đọc giá trị từ dòng.
     * @param <T> kiểu dữ liệu của một dòng trong bảng
     * @param table bảng hiển thị dữ liệu
     * @param ten tên hiển thị
     * @param giaTri hàm lấy nội dung cột từ một dòng dữ liệu
     * @param rong chiều rộng
     */
    public static <T> void cot(TableView<T> table, String ten, Function<T, String> giaTri, double rong) {
        table.setPlaceholder(new Label("Chưa có dữ liệu"));
        TableColumn<T, String> c = new TableColumn<>(ten);
        c.setCellValueFactory(d -> new SimpleStringProperty(giaTri.apply(d.getValue())));
        c.setPrefWidth(rong);
        c.setCellFactory(col -> new TableCell<>() {
            /** Nội dung nghiệp vụ được ghi nhận. */
            private final Label noiDung = new Label();
            {
                noiDung.setWrapText(true);
                noiDung.prefWidthProperty().bind(col.widthProperty().subtract(24));
                noiDung.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
            }

            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param text nội dung văn bản
             * @param trong nội dung khi danh sách rỗng
             */
            @Override
            protected void updateItem(String text, boolean trong) {
                super.updateItem(text, trong);
                setText(null);
                noiDung.setText(text);
                noiDung.setTooltip(text == null || text.isBlank() ? null : new Tooltip(text));
                setGraphic(trong ? null : noiDung);
            }
        });
        table.getColumns().add(c);
    }

    /**
     * Tạo hộp thoại của bác sĩ và gắn nội dung vào cửa sổ chủ.
     * @param <T> kiểu kết quả trả về khi xác nhận hộp thoại
     * @param owner cửa sổ chủ của hộp thoại
     * @param ten tên hiển thị
     * @param content nội dung hiển thị
     * @return hộp thoại
     */
    public static <T> Dialog<T> tao(Window owner, String ten, Node content) {
        Dialog<T> d = new Dialog<>();
        d.initOwner(owner);
        d.setTitle(ten);
        d.setResizable(true);
        d.getDialogPane().setContent(content);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.getDialogPane().getStylesheets().add(App.class.getResource("/gui/ungdung.css").toExternalForm());
        ((Button) d.getDialogPane().lookupButton(ButtonType.OK)).setText("Xác nhận");
        ((Button) d.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Hủy");
        return d;
    }

    /**
     * Tạo ô văn bản nhiều dòng với nội dung và chiều cao ban đầu.
     * @param text nội dung văn bản
     * @param rows số dòng hiển thị
     * @return ô văn bản nhiều dòng
     */
    public static TextArea area(String text, int rows) {
        TextArea a = new TextArea(text == null ? "" : text);
        a.setWrapText(true);
        a.setPrefRowCount(rows);
        return a;
    }

    /**
     * Xếp các trường nhập theo chiều dọc trên biểu mẫu.
     * @param nodes các thành phần của biểu mẫu
     * @return khung bố trí theo chiều dọc
     */
    public static VBox form(Node... nodes) {
        VBox box = new VBox(8, nodes);
        box.setPadding(new Insets(12));
        return box;
    }

    /**
     * Chọn nhanh.
     * @param owner cửa sổ chủ của hộp thoại
     * @param dich trường nhận nội dung được chọn
     * @param ten tên hiển thị
     * @param muc giá trị hoặc mức cần xét
     */
    public static void chonNhanh(Window owner, TextArea dich, String ten, List<String> muc) {
        TextField tim = new TextField();
        tim.setPromptText("Tìm mục thường dùng");
        Set<String> chon = new LinkedHashSet<>();
        ListView<String> ds = new ListView<>(FXCollections.observableArrayList(muc));
        ds.setPrefSize(460, 300);
        ds.setCellFactory(v -> new ListCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param s chuỗi cần xử lý
             * @param empty ô không có dữ liệu
             */
            @Override
            protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setText(null);
                setGraphic(null);
                if (!empty && s != null) {
                    CheckBox nut = new CheckBox(s);
                    nut.setSelected(chon.contains(s));
                    nut.setOnAction(e -> {
                        if (nut.isSelected())
                            chon.add(s);
                        else
                            chon.remove(s);
                    });
                    setGraphic(nut);
                }
            }
        });
        tim.textProperty().addListener((o, a, b) -> ds.setItems(FXCollections.observableArrayList(
                muc.stream().filter(x -> GoiTuKhoa.chuanHoa(x).contains(GoiTuKhoa.chuanHoa(b))).toList())));
        Dialog<List<String>> d = tao(owner, ten, form(tim, ds));
        d.setResultConverter(b -> b == ButtonType.OK ? new ArrayList<>(chon) : null);
        d.showAndWait().ifPresent(items -> {
            if (!items.isEmpty()) {
                Set<String> noiDung = new LinkedHashSet<>();
                if (!dich.getText().isBlank())
                    noiDung.addAll(Arrays.asList(dich.getText().trim().split(";\\s*")));
                noiDung.addAll(items);
                dich.setText(String.join("; ", noiDung));
            }
        });
    }

    /**
     * Chọn vị trí răng hoặc phạm vi hàm cho ghi nhận khám.
     * @param owner cửa sổ chủ của hộp thoại
     * @param g ghi nhận khám
     * @param daLuu dữ liệu đã lưu
     * @param capNhat cập nhật
     */
    static void chonViTri(Window owner, GhiNhanKham g, List<GhiNhanKham> daLuu, Runnable capNhat) {
        SoDoRang rang = new SoDoRang();
        rang.setDsChon(g.getDsRang());
        rang.hienThiGhiNhan(daLuu);
        ToggleGroup nhom = new ToggleGroup();
        FlowPane phamVi = new FlowPane(12, 8);
        for (GhiNhanKham.PhamVi p : List.of(GhiNhanKham.PhamVi.THEO_RANG, GhiNhanKham.PhamVi.KHAC)) {
            RadioButton nut = new RadioButton(p.toString());
            nut.setToggleGroup(nhom);
            nut.setUserData(p);
            nut.setSelected(p == (g.getPhamVi() == GhiNhanKham.PhamVi.THEO_RANG
                    ? GhiNhanKham.PhamVi.THEO_RANG : GhiNhanKham.PhamVi.KHAC));
            phamVi.getChildren().add(nut);
        }
        boolean phamViCu = g.getPhamVi() != GhiNhanKham.PhamVi.THEO_RANG && g.getPhamVi() != GhiNhanKham.PhamVi.KHAC;
        TextField viTri = new TextField(Objects.toString(g.getViTriKhac(), ""));
        Label viTriCu = new Label(phamViCu ? "Vị trí đã lưu: " + g.getPhamVi() : "");
        viTriCu.setVisible(phamViCu); viTriCu.setManaged(phamViCu);
        boolean[] doiPhamVi = { false };
        for (Node node : phamVi.getChildren()) ((RadioButton) node).setOnAction(e -> {
            doiPhamVi[0] = true;
            viTriCu.setVisible(false); viTriCu.setManaged(false);
        });
        viTri.setPromptText("Vị trí khác (nếu cần)");
        Runnable hien = () -> {
            GhiNhanKham.PhamVi p = (GhiNhanKham.PhamVi) nhom.getSelectedToggle().getUserData();
            if (p != GhiNhanKham.PhamVi.THEO_RANG)
                rang.setDsChon(List.of());
            viTri.setVisible(p == GhiNhanKham.PhamVi.KHAC);
            viTri.setManaged(viTri.isVisible());
        };
        nhom.selectedToggleProperty().addListener((o, a, b) -> {
            if (b != null) {
                doiPhamVi[0] = true;
                hien.run();
            }
        });
        rang.addEventHandler(javafx.event.ActionEvent.ACTION, e -> {
            if (!rang.getDsChon().isEmpty())
                nhom.selectToggle(nhom.getToggles().stream()
                        .filter(t -> t.getUserData() == GhiNhanKham.PhamVi.THEO_RANG).findFirst().orElseThrow());
        });
        hien.run();
        Dialog<Boolean> d = tao(owner, "Sơ đồ răng", form(phamVi, viTriCu, rang, viTri));
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (nhom.getSelectedToggle().getUserData() == GhiNhanKham.PhamVi.THEO_RANG && rang.getDsChon().isEmpty()) {
                AlertUtil.baoLoi(MaThongBao.BS02);
                e.consume();
            }
        });
        d.setResultConverter(b -> b == ButtonType.OK ? Boolean.TRUE : null);
        d.showAndWait().ifPresent(ok -> {
            if (!phamViCu || doiPhamVi[0])
                g.setPhamVi((GhiNhanKham.PhamVi) nhom.getSelectedToggle().getUserData());
            g.setDsRang(g.getPhamVi() == GhiNhanKham.PhamVi.THEO_RANG ? rang.getDsChon() : List.of());
            g.setViTriKhac(g.getPhamVi() != GhiNhanKham.PhamVi.THEO_RANG ? viTri.getText().trim() : null);
            capNhat.run();
        });
    }

    /**
     * Mở biểu mẫu nhập ghi nhận lâm sàng của lượt khám.
     * @param owner cửa sổ chủ của hộp thoại
     * @param cu ghi nhận khám
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    public static Optional<GhiNhanKham> ghiNhan(Window owner, GhiNhanKham cu) {
        return ghiNhan(owner, cu, List.of());
    }

    /**
     * Mở biểu mẫu nhập ghi nhận lâm sàng của lượt khám.
     * @param owner cửa sổ chủ của hộp thoại
     * @param cu ghi nhận khám
     * @param daLuu dữ liệu đã lưu
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    public static Optional<GhiNhanKham> ghiNhan(Window owner, GhiNhanKham cu, List<GhiNhanKham> daLuu) {
        return ghiNhan(owner, cu, daLuu, null, List.of(), null);
    }

    /**
     * Dòng khám và dịch vụ cùng một thao tác; hủy không làm thay đổi bản nháp.
     * @param owner cửa sổ chủ của hộp thoại
     * @param cu ghi nhận khám
     * @param daLuu dữ liệu đã lưu
     * @param maPhieu mã phiếu khám
     * @param dichVuPhieu danh sách dịch vụ gắn với phiếu khám
     * @param nhanDichVu nhân dịch vụ
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    public static Optional<GhiNhanKham> ghiNhan(Window owner, GhiNhanKham cu, List<GhiNhanKham> daLuu, String maPhieu,
            List<ChiDinhDichVu> dichVuPhieu, java.util.function.Consumer<List<ChiDinhDichVu>> nhanDichVu) {
        GhiNhanKham g = new GhiNhanKham(cu == null ? null : cu.getMaGhiNhan());
        g.setPhamVi(cu == null ? GhiNhanKham.PhamVi.KHAC : cu.getPhamVi());
        if (cu != null) {
            g.setHangMuc(cu.getHangMuc());
            g.setPhieuKham(cu.getPhieuKham());
            g.setDsRang(cu.getDsRang());
            g.setViTriKhac(cu.getViTriKhac());
        }
        List<ChiDinhDichVu> dichVu = new ArrayList<>();
        for (ChiDinhDichVu d : dichVuPhieu) {
            ChiDinhDichVu banSao = saoChepDichVu(d);
            banSao.setDsGhiNhan(d.getDsGhiNhan().stream().map(ref -> ref == cu ? g : ref).toList());
            dichVu.add(banSao);
        }
        Label viTri = new Label();
        viTri.setWrapText(true);
        Runnable hienViTri = () -> viTri.setText(
                g.getPhamVi() == GhiNhanKham.PhamVi.THEO_RANG && g.getDsRang().isEmpty() ? "Chưa chọn răng / vùng"
                        : g.getViTriString());
        hienViTri.run();
        Button soDo = new Button("Sơ đồ răng [F1]");
        Label loiViTri = new Label();
        loiViTri.setId("lb_loiDongKham");
        loiViTri.setStyle("-fx-text-fill: #b91c1c; -fx-font-weight: bold;");
        loiViTri.setWrapText(true);
        loiViTri.setVisible(false);
        loiViTri.setManaged(false);
        TextArea cd = area(cu == null ? null : cu.getChanDoan(), 2), nd = area(cu == null ? null : cu.getNoiDung(), 2),
                kq = area(cu == null ? null : cu.getKetQua(), 2);
        cd.setPromptText("Nhập chẩn đoán hoặc chọn các mục thường dùng");
        nd.setPromptText("Nhập nội dung điều trị / thực hiện hoặc chọn các mục thường dùng");
        Button cdNhanh = new Button("Chọn chẩn đoán [F2]"), ndNhanh = new Button("Chọn nội dung [F3]");
        ComboBox<GhiNhanKham.TrangThai> tt = new ComboBox<>(
                FXCollections.observableArrayList(GhiNhanKham.TrangThai.GHI_NHAN,
                        GhiNhanKham.TrangThai.DA_THUC_HIEN));
        tt.setPromptText("Chọn trạng thái");
        GhiNhanKham.TrangThai trangThaiCu = cu == null ? GhiNhanKham.TrangThai.GHI_NHAN : cu.getTrangThai();
        tt.setValue(trangThaiCu == GhiNhanKham.TrangThai.CO_KET_QUA ? GhiNhanKham.TrangThai.DA_THUC_HIEN
                : tt.getItems().contains(trangThaiCu) ? trangThaiCu : null);
        DatePicker ngay = new DatePicker(
                cu == null || cu.getNgayThucHien() == null ? null : cu.getNgayThucHien().toLocalDate());
        dinhDangNgay(ngay);
        TextField gio = new TextField(
                cu == null || cu.getNgayThucHien() == null ? "" : cu.getNgayThucHien().toLocalTime().toString());
        gio.setPromptText("HH:mm");
        gio.setPrefColumnCount(5);
        Button bayGio = new Button("Hiện tại");
        bayGio.setOnAction(e -> {
            ngay.setValue(java.time.LocalDate.now());
            gio.setText(java.time.LocalTime.now().withSecond(0).withNano(0).toString());
        });
        VBox ketQua = form(new Label("Kết quả / diễn biến"), kq,
                new HBox(8, new Label("Ngày thực hiện"), ngay, gio, bayGio));
        Runnable hienKetQua = () -> {
            boolean hien = tt.getValue() == GhiNhanKham.TrangThai.DA_THUC_HIEN || !kq.getText().isBlank()
                    || ngay.getValue() != null;
            ketQua.setVisible(hien);
            ketQua.setManaged(hien);
        };
        tt.valueProperty().addListener((o, a, b) -> hienKetQua.run());
        hienKetQua.run();
        TableView<ChiDinhDichVu> ds = new TableView<>();
        ds.setPrefHeight(175);
        ds.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        cot(ds, "Dịch vụ", ChiDinhDichVu::getTenDichVu, 320);
        cot(ds, "Số lượng", d -> d.getSoLuong() + " " + Objects.toString(d.getDonViTinh(), ""), 110);
        cot(ds, "Đơn giá", d -> FormatUtil.tien(d.getDonGia()), 120);
        cot(ds, "Thành tiền", d -> FormatUtil.tien(d.getThanhTien()), 130);
        Runnable hienDichVu = () -> ds.setItems(
                FXCollections.observableArrayList(dichVu.stream().filter(d -> d.getDsGhiNhan().contains(g)).toList()));
        hienDichVu.run();
        Button chonDv = new Button("Chọn dịch vụ…");
        Button boDv = new Button("Bỏ dịch vụ");
        boDv.disableProperty().bind(ds.getSelectionModel().selectedItemProperty().isNull());
        boDv.setOnAction(e -> {
            ChiDinhDichVu chon = ds.getSelectionModel().getSelectedItem();
            chon.setDsGhiNhan(chon.getDsGhiNhan().stream().filter(ref -> ref != g).toList());
            if (chon.getDsGhiNhan().isEmpty())
                dichVu.remove(chon);
            hienDichVu.run();
        });
        // Số lượng là tổng của dịch vụ trong lượt khám, không tự suy từ số răng.
        TableColumn<ChiDinhDichVu, ChiDinhDichVu> cotSl = new TableColumn<>("SL");
        cotSl.setPrefWidth(120);
        cotSl.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyObjectWrapper<>(v.getValue()));
        cotSl.setCellFactory(c -> new TableCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param item giá trị của dòng đang hiển thị
             * @param trong nội dung khi danh sách rỗng
             */
            @Override
            protected void updateItem(ChiDinhDichVu item, boolean trong) {
                super.updateItem(item, trong);
                setGraphic(null);
                if (!trong && item != null) {
                    Spinner<Integer> so = new Spinner<>(1, 9999, item.getSoLuong());
                    so.setPrefWidth(100);
                    so.valueProperty().addListener((o, a, b) -> {
                        item.setSoLuong(b);
                        ds.refresh();
                    });
                    setGraphic(so);
                }
            }
        });
        ds.getColumns().set(1, cotSl);
        VBox phanDichVu = form(new HBox(8, chonDv, boDv), ds);
        phanDichVu.setVisible(nhanDichVu != null);
        phanDichVu.setManaged(nhanDichVu != null);
        VBox box = form(new HBox(12, soDo, viTri), loiViTri, new HBox(8, cdNhanh, ndNhanh), new Label("Chẩn đoán"), cd,
                new Label("Điều trị / nội dung thực hiện"), nd, phanDichVu, new HBox(12, new Label("Thực hiện"), tt),
                ketQua);
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(850);
        scroll.setPrefViewportHeight(620);
        Dialog<GhiNhanKham> d = tao(owner, cu == null ? "Thêm dòng khám và điều trị" : "Sửa dòng khám và điều trị",
                scroll);
        java.util.function.Supplier<Window> cuaSo = () -> d.getDialogPane().getScene().getWindow();
        Label nguon = new Label(cu == null || cu.getHangMuc() == null ? ""
                : "Hạng mục phác đồ: " + cu.getHangMuc().getNoiDung());
        nguon.setId("lb_hangMucPhacDo"); nguon.setWrapText(true);
        nguon.setVisible(g.getHangMuc() != null); nguon.setManaged(nguon.isVisible());
        box.getChildren().addFirst(nguon);
        if (cu == null && maPhieu != null) {
            List<KeHoachDieuTri.HangMuc> hangMuc = KeHoachDieuTri_BUS.hangMucCoTheGhiNhan(App.session, maPhieu);
            if (!hangMuc.isEmpty()) {
                Button tuPhacDo = new Button("Lấy từ phác đồ…");
                box.getChildren().addFirst(tuPhacDo);
                tuPhacDo.setOnAction(e -> chonHangMuc(cuaSo.get(), hangMuc).ifPresent(h -> {
                    g.setHangMuc(h);
                    g.setPhamVi(h.getPhamVi()); g.setViTriKhac(h.getViTriKhac());
                    g.setDsRang(h.getSoRang() == null ? List.of() : Arrays.asList(h.getSoRang().split(",")));
                    if (cd.getText().isBlank()) cd.setText(h.getKeHoach().getChanDoan());
                    if (nd.getText().isBlank()) nd.setText(h.getNoiDung());
                    nguon.setText("Phác đồ: " + h.getKeHoach().getTenKeHoach() + " · " + h.getNoiDung());
                    nguon.setVisible(true); nguon.setManaged(true); hienViTri.run();
                }));
            }
        }
        soDo.setOnAction(e -> chonViTri(cuaSo.get(), g, daLuu, hienViTri));
        cdNhanh.setOnAction(e -> chonNhanh(cuaSo.get(), cd, "Thông tin chẩn đoán", List.of("Cầu răng hư", "Hôi miệng",
                "Mất răng", "Nha chu", "Răng lung lay", "Răng vỡ lớn", "Rớt miếng trám", "Sâu răng")));
        ndNhanh.setOnAction(e -> chonNhanh(cuaSo.get(), nd, "Nội dung thực hiện",
                List.of("Cạo vôi răng", "Chữa tủy", "Chụp X-quang", "Gắn răng sứ", "Khám tổng quát", "Trám trắng",
                        "Trám răng", "Phẫu thuật răng", "Tư vấn")));
        chonDv.setOnAction(e -> {
            chonDichVu(cuaSo.get(), maPhieu, g, dichVu).ifPresent(chon -> {
                dichVu.clear();
                dichVu.addAll(chon);
                hienDichVu.run();
            });
        });
        d.getDialogPane().setOnKeyPressed(e -> {
            switch (e.getCode()) {
            case F1 -> {
                e.consume();
                soDo.fire();
            }
            case F2 -> {
                cdNhanh.fire();
                e.consume();
            }
            case F3 -> {
                ndNhanh.fire();
                e.consume();
            }
            default -> {
            }
            }
        });
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            try {
                loiViTri.setVisible(false);
                loiViTri.setManaged(false);
                if (!tt.getItems().contains(tt.getValue()))
                    throw new IllegalArgumentException(MaThongBao.BS34);
                ngay.commitValue();
                g.setChanDoan(cd.getText());
                g.setNoiDung(nd.getText());
                g.setKetQua(kq.getText());
                g.setTrangThai(trangThaiCu == GhiNhanKham.TrangThai.CO_KET_QUA
                        && tt.getValue() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                                ? trangThaiCu : tt.getValue());
                g.setNgayThucHien(ngay.getValue() == null ? null
                        : java.time.LocalDateTime.of(ngay.getValue(), java.time.LocalTime.parse(gio.getText().trim())));
                KhamBenh_BUS.kiemTraGhiNhan(g);
                for (ChiDinhDichVu dv : dichVu) {
                    if (!dv.getDsGhiNhan().isEmpty())
                        dv.setSoRang(String.join(",", dv.getDsGhiNhan().stream().flatMap(x -> x.getDsRang().stream())
                                .distinct().sorted().toList()));
                    try {
                        KhamBenh_BUS.kiemTraPhamViDichVu(dv.getDichVu(), dv);
                    } catch (IllegalArgumentException ex) {
                        throw new IllegalArgumentException(dv.getTenDichVu() + ": " + ex.getMessage(), ex);
                    }
                }
            } catch (RuntimeException ex) {
                loiViTri.setText(ex.getMessage());
                loiViTri.setVisible(true);
                loiViTri.setManaged(true);
                scroll.setVvalue(0);
                e.consume();
            }
        });
        d.setResultConverter(b -> b == ButtonType.OK ? g : null);
        Optional<GhiNhanKham> result = d.showAndWait();
        if (result.isPresent() && nhanDichVu != null)
            nhanDichVu.accept(dichVu);
        return result;
    }

    /**
     * Chọn hạng mục để liên kết với ghi nhận điều trị.
     * @param owner cửa sổ chủ của hộp thoại
     * @param hangMuc hạng mục
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    private static Optional<KeHoachDieuTri.HangMuc> chonHangMuc(Window owner,
            List<KeHoachDieuTri.HangMuc> hangMuc) {
        TableView<KeHoachDieuTri.HangMuc> table = new TableView<>(FXCollections.observableArrayList(hangMuc));
        table.setId("table_chonHangMuc"); table.setPrefSize(820, 300);
        cot(table, "Phác đồ", h -> h.getKeHoach().getTenKeHoach(), 200);
        cot(table, "Bước", h -> String.valueOf(h.getThuTu()), 50);
        cot(table, "Răng / vùng", KeHoachDieuTri.HangMuc::getViTriString, 120);
        cot(table, "Công việc dự kiến", KeHoachDieuTri.HangMuc::getNoiDung, 300);
        Label chuThich = new Label("Chọn hạng mục để điền nội dung. Chỉ thêm dịch vụ thực hiện trong buổi này ở dòng khám.");
        chuThich.setWrapText(true);
        Dialog<KeHoachDieuTri.HangMuc> d = tao(owner, "Chọn hạng mục phác đồ", form(table, chuThich));
        d.getDialogPane().lookupButton(ButtonType.OK).disableProperty()
                .bind(table.getSelectionModel().selectedItemProperty().isNull());
        d.setResultConverter(b -> b == ButtonType.OK ? table.getSelectionModel().getSelectedItem() : null);
        return d.showAndWait();
    }

    /**
     * Tạo bản làm việc của chỉ định dịch vụ trước khi sửa.
     * @param cu chỉ định dịch vụ
     * @return chỉ định dịch vụ
     */
    private static ChiDinhDichVu saoChepDichVu(ChiDinhDichVu cu) {
        ChiDinhDichVu d = new ChiDinhDichVu(cu.getMaPhieuKham(), cu.getMaDichVu());
        d.setDichVu(cu.getDichVu());
        d.setDonGia(cu.getDonGia());
        d.setGiaThamKhao(cu.isGiaThamKhao());
        d.setSoLuong(cu.getSoLuong());
        d.setDonViTinh(cu.getDonViTinh());
        d.setSoRang(cu.getSoRang());
        cu.getChiTietRang().forEach((r, chiTiet) -> d.getChiTietRang().put(r, chiTiet.saoChep()));
        d.setHangMuc(cu.getHangMuc());
        d.setDsGhiNhan(cu.getDsGhiNhan());
        return d;
    }

    /**
     * Thêm cột văn bản vào bảng hạng mục dạng cây.
     * @param <T> kiểu dữ liệu của một dòng trong bảng
     * @param table bảng hiển thị dữ liệu
     * @param ten tên hiển thị
     * @param giaTri hàm lấy nội dung cột từ một dòng dữ liệu
     * @param rong chiều rộng
     */
    private static <T> void cotCay(TreeTableView<T> table, String ten, Function<T, String> giaTri, double rong) {
        TreeTableColumn<T, String> c = new TreeTableColumn<>(ten);
        c.setCellValueFactory(v -> new SimpleStringProperty(
                v.getValue().getValue() == null ? "" : giaTri.apply(v.getValue().getValue())));
        c.setPrefWidth(rong);
        c.setSortable(false);
        table.getColumns().add(c);
    }

    /**
     * Dùng cùng bộ chọn đa dịch vụ, chuyển thành dòng dự toán độc lập với lượt khám.
     * @param owner cửa sổ chủ của hộp thoại
     * @param hienTai dữ liệu hiện tại
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    public static Optional<List<DuToanDichVu>> chonDuToan(Window owner, List<DuToanDichVu> hienTai) {
        List<ChiDinhDichVu> nhap = hienTai.stream().map(dt -> {
            ChiDinhDichVu d = new ChiDinhDichVu();
            d.setDichVu(dt.getDichVu()); d.setSoLuong(dt.getSoLuong());
            d.setDonGia(dt.getDonGia()); d.setDonViTinh(dt.getDonViTinh());
            return d;
        }).toList();
        return chonDichVu(owner, null, null, nhap).map(ds -> ds.stream().map(d -> {
            DuToanDichVu dt = new DuToanDichVu(null, d.getDichVu());
            dt.setSoLuong(d.getSoLuong()); dt.setDonGia(d.getDonGia()); dt.setDonViTinh(d.getDonViTinh());
            return dt;
        }).toList());
    }

    /**
     * Chọn các dịch vụ cần chỉ định cho lượt khám.
     * @param owner cửa sổ chủ của hộp thoại
     * @param maPhieu mã phiếu khám
     * @param g ghi nhận khám
     * @param hienTai dữ liệu hiện tại
     * @return lựa chọn của người dùng, rỗng nếu hủy
     */
    public static Optional<List<ChiDinhDichVu>> chonDichVu(Window owner, String maPhieu, GhiNhanKham g,
            List<ChiDinhDichVu> hienTai) {
        entity.PhieuKham phieu = maPhieu == null ? null : KhamBenh_BUS.layPhieuCuaToi(App.session, maPhieu);
        Map<String, ChiDinhDichVu> chon = new LinkedHashMap<>();
        for (ChiDinhDichVu cu : hienTai)
            if (g == null || cu.getDsGhiNhan().contains(g))
                chon.put(cu.getMaDichVu(), saoChepDichVu(cu));
        if (phieu != null && phieu.getMaHoaDonPhiKham() != null)
            chon.values().stream().filter(d -> bus.HoaDon_BUS.MA_DICH_VU_PHI_KHAM.equals(d.getMaDichVu()))
                    .forEach(d -> d.setDonGia(java.math.BigDecimal.ZERO));
        TextField tim = new TextField();
        tim.setPromptText("Tìm mã, tên dịch vụ (có dấu hoặc không dấu)");
        HBox.setHgrow(tim, Priority.ALWAYS);
        ComboBox<String> nhom = new ComboBox<>();
        nhom.getItems().add("Tất cả nhóm");
        nhom.getItems().addAll(KhamBenh_BUS.nhomDichVu(App.session));
        nhom.getSelectionModel().selectFirst();
        TreeTableView<DichVu> table = new TreeTableView<>();
        table.setShowRoot(false);
        table.setPrefHeight(250);
        table.setPlaceholder(new Label("Không có kết quả. Thử xóa từ khóa hoặc chọn Tất cả nhóm."));
        cotCay(table, "Nhóm / Tên dịch vụ", DichVu::getTenDichVu, 340);
        cotCay(table, "Mã dịch vụ", d -> Objects.toString(d.getMaDichVu(), ""), 95);
        cotCay(table, "Đơn vị", d -> d.getMaDichVu() == null ? "" : Objects.toString(d.getDonViTinh(), ""), 80);
        cotCay(table, "Giá", d -> d.getMaDichVu() == null ? ""
                : FormatUtil.tien(KhamBenh_BUS.donGiaTrongLuot(phieu, d)), 130);
        TableView<ChiDinhDichVu> daChon = new TableView<>();
        daChon.setPrefHeight(150);
        cot(daChon, "Dịch vụ đã chọn", ChiDinhDichVu::getTenDichVu, 350);
        cot(daChon, "Đơn vị", ChiDinhDichVu::getDonViTinh, 80);
        TableColumn<ChiDinhDichVu, ChiDinhDichVu> sl = new TableColumn<>("Số lượng");
        sl.setPrefWidth(135);
        sl.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyObjectWrapper<>(v.getValue()));
        sl.setCellFactory(v -> new TableCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param item giá trị của dòng đang hiển thị
             * @param empty ô không có dữ liệu
             */
            protected void updateItem(ChiDinhDichVu item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(null);
                if (!empty && item != null) {
                    Spinner<Integer> so = new Spinner<>(1, 9999, item.getSoLuong());
                    so.setPrefWidth(110);
                    so.valueProperty().addListener((o, a, b) -> item.setSoLuong(b));
                    setGraphic(so);
                }
            }
        });
        daChon.getColumns().add(sl);
        Runnable hienChon = () -> daChon.setItems(FXCollections.observableArrayList(chon.values()));
        TreeTableColumn<DichVu, DichVu> ck = new TreeTableColumn<>("Chọn");
        ck.setPrefWidth(70);
        ck.setSortable(false);
        ck.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyObjectWrapper<>(v.getValue().getValue()));
        ck.setCellFactory(v -> new TreeTableCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param dv dịch vụ
             * @param empty ô không có dữ liệu
             */
            protected void updateItem(DichVu dv, boolean empty) {
                super.updateItem(dv, empty);
                setGraphic(null);
                if (!empty && dv != null && dv.getMaDichVu() != null) {
                    CheckBox nut = new CheckBox();
                    nut.setAccessibleText("Chọn " + dv.getTenDichVu());
                    nut.setSelected(chon.containsKey(dv.getMaDichVu()));
                    nut.setOnAction(e -> {
                        if (nut.isSelected()) {
                            ChiDinhDichVu d = hienTai.stream().filter(x -> x.getMaDichVu().equals(dv.getMaDichVu()))
                                    .findFirst().map(BacSiDialog::saoChepDichVu).orElseGet(() -> {
                                        ChiDinhDichVu moi = new ChiDinhDichVu(maPhieu, dv.getMaDichVu());
                                        moi.setDichVu(dv);
                                        moi.setDonGia(KhamBenh_BUS.donGiaTrongLuot(phieu, dv));
                                        moi.setDonViTinh(dv.getDonViTinh());
                                        return moi;
                                    });
                            if (phieu != null && phieu.getMaHoaDonPhiKham() != null
                                    && bus.HoaDon_BUS.MA_DICH_VU_PHI_KHAM.equals(dv.getMaDichVu()))
                                d.setDonGia(KhamBenh_BUS.donGiaTrongLuot(phieu, dv));
                            List<GhiNhanKham> refs = new ArrayList<>(d.getDsGhiNhan());
                            if (g != null && !refs.contains(g))
                                refs.add(g);
                            d.setDsGhiNhan(refs);
                            d.setSoRang(String.join(",",
                                    refs.stream().flatMap(x -> x.getDsRang().stream()).distinct().sorted().toList()));
                            chon.put(dv.getMaDichVu(), d);
                            table.refresh();
                        } else
                            chon.remove(dv.getMaDichVu());
                        hienChon.run();
                    });
                    setGraphic(nut);
                }
            }
        });
        table.getColumns().add(ck);
        int[] trang = { 0 };
        Label page = new Label();
        Button truoc = new Button("Trước"), sau = new Button("Tiếp"), xoaTim = new Button("Xóa tìm");
        Runnable tai = () -> {
            try {
                List<DichVu> ds = KhamBenh_BUS.timDichVu(App.session, tim.getText().trim(),
                        nhom.getSelectionModel().getSelectedIndex() == 0 ? "" : nhom.getValue(), trang[0]);
                TreeItem<DichVu> root = new TreeItem<>();
                Map<String, TreeItem<DichVu>> cacNhom = new LinkedHashMap<>();
                for (DichVu dv : ds) {
                    String ten = Objects.toString(dv.getNhomDichVu(), "Khác");
                    TreeItem<DichVu> cha = cacNhom.computeIfAbsent(ten, n -> {
                        DichVu nhan = new DichVu();
                        nhan.setTenDichVu("Nhóm: " + n);
                        TreeItem<DichVu> item = new TreeItem<>(nhan);
                        item.setExpanded(true);
                        root.getChildren().add(item);
                        return item;
                    });
                    cha.getChildren().add(new TreeItem<>(dv));
                }
                table.setRoot(root);
                page.setText("Trang " + (trang[0] + 1));
                truoc.setDisable(trang[0] == 0);
                sau.setDisable(ds.size() < 30);
            } catch (RuntimeException ex) {
                AlertUtil.baoLoi(ex.getMessage());
            }
        };
        Runnable timLai = () -> {
            trang[0] = 0;
            tai.run();
        };
        javafx.animation.PauseTransition tre = new javafx.animation.PauseTransition(javafx.util.Duration.millis(250));
        tre.setOnFinished(e -> timLai.run());
        tim.textProperty().addListener((o, a, b) -> tre.playFromStart());
        tim.setOnAction(e -> {
            tre.stop();
            timLai.run();
        });
        nhom.setOnAction(e -> timLai.run());
        xoaTim.setOnAction(e -> {
            tim.clear();
            nhom.getSelectionModel().selectFirst();
            timLai.run();
        });
        truoc.setOnAction(e -> {
            trang[0]--;
            tai.run();
        });
        sau.setOnAction(e -> {
            trang[0]++;
            tai.run();
        });
        Button bo = new Button("Bỏ dịch vụ đang chọn");
        bo.setOnAction(e -> {
            ChiDinhDichVu dv = daChon.getSelectionModel().getSelectedItem();
            if (dv != null) {
                chon.remove(dv.getMaDichVu());
                hienChon.run();
                table.refresh();
            }
        });
        Label huongDan = new Label("Tích các dịch vụ cần dùng. Nhập số lượng theo đơn vị; không tự tính theo số răng.");
        huongDan.setWrapText(true);
        VBox content = form(new HBox(8, tim, xoaTim), nhom, table, new HBox(8, truoc, page, sau), huongDan, daChon, bo);
        if (g != null) {
            Label viTriDong = new Label("Răng / vùng: " + g.getViTriString());
            viTriDong.setWrapText(true);
            content.getChildren().addFirst(viTriDong);
        }
        if (hienTai.stream().anyMatch(d -> d.getDsGhiNhan().size() > 1)) {
            Label chung = new Label("Dịch vụ dùng cho nhiều dòng khám có một số lượng tổng, chỉ tính tiền một lần.");
            chung.setWrapText(true);
            content.getChildren().add(chung);
        }
        ScrollPane cuon = new ScrollPane(content);
        cuon.setFitToWidth(true);
        cuon.setPrefViewportWidth(810);
        cuon.setPrefViewportHeight(620);
        Dialog<List<ChiDinhDichVu>> d = tao(owner, maPhieu == null ? "Chọn các dịch vụ dự toán" : "Chọn dịch vụ theo nhóm",
                cuon);
        List<ChiDinhDichVu> result = new ArrayList<>();
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            try {
                result.clear();
                for (ChiDinhDichVu cu : hienTai) {
                    if (chon.containsKey(cu.getMaDichVu()))
                        continue;
                    ChiDinhDichVu n = saoChepDichVu(cu);
                    boolean cuaDong = g != null && n.getDsGhiNhan().contains(g);
                    if (cuaDong)
                        n.setDsGhiNhan(n.getDsGhiNhan().stream().filter(x -> x != g).toList());
                    if (cuaDong && n.getDsGhiNhan().isEmpty())
                        continue;
                    if (g != null)
                        result.add(n);
                }
                // Phạm vi được kiểm tra khi xác nhận dòng khám, sau khi chọn răng và dịch vụ xong.
                result.addAll(chon.values());
            } catch (RuntimeException ex) {
                AlertUtil.baoLoi(ex.getMessage());
                e.consume();
            }
        });
        d.setResultConverter(b -> b == ButtonType.OK ? result : null);
        hienChon.run();
        tai.run();
        Optional<List<ChiDinhDichVu>> value = d.showAndWait();
        tre.stop();
        return value;
    }

    /**
     * Mở biểu mẫu chọn thuốc và nhập hướng dẫn sử dụng.
     * @param owner cửa sổ chủ của hộp thoại
     * @param ma mã định danh cần xử lý
     * @param cu chi tiết cấp thuốc
     * @param luu lưu
     */
    static void chonThuoc(Window owner, String ma, ChiTietCapThuoc cu,
            java.util.function.Consumer<ChiTietCapThuoc> luu) {
        List<Thuoc> tatCa = KhamBenh_BUS.danhSachThuoc(App.session);
        ComboBox<Thuoc> thuoc = new ComboBox<>(FXCollections.observableArrayList(tatCa));
        thuoc.setId("cbb_thuoc");
        thuoc.setPromptText("Chọn thuốc");
        thuoc.setMaxWidth(Double.MAX_VALUE);
        thuoc.setMinWidth(0);
        HBox.setHgrow(thuoc, Priority.ALWAYS);
        if (cu != null)
            tatCa.stream().filter(t -> t.getMaThuoc().equals(cu.getMaThuoc())).findFirst().ifPresent(thuoc::setValue);
        Button tim = new Button("Tìm thuốc");
        tim.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        tim.setTooltip(new Tooltip("Tìm thuốc theo mã hoặc tên"));
        tim.setOnAction(e -> {
            TextField tu = new TextField();
            tu.setPromptText("Tìm mã hoặc tên thuốc");
            TableView<Thuoc> ds = new TableView<>(FXCollections.observableArrayList(tatCa));
            cot(ds, "Mã", Thuoc::getMaThuoc, 90);
            cot(ds, "Tên thuốc", Thuoc::getTenThuoc, 300);
            cot(ds, "Đơn vị", Thuoc::getDonViTinh, 90);
            ds.setPrefSize(500, 300);
            tu.textProperty()
                    .addListener((o, a,
                            b) -> ds.setItems(FXCollections.observableArrayList(tatCa.stream().filter(t -> GoiTuKhoa
                                    .chuanHoa(t.getMaThuoc() + " " + t.getTenThuoc()).contains(GoiTuKhoa.chuanHoa(b)))
                                    .toList())));
            Dialog<Thuoc> d = tao(owner, "Chọn thuốc", form(tu, ds));
            d.getDialogPane().lookupButton(ButtonType.OK).disableProperty()
                    .bind(ds.getSelectionModel().selectedItemProperty().isNull());
            d.setResultConverter(b -> b == ButtonType.OK ? ds.getSelectionModel().getSelectedItem() : null);
            d.showAndWait().ifPresent(thuoc::setValue);
        });
        Spinner<Integer> sl = new Spinner<>(1, 9999, cu == null ? 1 : cu.getSoLuong());
        sl.setId("sp_soLuongThuoc");
        sl.setPrefWidth(95);
        ComboBox<String> duong = new ComboBox<>(FXCollections.observableArrayList("Uống", "Bôi", "Súc miệng"));
        duong.setId("cbb_duongDung");
        duong.setMaxWidth(Double.MAX_VALUE);
        duong.getStyleClass().add("route-input");
        duong.setEditable(true);
        duong.setPromptText("Đường dùng");
        duong.setValue(cu == null ? "" : cu.getDuongDung());
        TextField lan = new TextField(cu == null ? "" : Objects.toString(cu.getSoLanNgay(), ""));
        lan.setId("txt_soLanNgay");
        TextField lieu = new TextField(cu == null ? "" : cu.getLieuMoiLan());
        lieu.setId("txt_lieuMoiLan");
        lieu.setPromptText("Lượng mỗi lần");
        var donViLieu = new ComboBox<String>();
        donViLieu.getItems().addAll("viên", "ml", "mg", "g", "giọt", "gói", "lần xịt");
        donViLieu.setPromptText("Đơn vị");
        var lieuCu = lieu.getText() == null ? "" : lieu.getText().strip();
        var tach = java.util.regex.Pattern.compile("(?iu)^([0-9]+(?:[.,/][0-9]+)?)\\s+(.+)$").matcher(lieuCu);
        if (tach.matches()) {
            lieu.setText(tach.group(1));
            if (!donViLieu.getItems().contains(tach.group(2))) donViLieu.getItems().add(tach.group(2));
            donViLieu.setValue(tach.group(2));
        }
        if (donViLieu.getValue()==null && thuoc.getValue()!=null)
            donViLieu.setValue(thuoc.getValue().getDonViTinh());
        thuoc.valueProperty().addListener((o,a,b)->{if(b!=null)donViLieu.setValue(b.getDonViTinh());});
        TextField ngay = new TextField(cu == null ? "" : Objects.toString(cu.getSoNgay(), ""));
        ngay.setId("txt_soNgay");
        lan.setPrefColumnCount(4);
        ngay.setPrefColumnCount(4);
        List<CheckBox> buoi = new ArrayList<>();
        Set<String> buoiCu = new LinkedHashSet<>();
        if (cu != null && cu.getBuoiDung() != null && !cu.getBuoiDung().isBlank())
            buoiCu.addAll(Arrays.asList(cu.getBuoiDung().split("\\s*[,;]\\s*")));
        FlowPane cacBuoi = new FlowPane(10, 8);
        for (String ten : List.of("Sáng", "Trưa", "Chiều", "Tối", "Không xác định")) {
            CheckBox nut = new CheckBox(ten);
            nut.setSelected(buoiCu.stream().anyMatch(b -> b.equalsIgnoreCase(ten)));
            buoiCu.removeIf(b -> b.equalsIgnoreCase(ten));
            buoi.add(nut);
            cacBuoi.getChildren().add(nut);
        }
        for (CheckBox nut : buoi)
            nut.setOnAction(e -> {
                if (!nut.isSelected())
                    return;
                if (nut == buoi.getLast())
                    buoi.subList(0, 4).forEach(c -> c.setSelected(false));
                else
                    buoi.getLast().setSelected(false);
            });
        TextField buoiKhac = new TextField(String.join("; ", buoiCu));
        buoiKhac.setPromptText("Buổi dùng khác đã lưu");
        TextField ham = new TextField(cu == null ? "" : cu.getHamLuongDangDung());
        TextArea cd = area(cu == null ? null : cu.getChanDoanLienQuan(), 2);
        TextArea hd = area(cu == null ? null : cu.getGhiChuCapThuoc(), 2);
        hd.setId("ta_huongDanThuoc");
        hd.setPromptText("Ghi chú / hướng dẫn cụ thể");
        VBox boSung = form(new Label("Hàm lượng / dạng dùng"), ham, new Label("Chẩn đoán liên quan"), cd);
        if (!buoiCu.isEmpty())
            boSung.getChildren().addAll(new Label("Buổi dùng đã lưu"), buoiKhac);
        TitledPane chiTiet = new TitledPane("Thông tin bổ sung", boSung);
        chiTiet.setExpanded(false);
        boolean coBoSung = !ham.getText().isBlank() || !cd.getText().isBlank() || !buoiCu.isEmpty();
        chiTiet.setVisible(coBoSung);
        chiTiet.setManaged(coBoSung);
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        for (int i=0;i<2;i++) {
            var column = new ColumnConstraints();
            column.setPercentWidth(50);
            grid.getColumnConstraints().add(column);
        }
        sl.setMaxWidth(Double.MAX_VALUE);
        lieu.setMinWidth(0);
        HBox.setHgrow(lieu,Priority.ALWAYS);
        grid.add(BacSiUI.field("Thuốc",new HBox(8,thuoc,tim)),0,0,2,1);
        grid.add(BacSiUI.field("Số lượng cấp",sl),0,1);
        grid.add(BacSiUI.field("Đường dùng",duong),1,1);
        grid.add(BacSiUI.field("Lượng dùng mỗi lần",new HBox(8,lieu,donViLieu)),0,2);
        grid.add(BacSiUI.field("Số lần mỗi ngày",lan),1,2);
        grid.add(BacSiUI.field("Số ngày dùng",ngay),0,3);
        grid.add(BacSiUI.field("Buổi dùng",cacBuoi),0,4,2,1);
        grid.add(BacSiUI.field("Hướng dẫn",hd),0,5,2,1);
        var dialog = BacSiUI.dialog(owner,cu == null ? "Chọn thuốc và cách dùng" : "Sửa thuốc trong đơn",
                new VBox(12,grid,chiTiet),620,cu == null ? "Thêm vào đơn" : "Cập nhật thuốc",() -> {
            Thuoc t = thuoc.getValue();
            ChiTietCapThuoc ct = new ChiTietCapThuoc(ma, t.getMaThuoc(), sl.getValue(), hd.getText().trim());
            ct.setThuoc(t);
            ct.setHamLuongDangDung(ham.getText().trim());
            String luong = lieu.getText().strip();
            if (!luong.isEmpty() && !luong.equals(lieuCu) && !luong.matches("[0-9]+(?:[.,/][0-9]+)?"))
                throw new IllegalArgumentException("Nhập lượng dùng và chọn đơn vị riêng.");
            if (!luong.isEmpty() && donViLieu.getValue()==null) throw new IllegalArgumentException("Chọn đơn vị lượng dùng.");
            boolean giuLieuCu = cu != null && luong.equals(lieuCu) && !luong.matches("[0-9]+(?:[.,/][0-9]+)?");
            ct.setLieuMoiLan(luong.isEmpty() || giuLieuCu ? luong : luong + " " + donViLieu.getValue());
            ct.setDuongDung(duong.getEditor().getText().trim());
            ct.setSoLanNgay(lan.getText().isBlank() ? null : ValidateUtil.soLuong(lan.getText()));
            ct.setSoNgay(ngay.getText().isBlank() ? null : ValidateUtil.soLuong(ngay.getText()));
            List<String> dsBuoi = new ArrayList<>(
                    buoi.stream().filter(CheckBox::isSelected).map(CheckBox::getText).toList());
            if (!buoiKhac.getText().isBlank())
                dsBuoi.add(buoiKhac.getText().trim());
            ct.setBuoiDung(String.join(", ", dsBuoi));
            ct.setChanDoanLienQuan(cd.getText().trim());
            if (cu != null)
                ct.setNgayKe(cu.getNgayKe());
            KhamBenh_BUS.kiemTraThuoc(ct);
            luu.accept(ct);
            return Boolean.TRUE;
        });
        var submit = dialog.getDialogPane().lookupButton(dialog.getDialogPane().getButtonTypes().getFirst());
        submit.setId("btn_ghiThuoc");
        submit.disableProperty().bind(thuoc.valueProperty().isNull());
        dialog.showAndWait();
    }

    /**
     * Xem tệp đã lưu.
     * @param owner cửa sổ chủ của hộp thoại
     * @param phieu phiếu khám đang xử lý
     */
    public static void xemTepDaLuu(Window owner, PhieuKham phieu) {
        TableView<KetQuaKham> ds = new TableView<>();
        ds.setPrefSize(820, 240);
        cot(ds, "Ngày thực hiện", k -> FormatUtil.ngayGio(k.getNgayThucHien()), 145);
        cot(ds, "Người ghi", k -> k.getNguoiGhi().getHoTen(), 150);
        cot(ds, "Nhận xét", KetQuaKham::getNhanXet, 300);
        cot(ds, "Tệp", k -> Objects.toString(k.getTenTep(), "Không đính kèm"), 190);
        TextArea chiTiet = area(null, 4);
        chiTiet.setEditable(false);
        ds.getSelectionModel().selectedItemProperty().addListener((o, a, k) -> {
            if (k != null)
                chiTiet.setText(k.getNhanXet() + "\nLý do bổ sung: " + Objects.toString(k.getLyDoBoSung(), "")
                        + "\nMã ghi nhận: " + k.getGhiNhan().getMaGhiNhan());
        });
        Runnable tai = () -> ds.setItems(
                FXCollections.observableArrayList(bus.KetQuaKham_BUS.danhSach(App.session, phieu.getMaPhieuKham())));
        tai.run();
        Button xem = new Button("Xem ảnh"), taiTep = new Button("Lưu tệp ra máy…");
        xem.setOnAction(e -> {
            KetQuaKham k = ds.getSelectionModel().getSelectedItem();
            if (k == null || k.getLoaiTep() == null || !k.getLoaiTep().startsWith("image/"))
                return;
            try {
                byte[] bytes = bus.KetQuaKham_BUS.docTep(App.session, k.getMaKetQua(), phieu.getMaPhieuKham());
                javafx.scene.image.Image im = new javafx.scene.image.Image(new java.io.ByteArrayInputStream(bytes));
                if (im.isError())
                    throw new IllegalArgumentException(MaThongBao.BS20);
                javafx.scene.image.ImageView v = new javafx.scene.image.ImageView(im);
                v.setPreserveRatio(true);
                v.setFitWidth(800);
                v.setFitHeight(620);
                tao(owner, k.getTenTep(), new ScrollPane(v)).showAndWait();
            } catch (RuntimeException ex) {
                AlertUtil.baoLoi(ex.getMessage());
            }
        });
        taiTep.setOnAction(e -> {
            KetQuaKham k = ds.getSelectionModel().getSelectedItem();
            if (k == null || k.getTenTep() == null)
                return;
            javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
            chooser.setTitle("Lưu bản sao kết quả");
            chooser.setInitialFileName(java.nio.file.Path.of(k.getTenTep()).getFileName().toString());
            java.io.File f = chooser.showSaveDialog(owner);
            if (f == null)
                return;
            try {
                java.nio.file.Files.write(f.toPath(),
                        bus.KetQuaKham_BUS.docTep(App.session, k.getMaKetQua(), phieu.getMaPhieuKham()));
            } catch (Exception ex) {
                AlertUtil.baoLoi(MaThongBao.TB09);
            }
        });
        tao(owner, "Tệp đã lưu · " + phieu.getTenBenhNhan(), form(new HBox(8, xem, taiTep), ds, chiTiet)).showAndWait();
    }

    /**
     * Hiển thị trạng thái khám ở từng dòng của bảng phiếu.
     * @param table bảng hiển thị dữ liệu
     */
    public static void cotTrangThaiPhieu(TableView<PhieuKham> table) {
        TableColumn<PhieuKham, String> c = new TableColumn<>("Trạng thái");
        c.setPrefWidth(125);
        c.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTrangThai().name()));
        c.setCellFactory(col -> new TableCell<>() {
            /**
             * Cập nhật chữ và thành phần hiển thị khi ô được dùng cho dòng khác.
             * @param v giá trị cần xét
             * @param empty ô không có dữ liệu
             */
            @Override
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(null);
                setGraphic(null);
                if (!empty && v != null) {
                    TrangThaiPhieuKham t = TrangThaiPhieuKham.valueOf(v);
                    Label lb = new Label(t.toString());
                    lb.getStyleClass().add(switch (t) {
                    case CHO_KHAM -> "badge-cho";
                    case DANG_KHAM -> "badge-dang";
                    case HOAN_TAT, DA_THU_DU -> "badge-hoan";
                    });
                    setGraphic(lb);
                }
            }
        });
        table.getColumns().add(c);
    }

    /**
     * Chuyển dữ liệu nhật ký thành văn bản dễ đọc cho bác sĩ.
     * @param raw nội dung trước khi chuẩn hóa
     * @return nội dung nhật ký đã chuyển sang văn bản hiển thị
     */
    public static String nhatKyDeDoc(String raw) {
        int batDau = raw.indexOf("<phieu>");
        if (batDau < 0)
            return raw;
        try {
            javax.xml.parsers.DocumentBuilderFactory f = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_DTD, "");
            f.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            org.w3c.dom.Document doc = f.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(
                    raw.substring(batDau).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            StringBuilder out = new StringBuilder(raw.substring(0, batDau));
            docNhatKy(doc.getDocumentElement(), out, 0);
            return out.toString();
        } catch (Exception ex) {
            return raw.substring(0, batDau) + "Không hiển thị được nội dung phiên bản này.";
        }
    }

    /**
     * Đọc nội dung từng phần tử của nhật ký vào bộ đệm văn bản.
     * @param node thành phần giao diện
     * @param out nơi nhận nội dung đầu ra
     * @param muc giá trị hoặc mức cần xét
     */
    private static void docNhatKy(org.w3c.dom.Element node, StringBuilder out, int muc) {
        Map<String, String> nhan = Map.ofEntries(Map.entry("maPhieuKham", "Phiếu khám"),
                Map.entry("chanDoan", "Chẩn đoán"), Map.entry("ketQuaDieuTri", "Kết quả lượt khám"),
                Map.entry("ghiNhan", "Ghi nhận"), Map.entry("phieu", "Phiên bản hồ sơ"), Map.entry("dichVu", "Dịch vụ"),
                Map.entry("thuoc", "Thuốc"), Map.entry("noiDung", "Nội dung thực hiện"), Map.entry("ketQua", "Kết quả"),
                Map.entry("boSung", "Nội dung bổ sung"), Map.entry("rang", "Răng"), Map.entry("soRang", "Số răng"),
                Map.entry("thoiDiem", "Thời điểm"), Map.entry("ngayThucHien", "Ngày thực hiện"),
                Map.entry("phamVi", "Phạm vi"), Map.entry("trangThai", "Trạng thái"),
                Map.entry("phienBan", "Phiên bản"), Map.entry("maNhanVien", "Người ghi"),
                Map.entry("maGhiNhan", "Mã ghi nhận"), Map.entry("maHangMuc", "Mã hạng mục"),
                Map.entry("maDichVu", "Mã dịch vụ"), Map.entry("tenDichVu", "Tên dịch vụ"),
                Map.entry("soLuong", "Số lượng"), Map.entry("donGia", "Đơn giá đã lưu"),
                Map.entry("trieuChung", "Triệu chứng"), Map.entry("khamLamSang", "Khám lâm sàng"),
                Map.entry("tienSuTaiLanKham", "Tiền sử tại lần khám"),
                Map.entry("diUngTaiLanKham", "Dị ứng tại lần khám"), Map.entry("thuocDangDung", "Thuốc đang dùng"),
                Map.entry("danDo", "Dặn dò"), Map.entry("chanDoanSoBo", "Chẩn đoán sơ bộ"),
                Map.entry("ghiChuThuocTuMua", "Thuốc tự mua"), Map.entry("phacDieuTri", "Phác đồ cũ"),
                Map.entry("ngayHenTiep", "Ngày tái khám"), Map.entry("maThuoc", "Mã thuốc"),
                Map.entry("tenThuoc", "Tên thuốc"), Map.entry("donViTinh", "Đơn vị tính"),
                Map.entry("ghiChuCapThuoc", "Hướng dẫn"), Map.entry("hamLuongDangDung", "Hàm lượng / dạng dùng"),
                Map.entry("lieuMoiLan", "Liều mỗi lần"), Map.entry("duongDung", "Đường dùng"),
                Map.entry("soLanNgay", "Lần/ngày"), Map.entry("soNgay", "Số ngày"), Map.entry("buoiDung", "Buổi dùng"),
                Map.entry("chanDoanLienQuan", "Chẩn đoán liên quan"), Map.entry("ngayKe", "Ngày kê"),
                Map.entry("lienKet", "Liên kết"));
        List<org.w3c.dom.Element> con = new ArrayList<>();
        for (org.w3c.dom.Node n = node.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof org.w3c.dom.Element e)
                con.add(e);
        out.append("  ".repeat(muc)).append(nhan.getOrDefault(node.getTagName(), node.getTagName())).append(": ");
        if (con.isEmpty())
            out.append(node.getTextContent());
        out.append("\n");
        for (org.w3c.dom.Element e : con)
            docNhatKy(e, out, muc + 1);
    }

    /**
     * Định dạng ngày.
     * @param ngay ngày được xét
     */
    public static void dinhDangNgay(DatePicker ngay) {
        ngay.setPromptText("dd/MM/yyyy");
        ngay.setConverter(new javafx.util.StringConverter<>() {
            /**
             * Tạo chuỗi hiển thị cho ngày.
             * @param d ngày
             * @return chuỗi biểu diễn dùng để hiển thị
             */
            public String toString(java.time.LocalDate d) {
                return FormatUtil.ngay(d);
            }

            /**
             * Chuyển văn bản hiển thị về giá trị của bộ chọn.
             * @param v giá trị cần xét
             * @return ngày
             */
            public java.time.LocalDate fromString(String v) {
                if (v == null || v.isBlank())
                    return null;
                return java.time.LocalDate.parse(v.trim(), java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")
                        .withResolverStyle(java.time.format.ResolverStyle.STRICT));
            }
        });
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private BacSiDialog() {
    }
}
