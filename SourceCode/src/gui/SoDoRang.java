package gui;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;

import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

/** Chọn nhiều răng trên hai cung hàm. Lựa chọn tạm không phải chẩn đoán. */
public class SoDoRang extends VBox {
    /** Tập mã răng đã chọn. */
    private final Set<String> dsChon = new LinkedHashSet<>();
    /** Nút răng. */
    private final Map<String, ToggleButton> nutRang = new LinkedHashMap<>();
    /** Nhãn chọn. */
    private final Label lb_chon = new Label();
    /** Các thẻ nội dung của màn hình. */
    private final TabPane tabs = new TabPane();

    /** Khởi tạo sơ đồ răng và gắn các điều khiển. */
    public SoDoRang() { this(true); }

    /**
     * Khởi tạo sơ đồ răng và gắn các điều khiển.
     * @param rangSua răng sữa
     */
    SoDoRang(boolean rangSua) {
        setSpacing(8);
        lb_chon.setWrapText(true);
        tabs.getTabs().add(taoTab("Răng vĩnh viễn · 32", false));
        if(rangSua) tabs.getTabs().add(taoTab("Răng sữa · 20", true));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        Button tren = new Button("Chọn hàm trên");
        Button duoi = new Button("Chọn hàm dưới");
        Button hai = new Button("Chọn cả bộ");
        Button bo = new Button("Bỏ tất cả");
        tren.setOnAction(e -> chonNhanh(true, false));
        duoi.setOnAction(e -> chonNhanh(false, true));
        hai.setOnAction(e -> chonNhanh(true, true));
        bo.setOnAction(e -> setDsChon(List.of()));
        javafx.scene.layout.FlowPane nhanh = new javafx.scene.layout.FlowPane(6, 6, tren, duoi, hai, bo);
        Label huong = new Label(
                "Bên trái sơ đồ là bên phải bệnh nhân. Viền xanh + ✓: đang chọn. Đổi tab vẫn giữ các răng đã chọn.");
        huong.setWrapText(true);
        getChildren().addAll(nhanh, tabs, lb_chon, huong);
        capNhat();
    }

    /**
     * Hiển thị ghi nhận.
     * @param ds tập hợp ghi nhận khám
     */
    public void hienThiGhiNhan(Collection<entity.GhiNhanKham> ds) {
        Map<String, entity.GhiNhanKham.TrangThai> moiNhat = new LinkedHashMap<>();
        for (entity.GhiNhanKham g : ds)
            if (g.getMaGhiNhan() != null)
                for (String ma : g.getDsRang())
                    moiNhat.put(ma, g.getTrangThai());
        nutRang.forEach((ma, nut) -> {
            entity.GhiNhanKham.TrangThai tt = moiNhat.get(ma);
            String mau = tt == null ? "" : switch (tt) {
            case CHO_THUC_HIEN -> "#fff2bd";
            case DANG_THUC_HIEN -> "#ffdab3";
            case DA_THUC_HIEN, CO_KET_QUA -> "#d8efde";
            default -> "";
            };
            nut.setStyle(mau.isEmpty() ? "" : "-fx-background-color: " + mau + ";");
            nut.setTooltip(new Tooltip("Răng " + ma + (tt == null ? "" : " · Ghi nhận đã lưu gần nhất: " + tt)));
        });
    }

    /**
     * Dựng thẻ hiển thị cung răng và các nút chọn răng.
     * @param ten tên hiển thị
     * @param rangSua răng sữa
     * @return thẻ giao diện
     */
    private Tab taoTab(String ten, boolean rangSua) {
        CungRang cung = new CungRang(rangSua);
        ScrollPane scroll = new ScrollPane(cung);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setPrefViewportHeight(405);
        VBox box = new VBox(4, scroll);
        if (rangSua) {
            Label ghiChu = new Label(
                    "Mã FDI răng sữa 51–85; dùng chung ảnh minh họa, không dùng hình để suy ra tình trạng răng.");
            ghiChu.setWrapText(true);
            box.getChildren().add(ghiChu);
        }
        return new Tab(ten, box);
    }

