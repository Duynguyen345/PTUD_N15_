package dao;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import entity.*;

/** Nạp cùng dữ liệu nguồn mà DATA/GenerateDemoSeed.java dùng để sinh SQL. */
public final class BoDuLieuMau {
    /**
     * Dữ liệu tài khoản đọc từ bộ mẫu dùng trong kiểm thử.
     * @param maNhanVien mã nhân viên
     * @param trangThai trạng thái nghiệp vụ
     */
    public record TaiKhoanMau(String maNhanVien, TrangThaiTaiKhoan trangThai) {
    }

    /**
     * Một lượt khám trong bộ dữ liệu mẫu dùng cho báo cáo.
     * @param ma mã định danh cần xử lý
     * @param ngay ngày cần xử lý
     * @param trangThai trạng thái nghiệp vụ
     * @param maNhanVien mã nhân viên
     * @param danhSachMaDichVu danh sách mã dịch vụ
     */
    public record LuotKhamMau(String ma, LocalDate ngay, String trangThai, String maNhanVien,
            List<String> danhSachMaDichVu) {
        /**
         * Tạo lượt khám mẫu với bác sĩ phụ trách và các dịch vụ chỉ định.
         * @param ma mã định danh cần xử lý
         * @param ngay ngày cần xử lý
         * @param trangThai trạng thái nghiệp vụ
         * @param maNhanVien mã nhân viên
         * @param danhSachMaDichVu danh sách mã dịch vụ
         */
        public LuotKhamMau {
            danhSachMaDichVu = List.copyOf(danhSachMaDichVu);
        }
    }

    /** Danh sách nhân viên. */
    private final List<NhanVien> danhSachNhanVien = new ArrayList<>();
    /** Danh sách tài khoản. */
    private final List<TaiKhoanMau> danhSachTaiKhoan = new ArrayList<>();
    /** Danh sách dịch vụ. */
    private final List<DichVu> danhSachDichVu = new ArrayList<>();
    /** Danh sách hàng hóa. */
    private final List<HangHoa> danhSachHangHoa = new ArrayList<>();
    /** Danh sách lượt khám. */
    private final List<LuotKhamMau> danhSachLuotKham = new ArrayList<>();

    /**
     * Khởi tạo bộ dữ liệu mẫu.
     * @param homNay hôm nay
     */
    public BoDuLieuMau(LocalDate homNay) {
        InputStream luongVao = getClass().getResourceAsStream("/demo/dataset.tsv");
        if (luongVao == null)
            throw new IllegalStateException("Thiếu dữ liệu demo/dataset.tsv.");
        try (BufferedReader boDoc = new BufferedReader(
                new InputStreamReader(luongVao, StandardCharsets.UTF_8))) {
            String dongVanBan;
            while ((dongVanBan = boDoc.readLine()) != null) {
                if (dongVanBan.isBlank() || dongVanBan.startsWith("#"))
                    continue;
                String[] cacTruong = dongVanBan.split("\t", -1);
                switch (cacTruong[0]) {
                case "NV" -> danhSachNhanVien.add(new NhanVien(cacTruong[1], cacTruong[2], cacTruong[3],
                        LocalDate.parse(cacTruong[4]), Boolean.valueOf(cacTruong[5]), cacTruong[6],
                        ChucVu.valueOf(cacTruong[7]), Boolean.parseBoolean(cacTruong[8])));
                case "TK" -> danhSachTaiKhoan
                        .add(new TaiKhoanMau(cacTruong[1], TrangThaiTaiKhoan.valueOf(cacTruong[2])));
                case "DV" -> danhSachDichVu.add(new DichVu(cacTruong[1], cacTruong[2],
                        new BigDecimal(cacTruong[3]), TrangThaiDichVu.valueOf(cacTruong[4])));
                case "HH" -> danhSachHangHoa.add(new HangHoa(cacTruong[1], cacTruong[2], cacTruong[3],
                        Integer.parseInt(cacTruong[4]), Integer.parseInt(cacTruong[5])));
                case "PK" -> danhSachLuotKham
                        .add(new LuotKhamMau(cacTruong[1], homNay.minusDays(Integer.parseInt(cacTruong[2])),
                                cacTruong[3], cacTruong[4], List.of(cacTruong[5].split(","))));
                default ->
                    throw new IllegalArgumentException("Loại dữ liệu demo không hợp lệ: " + cacTruong[0]);
                }
            }
        } catch (Exception loi) {
            throw new IllegalStateException("Không đọc được bộ dữ liệu demo.", loi);
        }
    }

    /** @return danh sách nhân viên */
    public List<NhanVien> danhSachNhanVien() {
        return List.copyOf(danhSachNhanVien);
    }

    /**
     * Lấy danh sách tài khoản.
     * @return danh sách tài khoản mẫu
     */
    public List<TaiKhoanMau> danhSachTaiKhoan() {
        return List.copyOf(danhSachTaiKhoan);
    }

    /** @return danh sách dịch vụ */
    public List<DichVu> danhSachDichVu() {
        return List.copyOf(danhSachDichVu);
    }

    /** @return danh sách hàng hóa */
    public List<HangHoa> danhSachHangHoa() {
        return List.copyOf(danhSachHangHoa);
    }

    /**
     * Lấy danh sách lượt khám.
     * @return danh sách lượt khám mẫu
     */
    public List<LuotKhamMau> danhSachLuotKham() {
        return List.copyOf(danhSachLuotKham);
    }
}
