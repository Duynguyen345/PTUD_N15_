package util;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Ghi bảng kê ca thu ngân thành tệp Excel có cột ngày, số tiền và dòng tổng. */
public final class BangKeCaExcel {
    /** Không gian tên XML của bảng tính Excel. */
    private static final String NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    /** Khai báo XML cho các tệp thành phần của bảng tính. */
    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>";

    /** Dùng lớp qua các thành viên tĩnh. */
    private BangKeCaExcel() { }

    /**
     * Xuất bảng kê ca thu ngân ra tệp Excel.
     * @param tep đường dẫn tệp Excel đích
     * @param ca dòng thông tin ca thu ngân
     * @param dotThu các lần thu tiền của ca
     */
    public static void luu(Path tep, List<String> ca, List<List<String>> dotThu) throws IOException {
        if (ca == null || ca.isEmpty()) throw new IllegalArgumentException(MaThongBao.LT04);
        // Hoàn thiện tệp tạm trước khi thay đích; lỗi ghi không làm hỏng bảng kê đã có.
        Path dich = tep.toAbsolutePath();
        Path tam = Files.createTempFile(dich.getParent(), "bang-ke-", ".tmp");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(tam), StandardCharsets.UTF_8)) {
                ghi(zip, "[Content_Types].xml", """
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                      <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                      <Default Extension="xml" ContentType="application/xml"/>
                      <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                      <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                      <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                    </Types>""");
                ghi(zip, "_rels/.rels", """
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    </Relationships>""");
                ghi(zip, "xl/workbook.xml", "<workbook xmlns=\"" + NS
                        + "\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                        + "<sheets><sheet name=\"Bảng kê ca\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                        + "<calcPr calcId=\"191029\" fullCalcOnLoad=\"1\"/></workbook>");
                ghi(zip, "xl/_rels/workbook.xml.rels", """
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                      <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
                    </Relationships>""");
                ghi(zip, "xl/styles.xml", kieuO());
                ghi(zip, "xl/worksheets/sheet1.xml", trangTinh(ca, dotThu));
            }
            Files.move(tam, dich, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tam);
        }
    }

    /**
     * Tạo nội dung trang tính từ dữ liệu ca và các lần thu tiền.
     * @param ca dòng thông tin ca thu ngân
     * @param ds danh sách danh sách văn bản
     * @return nội dung XML của trang tính bảng kê
     */
    private static String trangTinh(List<String> ca, List<List<String>> ds) {
        StringBuilder s = new StringBuilder("<worksheet xmlns=\"" + NS + "\">");
        s.append("<sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>")
                .append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"8\" topLeftCell=\"A9\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>")
                .append("<sheetFormatPr defaultRowHeight=\"22\"/><cols>")
                .append("<col min=\"1\" max=\"1\" width=\"7\" customWidth=\"1\"/>")
                .append("<col min=\"2\" max=\"3\" width=\"23\" customWidth=\"1\"/>")
                .append("<col min=\"4\" max=\"4\" width=\"30\" customWidth=\"1\"/>")
                .append("<col min=\"5\" max=\"6\" width=\"24\" customWidth=\"1\"/>")
                .append("<col min=\"7\" max=\"9\" width=\"22\" customWidth=\"1\"/></cols><sheetData>");
        s.append("<row r=\"1\" ht=\"32\" customHeight=\"1\">").append(chu("A1", "BẢNG KÊ THU TRONG CA", 1)).append("</row>");
        s.append(hangChu(2, "Mã ca", ca.get(0)));
        s.append(hangChu(3, "Thu ngân mở ca", ca.get(1)+" · "+ca.get(9)));
        s.append("<row r=\"4\">").append(chu("A4", "Mở lúc", 0)).append(ngay("C4", thoiDiem(ca.get(2)))).append("</row>");
        s.append("<row r=\"5\">").append(chu("A5", "Chốt lúc", 0))
                .append(ca.get(3).isBlank() ? chu("C5", "Chưa chốt", 0) : ngay("C5", thoiDiem(ca.get(3)))).append("</row>");
        s.append(hangChu(6, "Trạng thái", ca.get(3).isBlank() ? "Đang mở" : "Đã chốt"));
        String[] cot = {"STT", "Mã hóa đơn", "Thời gian thu", "Bệnh nhân", "Người thu", "Hình thức", "Tiền mặt (VND)", "Chuyển khoản (VND)", "Thực thu (VND)"};
        s.append("<row r=\"8\">");
        for (int i = 0; i < cot.length; i++) s.append(chu("" + (char) ('A' + i) + 8, cot[i], 2));
        s.append("</row>");
        int dong = 9;
        BigDecimal mat=BigDecimal.ZERO, ck=BigDecimal.ZERO, thucThu=BigDecimal.ZERO;
        for (var dot : ds) {
            BigDecimal tien=new BigDecimal(dot.get(4));
            BigDecimal tienMat="Tiền mặt".equals(dot.get(3))?tien:BigDecimal.ZERO;
            BigDecimal chuyenKhoan="Chuyển khoản".equals(dot.get(3))?tien:BigDecimal.ZERO;
            mat=mat.add(tienMat); ck=ck.add(chuyenKhoan); thucThu=thucThu.add(tien);
            s.append("<row r=\"").append(dong).append("\">")
                    .append(so("A" + dong, BigDecimal.valueOf(dong - 8), 0))
                    .append(chu("B" + dong, dot.get(0), 0))
                    .append(ngay("C" + dong, thoiDiem(dot.get(1))))
                    .append(chu("D" + dong, dot.get(2), 0))
                    .append(chu("E" + dong, dot.get(5), 0))
                    .append(chu("F" + dong, dot.get(3), 0))
                    .append(so("G" + dong, tienMat, 3))
                    .append(so("H" + dong, chuyenKhoan, 3))
                    .append(so("I" + dong, tien, 3)).append("</row>");
            dong++;
        }
        int tong = dong + 1;
        s.append("<row r=\"").append(tong).append("\">").append(chu("A" + tong, "TỔNG CỘNG", 1));
        s.append(tong("G", tong, dong - 1, mat)).append(tong("H", tong, dong - 1, ck))
                .append(tong("I", tong, dong - 1, thucThu)).append("</row>");
        s.append(hangChu(tong + 1, "Số đợt thu", Integer.toString(ds.size())));
        s.append("</sheetData><autoFilter ref=\"A8:I").append(Math.max(8, dong - 1)).append("\"/>")
                .append("<mergeCells count=\"1\"><mergeCell ref=\"A1:I1\"/></mergeCells>")
                .append("<pageMargins left=\"0.25\" right=\"0.25\" top=\"0.5\" bottom=\"0.5\" header=\"0.2\" footer=\"0.2\"/>")
                .append("<pageSetup paperSize=\"9\" orientation=\"landscape\" fitToWidth=\"1\" fitToHeight=\"0\"/></worksheet>");
        return s.toString();
    }

    /**
     * Phân tích chuỗi thời điểm từ bảng kê thành ngày giờ.
     * @param value giá trị cần xử lý
     * @return ngày giờ
     */
    private static LocalDateTime thoiDiem(String value) {
        return LocalDateTime.parse(value.replace(' ','T'));
    }

    /**
     * Tạo dòng có nhãn và giá trị văn bản trong bảng kê.
     * @param dong chỉ số dòng trong bảng kê
     * @param nhan nhãn hiển thị
     * @param giaTri giá trị của trường
     * @return nội dung XML của dòng nhãn và giá trị
     */
    private static String hangChu(int dong, String nhan, String giaTri) {
        return "<row r=\"" + dong + "\">" + chu("A" + dong, nhan, 0) + chu("C" + dong, giaTri, 0) + "</row>";
    }

    /**
     * Tạo ô tổng của cột tiền trên các dòng bảng kê.
     * @param cot cột đang xét
     * @param dong dòng chứa công thức tổng
     * @param cuoi số dòng cuối trong vùng cộng
     * @param giaTri giá trị của trường
     * @return tổng
     */
    private static String tong(String cot, int dong, int cuoi, BigDecimal giaTri) {
        return cuoi < 9 ? so(cot + dong, giaTri, 3) : "<c r=\"" + cot + dong
                + "\" s=\"3\"><f>SUM(" + cot + "9:" + cot + cuoi + ")</f><v>"
                + giaTri.toPlainString() + "</v></c>";
    }

    /**
     * Ghi ô văn bản và mã hóa các ký tự đặc biệt của XML.
     * @param o địa chỉ ô trong trang tính
     * @param giaTri giá trị của trường
     * @param kieu kiểu định dạng ô
     * @return nội dung XML của ô văn bản
     */
    private static String chu(String o, String giaTri, int kieu) {
        // inlineStr giữ cả chuỗi bắt đầu bằng =, +, - hoặc @ là dữ liệu, không thành công thức.
        return "<c r=\"" + o + "\" s=\"" + kieu + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">"
                + xml(giaTri) + "</t></is></c>";
    }

    /**
     * Ghi ô số vào trang tính theo kiểu định dạng được chọn.
     * @param o địa chỉ ô trong trang tính
     * @param giaTri giá trị của trường
     * @param kieu kiểu định dạng ô
     * @return số
     */
    private static String so(String o, BigDecimal giaTri, int kieu) {
        return "<c r=\"" + o + "\" s=\"" + kieu + "\"><v>" + giaTri.toPlainString() + "</v></c>";
    }

    /**
     * Chuyển thời điểm thành số ngày Excel để ô có thể định dạng theo ngày giờ.
     * @param o địa chỉ ô trong trang tính
     * @param ngay ngày được xét
     * @return nội dung XML của ô ngày giờ
     */
    private static String ngay(String o, LocalDateTime ngay) {
        if (ngay == null) return chu(o, "", 0);
        BigDecimal soNgay = BigDecimal.valueOf(ChronoUnit.DAYS.between(LocalDate.of(1899, 12, 30), ngay.toLocalDate()));
        BigDecimal gio = BigDecimal.valueOf(ngay.toLocalTime().toSecondOfDay())
                .divide(BigDecimal.valueOf(86400), 12, RoundingMode.HALF_UP);
        return so(o, soNgay.add(gio), 4);
    }

    /**
     * Chuyển nội dung thành văn bản hợp lệ để ghi vào XML.
     * @param giaTri giá trị của trường
     * @return nội dung văn bản đã mã hóa cho XML
     */
    private static String xml(String giaTri) {
        if (giaTri == null) return "";
        return giaTri.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "")
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Ghi một thành phần XML vào gói tệp Excel.
     * @param zip luồng ghi gói tệp Excel
     * @param ten tên hiển thị
     * @param noiDung nội dung cần hiển thị hoặc lưu
     */
    private static void ghi(ZipOutputStream zip, String ten, String noiDung) throws IOException {
        zip.putNextEntry(new ZipEntry(ten));
        zip.write((XML + noiDung).getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /**
     * Khai báo định dạng ô tiền, ngày và tiêu đề trong bảng kê Excel.
     * @return nội dung XML khai báo định dạng ô Excel
     */
    private static String kieuO() {
        return """
            <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <numFmts count="2"><numFmt numFmtId="164" formatCode="#,##0.00"/><numFmt numFmtId="165" formatCode="dd/mm/yyyy hh:mm:ss"/></numFmts>
              <fonts count="3"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="16"/><color rgb="FF154360"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font></fonts>
              <fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF154360"/><bgColor indexed="64"/></patternFill></fill></fills>
              <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
              <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
              <cellXfs count="5">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
                <xf numFmtId="0" fontId="2" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
                <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
                <xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
              </cellXfs>
              <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
            </styleSheet>""";
    }
}