    /** Nhóm các vị trí răng trên cùng một cung hàm. */
    private class CungRang extends Pane {
        /** Số mới phân từ. */
        private final int soMoiPhanTu;
        /** Hai hàm. */
        private final ToggleButton[][] haiHam;
        /** Nhãn “HÀM TRÊN”. */
        private final Label lb_tren = new Label("HÀM TRÊN");
        /** Nhãn “HÀM DƯỚI”. */
        private final Label lb_duoi = new Label("HÀM DƯỚI");
        /** Nhãn đánh dấu phía phải cung răng. */
        private final Label lb_phai = new Label("Phải bệnh nhân");
        /** Nhãn đánh dấu phía trái cung răng. */
        private final Label lb_trai = new Label("Trái bệnh nhân");

        /**
         * Tạo hai hàm theo bộ răng sữa hoặc răng vĩnh viễn.
         * @param rangSua răng sữa
         */
        CungRang(boolean rangSua) {
            soMoiPhanTu = rangSua ? 5 : 8;
            haiHam = new ToggleButton[2][soMoiPhanTu * 2];
            setMinWidth(rangSua ? 540 : 760);
            setPrefSize(rangSua ? 680 : 850, 400);
            setMinHeight(400);
            getChildren().addAll(lb_tren, lb_duoi, lb_phai, lb_trai);
            int dau = rangSua ? 5 : 1;
            for (int hang = 0; hang < 2; hang++) {
                int phanTuTrai = hang == 0 ? dau : dau + 3;
                int phanTuPhai = hang == 0 ? dau + 1 : dau + 2;
                for (int cot = 0; cot < soMoiPhanTu * 2; cot++) {
                    int q = cot < soMoiPhanTu ? phanTuTrai : phanTuPhai;
                    int n = cot < soMoiPhanTu ? soMoiPhanTu - cot : cot - soMoiPhanTu + 1;
                    String ma = "" + q + n;
                    ToggleButton nut = taoNutRang(ma, q, n, rangSua);
                    haiHam[hang][cot] = nut;
                    getChildren().add(nut);
                }
            }
        }

        /** Bố trí lại nội dung theo kích thước vùng hiển thị. */
        @Override
        protected void layoutChildren() {
            double w = getWidth();
            lb_phai.resizeRelocate(10, 4, 170, 24);
            lb_trai.resizeRelocate(w - 180, 4, 170, 24);
            lb_tren.resizeRelocate(w / 2 - 48, 4, 110, 24);
            lb_duoi.resizeRelocate(w / 2 - 48, 374, 110, 24);
            double gapGiua = 20;
            double buoc = (w - 28 - gapGiua) / (soMoiPhanTu * 2);
            for (int hang = 0; hang < 2; hang++) {
                for (int cot = 0; cot < soMoiPhanTu * 2; cot++) {
                    int n = cot < soMoiPhanTu ? soMoiPhanTu - cot : cot - soMoiPhanTu + 1;
                    double viTri = (n - 1.0) / (soMoiPhanTu - 1.0);
                    // Răng cửa gần đường giữa; răng hàm nằm về hai phía sau cung.
                    double doCong = 60 * viTri * viTri;
                    double y = hang == 0 ? 34 + doCong : 272 - doCong;
                    double x = 14 + cot * buoc + (cot >= soMoiPhanTu ? gapGiua : 0);
                    haiHam[hang][cot].resizeRelocate(x, y, buoc - 3, 94);
                }
            }
        }
    }

