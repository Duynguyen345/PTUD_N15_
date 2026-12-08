package bus;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import dao.BaoCaoDAO;
import entity.DuLieuBaoCao;

/** Tổng hợp số liệu theo khoảng ngày và xuất báo cáo CSV. */
public final class BaoCaoBUS {
    /** Kho dữ liệu báo cáo. */
    private final BaoCaoDAO baoCaoDAO;
    /** Đối tượng quản lý phiên và kiểm tra quyền truy cập. */
    private final QuanLyPhienDangNhap quanLyPhien;

    /**
     * Gắn các thành phần cần cho nghiệp vụ báo cáo.
     * @param baoCaoDAO kho dữ liệu báo cáo
     * @param quanLyPhien bộ quản lý phiên và quyền của nhân viên
     */
    public BaoCaoBUS(BaoCaoDAO baoCaoDAO, QuanLyPhienDangNhap quanLyPhien) {
        this.baoCaoDAO = baoCaoDAO;
        this.quanLyPhien = quanLyPhien;
    }

    /**
     * Lấy báo cáo.
     * @param tuNgay ngày đầu của khoảng tra cứu
     * @param denNgay ngày cuối của khoảng tra cứu
     * @return dữ liệu báo cáo
     */
    public DuLieuBaoCao layBaoCao(LocalDate tuNgay, LocalDate denNgay) {
        quanLyPhien.kiemTraQuyenQuanLy();
        if (tuNgay == null || denNgay == null || tuNgay.isAfter(denNgay))
            throw new IllegalArgumentException("Từ ngày phải nhỏ hơn hoặc bằng đến ngày.");
        return baoCaoDAO.lapBaoCao(tuNgay, denNgay);
    }

    /**
     * Ghi các dòng thống kê vào tệp CSV.
     * @param duLieuBaoCao số liệu đã tổng hợp trong kỳ
     * @param tep tệp
     */
    public void xuatCSV(DuLieuBaoCao duLieuBaoCao, Path tep) throws IOException {
        quanLyPhien.kiemTraQuyenQuanLy();
        if (duLieuBaoCao == null)
            throw new IllegalArgumentException("Bấm Xem báo cáo trước khi xuất CSV.");
        Path tepDich = tep.toAbsolutePath();
        Path tepTam = Files.createTempFile(tepDich.getParent(), "baocao-", ".tmp");
        try {
            try (BufferedWriter boGhi = Files.newBufferedWriter(tepTam, StandardCharsets.UTF_8)) {
                boGhi.write('\ufeff');
                boGhi.write("Tu ngay;Den ngay\r\n" + ngay(duLieuBaoCao.tuNgay()) + ";"
                        + ngay(duLieuBaoCao.denNgay()) + "\r\n\r\nNgay;So luot kham\r\n");
                for (var dong : duLieuBaoCao.danhSachLuotKham())
                    boGhi.write(ngay(LocalDate.parse(dong.nhan())) + ";" + dong.soLuong() + "\r\n");
                boGhi.write("\r\nDich vu;So lan chi dinh\r\n");
                for (var dong : duLieuBaoCao.danhSachDichVu())
                    boGhi.write(dinhDangO(dong.nhan()) + ";" + dong.soLuong() + "\r\n");
            }
            try {
                Files.move(tepTam, tepDich, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException loi) {
                Files.move(tepTam, tepDich, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tepTam);
        }
    }

    /**
     * Định dạng ngày để ghi vào báo cáo.
     * @param ngay ngày cần xử lý
     * @return ngày theo định dạng hiển thị
     */
    private String ngay(LocalDate ngay) {
        return ngay.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    /**
     * Bao ô CSV và xử lý ký tự cần thoát trước khi ghi tệp.
     * @param vanBan chuỗi văn bản đầu vào
     * @return nội dung ô đã chuẩn bị để ghi vào tệp CSV
     */
    private String dinhDangO(String vanBan) {
        String giaTri = vanBan;
        if (!giaTri.stripLeading().isEmpty() && "=+-@".indexOf(giaTri.stripLeading().charAt(0)) >= 0)
            giaTri = "'" + giaTri;
        return "\"" + giaTri.replace("\"", "\"\"") + "\"";
    }
}
