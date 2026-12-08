package util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.SnapshotParameters;
import javafx.scene.paint.Color;
import javafx.scene.transform.Transform;

/** Đưa bản xem trước JavaFX vào tệp PDF khổ A4 dưới dạng ảnh. */
public final class PdfImageUtil {
    /** Dùng lớp qua các thành viên tĩnh. */
    private PdfImageUtil() { }

    /**
     * Điều chỉnh kích thước theo khung trang in.
     * @param khung khung hiển thị
     * @param trang trang cần hiển thị
     */
    public static void vuaKhung(javafx.scene.control.ScrollPane khung, javafx.scene.layout.Region trang) {
        javafx.scene.Group noiDung = new javafx.scene.Group(trang);
        javafx.scene.transform.Scale tiLe = new javafx.scene.transform.Scale(1, 1, 0, 0);
        noiDung.getTransforms().add(tiLe);
        khung.setContent(new javafx.scene.Group(noiDung));
        khung.setFitToWidth(false);
        khung.setFitToHeight(false);
        khung.setMinSize(0, 0);
        Runnable capNhat = () -> {
            var vung = khung.getViewportBounds();
            var kichThuoc = trang.getLayoutBounds();
            if (vung.getWidth() <= 4 || vung.getHeight() <= 4
                    || kichThuoc.getWidth() <= 0 || kichThuoc.getHeight() <= 0)
                return;
            double muc = Math.min(1, Math.min((vung.getWidth() - 4) / kichThuoc.getWidth(),
                    (vung.getHeight() - 4) / kichThuoc.getHeight()));
            tiLe.setX(muc);
            tiLe.setY(muc);
        };
        khung.viewportBoundsProperty().addListener((o, cu, moi) -> capNhat.run());
        trang.layoutBoundsProperty().addListener((o, cu, moi) -> capNhat.run());
        capNhat.run();
    }

    /**
     * Ghi ảnh của trang chứng từ vào tệp PDF khổ A4.
     * @param trang trang cần hiển thị
     * @param tep đường dẫn tệp PDF cần ghi
     */
    public static void luuTrangA4(Node trang, Path tep) throws IOException {
        trang.applyCss();
        if (trang instanceof Parent parent) parent.layout();
        SnapshotParameters thamSo = new SnapshotParameters();
        thamSo.setFill(Color.WHITE);
        thamSo.setTransform(Transform.scale(2, 2));
        var anh = trang.snapshot(thamSo, null);
        int rong = (int) anh.getWidth();
        int cao = (int) anh.getHeight();
        ByteArrayOutputStream duLieuAnh = new ByteArrayOutputStream();
        try (var nen = new DeflaterOutputStream(duLieuAnh)) {
            var diemAnh = anh.getPixelReader();
            byte[] dong = new byte[rong * 3];
            for (int y = 0; y < cao; y++) {
                for (int x = 0; x < rong; x++) {
                    int mau = diemAnh.getArgb(x, y);
                    dong[x * 3] = (byte) (mau >> 16);
                    dong[x * 3 + 1] = (byte) (mau >> 8);
                    dong[x * 3 + 2] = (byte) mau;
                }
                nen.write(dong);
            }
        }
        double tyLe = Math.min(559.0 / rong, 806.0 / cao);
        double w = rong * tyLe;
        double h = cao * tyLe;
        byte[] lenh = String.format(java.util.Locale.ROOT, "q %.3f 0 0 %.3f %.3f %.3f cm /Im0 Do Q\n",
                w, h, (595 - w) / 2, 824 - h).getBytes(StandardCharsets.US_ASCII);
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> viTri = new ArrayList<>();
        ghi(pdf, "%PDF-1.4\n");
        doiTuong(pdf, viTri, 1, "<< /Type /Catalog /Pages 2 0 R >>");
        doiTuong(pdf, viTri, 2, "<< /Type /Pages /Kids [3 0 R] /Count 1 >>");
        doiTuong(pdf, viTri, 3, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842]"
                + " /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>");
        luong(pdf, viTri, 4, "/Type /XObject /Subtype /Image /Width " + rong + " /Height " + cao
                + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode", duLieuAnh.toByteArray());
        luong(pdf, viTri, 5, "", lenh);
        int xref = pdf.size();
        ghi(pdf, "xref\n0 6\n0000000000 65535 f \n");
        for (int viTriDoiTuong : viTri) {
            ghi(pdf, String.format(java.util.Locale.ROOT, "%010d 00000 n \n", viTriDoiTuong));
        }
        ghi(pdf, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        Path dich = tep.toAbsolutePath();
        Path tam = Files.createTempFile(dich.getParent(), "phieu-", ".tmp");
        try {
            Files.write(tam, pdf.toByteArray());
            Files.move(tam, dich, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tam);
        }
    }

    /**
     * Ghi một đối tượng PDF và lưu vị trí để lập bảng tham chiếu.
     * @param pdf PDF
     * @param viTri vị trí
     * @param so giá trị số
     * @param noiDung nội dung cần hiển thị hoặc lưu
     */
    private static void doiTuong(ByteArrayOutputStream pdf, List<Integer> viTri, int so, String noiDung) {
        viTri.add(pdf.size());
        ghi(pdf, so + " 0 obj\n" + noiDung + "\nendobj\n");
    }

    /**
     * Ghi một luồng dữ liệu nhị phân vào đối tượng PDF.
     * @param pdf PDF
     * @param viTri vị trí
     * @param so giá trị số
     * @param thuocTinh thuốc tính
     * @param duLieu nội dung cần đọc hoặc ghi
     */
    private static void luong(ByteArrayOutputStream pdf, List<Integer> viTri, int so, String thuocTinh, byte[] duLieu) {
        viTri.add(pdf.size());
        ghi(pdf, so + " 0 obj\n<< " + thuocTinh + " /Length " + duLieu.length + " >>\nstream\n");
        pdf.writeBytes(duLieu);
        ghi(pdf, "\nendstream\nendobj\n");
    }

    /**
     * Ghi phần cú pháp PDF vào bộ đệm đầu ra.
     * @param pdf PDF
     * @param chu chữ
     */
    private static void ghi(ByteArrayOutputStream pdf, String chu) {
        pdf.writeBytes(chu.getBytes(StandardCharsets.US_ASCII));
    }
}