    /**
     * Tạo nút chọn cho một vị trí răng trên sơ đồ.
     * @param ma mã định danh cần xử lý
     * @param phanTu phần tử cần bố trí
     * @param viTri vị trí
     * @param rangSua răng sữa
     * @return nút chọn
     */
    private ToggleButton taoNutRang(String ma, int phanTu, int viTri, boolean rangSua) {
        ToggleButton nut = new ToggleButton(ma);
        nut.setContentDisplay(ContentDisplay.TOP);
        nut.setMinSize(0, 0);
        nut.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        int qAnh = rangSua ? phanTu - 4 : phanTu;
        int nAnh = rangSua && viTri >= 4 ? viTri + 2 : viTri;
        var url = getClass().getResource("/pic/rang/rang_" + qAnh + nAnh + ".png");
        if (url != null) {
            Image anh = new Image(url.toExternalForm());
            ImageView hinh = new ImageView(anh);
            hinh.setViewport(vungCoAnh(anh));
            hinh.setPreserveRatio(true);
            boolean rangHam = rangSua ? viTri >= 4 : viTri >= 6;
            double rong = rangHam ? 35 : viTri == 3 ? 24 : viTri >= 4 ? 27 : 25;
            double cao = viTri == 3 ? 64 : rangHam ? 53 : viTri >= 4 ? 57 : 54;
            if (rangSua) {
                rong *= 0.9;
                cao *= 0.9;
            }
            hinh.setFitWidth(rong);
            hinh.setFitHeight(cao);
            int huong = phanTu == 1 || phanTu == 4 || phanTu == 5 || phanTu == 8 ? -1 : 1;
            hinh.setRotate(huong * Math.min(16, (viTri - 1) * 2.5));
            nut.setGraphic(hinh);
        }
        nut.setTooltip(
                new Tooltip("Răng " + ma + (rangSua ? " · Răng sữa (ảnh minh họa chung)" : " · Răng vĩnh viễn")));
        nut.setAccessibleText("Răng " + ma + (rangSua ? ", răng sữa" : ", răng vĩnh viễn"));
        nut.getStyleClass().add("bacsi-rang");
        nut.setOnAction(e -> {
            if (nut.isSelected())
                dsChon.add(ma);
            else
                dsChon.remove(ma);
            capNhat();
        });
        nutRang.put(ma, nut);
        return nut;
    }

    /**
     * Chỉ cắt vùng hiển thị trong ImageView; giữ nguyên toàn bộ file PNG người dùng cung cấp.
     * @param anh ảnh
     * @return vùng ảnh
     */
    private Rectangle2D vungCoAnh(Image anh) {
        int w = (int) anh.getWidth(), h = (int) anh.getHeight();
        int trai = w, tren = h, phai = -1, duoi = -1;
        var pixel = anh.getPixelReader();
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                if ((pixel.getArgb(x, y) >>> 24) > 16) {
                    trai = Math.min(trai, x);
                    phai = Math.max(phai, x);
                    tren = Math.min(tren, y);
                    duoi = Math.max(duoi, y);
                }
            }
        return phai < trai ? new Rectangle2D(0, 0, w, h)
                : new Rectangle2D(trai, tren, phai - trai + 1, duoi - tren + 1);
    }

    /**
     * Chọn nhanh.
     * @param tren giới hạn trên
     * @param duoi giới hạn dưới
     */
    private void chonNhanh(boolean tren, boolean duoi) {
        boolean rangSua = tabs.getSelectionModel().getSelectedIndex() == 1;
        for (String ma : nutRang.keySet()) {
            int q = ma.charAt(0) - '0';
            boolean hamTren = q % 4 == 1 || q % 4 == 2;
            if ((q >= 5) == rangSua && (hamTren ? tren : duoi))
                dsChon.add(ma);
        }
        capNhat();
    }

    /** Cập nhật sơ đồ răng. */
    private void capNhat() {
        nutRang.forEach((ma, nut) -> {
            boolean chon = dsChon.contains(ma);
            nut.setSelected(chon);
            nut.setText((chon ? "✓ " : "") + ma);
        });
        String vinhVien = String.join(", ", dsChon.stream().filter(r -> r.charAt(0) < '5').sorted().toList());
        String rangSua = String.join(", ", dsChon.stream().filter(r -> r.charAt(0) >= '5').sorted().toList());
        lb_chon.setText(dsChon.isEmpty() ? "Chưa chọn răng"
                : "Đang chọn " + dsChon.size() + " răng" + (vinhVien.isEmpty() ? "" : " · Vĩnh viễn: " + vinhVien)
                        + (rangSua.isEmpty() ? "" : " · Răng sữa: " + rangSua));
    }

    /** @return bản sao tập mã răng đang chọn */
    public Set<String> getDsChon() {
        return new LinkedHashSet<>(dsChon);
    }

    /** @param ds tập mã răng đã chọn cần gán */
    public void setDsChon(Collection<String> ds) {
        dsChon.clear();
        if (ds != null)
            dsChon.addAll(ds);
        capNhat();
    }
}
