package bus;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import connectDB.ConnectDB;
import dao.BoDem_DAO;
import dao.DichVu_DAO;
import entity.DuToanDichVu;
import entity.DichVu;
import entity.TrangThaiDichVu;
import dao.GhiNhanKham_DAO;
import dao.KeHoachDieuTri_DAO;
import dao.PhieuKham_DAO;
import entity.GhiNhanKham;
import entity.KeHoachDieuTri;
import entity.PhieuKham;
import entity.ChucVu;
import entity.SessionContext;
import entity.TrangThaiPhieuKham;
import entity.KeHoachDieuTri.HangMuc;
import util.MaThongBao;
import util.QuyenUtil;
import util.ValidateUtil;

/** Kế hoạch độc lập với trạng thái hoàn tất/thanh toán của từng phiếu. */
public class KeHoachDieuTri_BUS {
    /**
     * @param s phiên đăng nhập của nhân viên
     * @param benhNhan bệnh nhân
     * @return danh sách kế hoạch điều trị
     */
    public static List<KeHoachDieuTri> danhSach(SessionContext s, String benhNhan) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        KhamBenh_BUS.kiemTraBenhNhan(s,benhNhan);
        return KeHoachDieuTri_DAO.layTheoBenhNhan(benhNhan);
    }

    /**
     * Nạp hạng mục và chi tiết kế hoạch điều trị được chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param benhNhan bệnh nhân
     * @param ma mã định danh cần xử lý
     * @return kế hoạch điều trị
     */
    public static KeHoachDieuTri chiTiet(SessionContext s, String benhNhan, String ma) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        KeHoachDieuTri k = danhSach(s, benhNhan).stream().filter(x -> x.getMaKeHoach().equals(ma)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(MaThongBao.BS05));
        k.setDsHangMuc(KeHoachDieuTri_DAO.layHangMuc(ma));
        k.setDsThucHien(GhiNhanKham_DAO.layTheoKeHoach(ma));
        return k;
    }

    /**
     * Kiểm tra kế hoạch điều trị.
     * @param k kế hoạch điều trị
     */
    public static void kiemTra(KeHoachDieuTri k) {
        if (k == null || k.getBenhNhan() == null || k.getBacSi() == null || k.getTrangThai() == null
                || k.getDongY() == null)
            throw new IllegalArgumentException(MaThongBao.BS05);
        k.setTenKeHoach(chuanHoa(k.getTenKeHoach()));
        k.setChanDoan(chuanHoa(k.getChanDoan()));
        k.setMucTieu(chuanHoa(k.getMucTieu()));
        k.setTuVan(chuanHoa(k.getTuVan()));
        k.setLyDoThayDoi(chuanHoa(k.getLyDoThayDoi()));
        k.setGhiChu(chuanHoa(k.getGhiChu()));
        ValidateUtil.khongRong(k.getTenKeHoach(), MaThongBao.BS11);
        KhamBenh_BUS.gioiHan(k.getTenKeHoach(), 200);
        KhamBenh_BUS.gioiHan(k.getChanDoan(), 1000);
        KhamBenh_BUS.gioiHan(k.getMucTieu(), 1000);
        KhamBenh_BUS.gioiHan(k.getTuVan(), 2000);
        KhamBenh_BUS.gioiHan(k.getLyDoThayDoi(), 1000);
        KhamBenh_BUS.gioiHan(k.getGhiChu(), 1000);
        if (k.getSoBuoiDuKien() != null && k.getSoBuoiDuKien() < 1)
            throw new IllegalArgumentException(MaThongBao.VL12);
        if (k.getDsHangMuc().isEmpty())
            throw new IllegalArgumentException(MaThongBao.BS11);
        Set<String> seen = new HashSet<>();
        for (HangMuc h : k.getDsHangMuc()) {
            kiemTraHangMuc(h);
            if (h.getMaHangMuc() != null && !seen.add(h.getMaHangMuc()))
                throw new IllegalArgumentException(MaThongBao.BS06);
        }
    }

    /**
     * Bỏ kế hoạch điều trị khi thỏa các điều kiện nghiệp vụ.
     * @param s phiên đăng nhập của nhân viên
     * @param maPhieu mã phiếu khám
     * @param maKeHoach mã kế hoạch
     * @param phienBan phiên bản dữ liệu
     */
    public static void boKeHoach(SessionContext s, String maPhieu, String maKeHoach, int phienBan) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        Connection con = ConnectDB.getInstance().getConnection();
        synchronized (con) {
            boolean batDau = false;
            try {
                if (!con.getAutoCommit())
                    throw new IllegalStateException(MaThongBao.TB09);
                con.setAutoCommit(false);
                batDau = true;
                PhieuKham_DAO.khoaPhieu(con, maPhieu);
                PhieuKham pk = KhamBenh_BUS.layPhieuCuaToi(s, maPhieu);
                if (pk.getTrangThai() != TrangThaiPhieuKham.DANG_KHAM)
                    throw new IllegalArgumentException(MaThongBao.TB10);
                KeHoachDieuTri_DAO.khoa(con, maKeHoach);
                KeHoachDieuTri k = chiTiet(s, pk.getMaBenhNhan(), maKeHoach);
                if (!s.getMaNhanVien().equals(k.getBacSi().getMaNhanVien()))
                    throw new SecurityException(MaThongBao.TB08);
                // So sánh phiên bản đã xem trước khi cập nhật kế hoạch.
                if (k.getPhienBan() != phienBan)
                    throw new IllegalArgumentException(MaThongBao.BS01);
                if (KeHoachDieuTri_DAO.coLienKetKham(con, maKeHoach))
                    throw new IllegalArgumentException(MaThongBao.BS33);
                if (KeHoachDieuTri_DAO.xoa(con, maKeHoach, phienBan) != 1)
                    throw new IllegalArgumentException(MaThongBao.BS01);
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                if (batDau)
                    try { con.rollback(); } catch (SQLException e) { ex.addSuppressed(e); }
                throw ex instanceof RuntimeException re ? re : new RuntimeException(MaThongBao.TB09, ex);
            } finally {
                if (batDau)
                    try { con.setAutoCommit(true); }
                    catch (SQLException ex) { throw new RuntimeException(MaThongBao.TB09, ex); }
            }
        }
    }

    /**
     * Hạng mục là công việc dự kiến, không yêu cầu nhập lại nội dung khám.
     * @param h hạng mục
     */
    public static void kiemTraHangMuc(HangMuc h) {
        if (h == null || h.getPhamVi() == null || h.getTrangThai() == null || h.getThuTu() < 1)
            throw new IllegalArgumentException(MaThongBao.BS11);
        h.setNoiDung(chuanHoa(h.getNoiDung()));
        h.setGhiChu(chuanHoa(h.getGhiChu()));
        h.setViTriKhac(chuanHoa(h.getViTriKhac()));
        h.setSoRang(chuanHoa(h.getSoRang()));
        ValidateUtil.khongRong(h.getNoiDung(), MaThongBao.BS30);
        List<String> rang = h.getSoRang() == null || h.getSoRang().isBlank()
                ? List.of()
                : Arrays.asList(h.getSoRang().split(",", -1));
        if (h.getPhamVi() == GhiNhanKham.PhamVi.THEO_RANG
                ? rang.isEmpty() || rang.stream().anyMatch(r -> !KhamBenh_BUS.laRangHopLe(r))
                : !rang.isEmpty())
            throw new IllegalArgumentException(MaThongBao.BS02);
        KhamBenh_BUS.gioiHan(h.getNoiDung(), 2000);
        KhamBenh_BUS.gioiHan(h.getViTriKhac(), 300);
        KhamBenh_BUS.gioiHan(h.getGhiChu(), 1000);
        Set<String> dichVu = new HashSet<>();
        for (DuToanDichVu d : h.getDsDichVu()) {
            ValidateUtil.khongRong(d.getMaDichVu(), MaThongBao.VL11);
            if (!dichVu.add(d.getMaDichVu()))
                throw new IllegalArgumentException(MaThongBao.BS06);
            if (d.getSoLuong() < 1 || d.getSoLuong() > 9999)
                throw new IllegalArgumentException(MaThongBao.VL12);
            if (d.getDonGia() == null || d.getDonGia().signum() < 0
                    || d.getDonGia().scale() > 2 || d.getThanhTien().precision() - d.getThanhTien().scale() > 16)
                throw new IllegalArgumentException(MaThongBao.VL06);
        }
    }

    /**
     * Lưu kế hoạch điều trị.
     * @param s phiên đăng nhập của nhân viên
     * @param maPhieu mã phiếu khám
     * @param k kế hoạch điều trị
     */
    public static void luu(SessionContext s, String maPhieu, KeHoachDieuTri k) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        kiemTra(k);
        Connection con = ConnectDB.getInstance().getConnection();
        if (!KeHoachDieuTri_DAO.coBangDuToan(con))
            throw new IllegalStateException(MaThongBao.BS31);
        synchronized (con) {
            boolean batDau = false;
            Map<HangMuc, String> maMoi = new IdentityHashMap<>();
            try {
                if (!con.getAutoCommit())
                    throw new IllegalStateException(MaThongBao.TB09);
                con.setAutoCommit(false);
                batDau = true;
                PhieuKham_DAO.khoaPhieu(con, maPhieu);
                PhieuKham pk = KhamBenh_BUS.layPhieuCuaToi(s, maPhieu);
                if (pk.getTrangThai() != TrangThaiPhieuKham.DANG_KHAM)
                    throw new IllegalArgumentException(MaThongBao.TB10);
                if (!pk.getMaBenhNhan().equals(k.getBenhNhan().getMaBenhNhan())
                        || !s.getMaNhanVien().equals(k.getBacSi().getMaNhanVien()))
                    throw new SecurityException(MaThongBao.TB08);
                boolean moi = k.getMaKeHoach() == null;
                String id = moi ? BoDem_DAO.layMaMoi(con, "KH", LocalDate.now()) : k.getMaKeHoach();
                Map<String, HangMuc> cu = new HashMap<>();
                List<GhiNhanKham> daLam = List.of();
                if (!moi) {
                    KeHoachDieuTri_DAO.khoa(con, id);
                    KeHoachDieuTri old = chiTiet(s, pk.getMaBenhNhan(), id);
                    if (!s.getMaNhanVien().equals(old.getBacSi().getMaNhanVien()))
                        throw new SecurityException(MaThongBao.TB08);
                    if (old.getPhienBan() != k.getPhienBan())
                        throw new IllegalArgumentException(MaThongBao.BS01);
                    ValidateUtil.khongRong(k.getLyDoThayDoi(), MaThongBao.BS08);
                    for (HangMuc h : old.getDsHangMuc())
                        cu.put(h.getMaHangMuc(), h);
                    daLam = old.getDsThucHien();
                    KeHoachDieuTri_DAO.ghiNhatKy(con, id, maPhieu, s.getMaNhanVien(), "TRUOC_SUA",
                            k.getLyDoThayDoi());
                }
                for (HangMuc h : k.getDsHangMuc()) {
                    HangMuc old = h.getMaHangMuc() == null ? null : cu.remove(h.getMaHangMuc());
                    if (h.getMaHangMuc() != null && old == null)
                        throw new IllegalArgumentException(MaThongBao.BS05);
                    for (DuToanDichVu d : h.getDsDichVu()) {
                        DuToanDichVu truoc = old == null ? null
                                : old.getDsDichVu().stream()
                                        .filter(x -> x.getMaDichVu().equals(d.getMaDichVu())).findFirst()
                                        .orElse(null);
                        DichVu danhMuc = DichVu_DAO.layDichVuTheoMa(d.getMaDichVu());
                        if (danhMuc == null)
                            throw new IllegalArgumentException(MaThongBao.VL11);
                        if (truoc == null && danhMuc.getTrangThai() != TrangThaiDichVu.DANG_PHUC_VU)
                            throw new IllegalArgumentException(MaThongBao.TB15);
                        d.setDichVu(danhMuc);
                        d.setDonGia(truoc == null ? danhMuc.getDonGiaNiemYet() : truoc.getDonGia());
                        d.setDonViTinh(truoc == null ? danhMuc.getDonViTinh() : truoc.getDonViTinh());
                    }
                    kiemTraHangMuc(h);
                    if (h.getTrangThai() == KeHoachDieuTri.TrangThai.HOAN_THANH && daLam.stream()
                            .noneMatch(g -> g.getHangMuc() != null
                                    && Objects.equals(g.getHangMuc().getMaHangMuc(), h.getMaHangMuc())
                                    && (g.getTrangThai() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                                            || g.getTrangThai() == GhiNhanKham.TrangThai.CO_KET_QUA)))
                        throw new IllegalArgumentException(MaThongBao.BS12);
                }
                if (!cu.isEmpty())
                    throw new IllegalArgumentException(MaThongBao.BS13);
                if (k.getTrangThai() == KeHoachDieuTri.TrangThai.HOAN_THANH && (k.getDsHangMuc().stream()
                        .noneMatch(h -> h.getTrangThai() == KeHoachDieuTri.TrangThai.HOAN_THANH)
                        || k.getDsHangMuc().stream()
                                .anyMatch(h -> h.getTrangThai() != KeHoachDieuTri.TrangThai.HOAN_THANH
                                        && h.getTrangThai() != KeHoachDieuTri.TrangThai.HUY)))
                    throw new IllegalArgumentException(MaThongBao.BS12);
                KeHoachDieuTri_DAO.luu(con, k, id, moi);
                for (HangMuc h : k.getDsHangMuc()) {
                    boolean hmMoi = h.getMaHangMuc() == null;
                    String hm = hmMoi ? BoDem_DAO.layMaMoi(con, "HM", LocalDate.now()) : h.getMaHangMuc();
                    KeHoachDieuTri_DAO.luuHangMuc(con, h, hm, id, hmMoi);
                    KeHoachDieuTri_DAO.luuDuToan(con, h, hm);
                    maMoi.put(h, hm);
                }
                KeHoachDieuTri_DAO.ghiNhatKy(con, id, maPhieu, s.getMaNhanVien(), "SAU_LUU", k.getLyDoThayDoi());
                con.commit();
                k.setMaKeHoach(id);
                k.setPhienBan(moi ? 0 : k.getPhienBan() + 1);
                maMoi.forEach((h, hm) -> {
                    h.setMaHangMuc(hm);
                    h.setKeHoach(k);
                });
            } catch (SQLException | RuntimeException ex) {
                if (batDau)
                    try {
                        con.rollback();
                    } catch (SQLException e) {
                        ex.addSuppressed(e);
                    }
                throw ex instanceof RuntimeException re ? re : new RuntimeException(MaThongBao.TB09, ex);
            } finally {
                if (batDau)
                    try {
                        con.setAutoCommit(true);
                    } catch (SQLException ex) {
                        throw new RuntimeException(MaThongBao.TB09, ex);
                    }
            }
        }
    }

    /**
     * Kiểm tra liên kết trong transaction của lần khám; không tự thay trạng thái kế hoạch.
     * @param s phiên đăng nhập của nhân viên
     * @param con kết nối JDBC đang dùng
     * @param pk phiếu khám
     * @param h hạng mục
     */
    public static void kiemTraLienKet(SessionContext s, Connection con, PhieuKham pk, HangMuc h)
            throws SQLException {
        if (h == null)
            return;
        String maKH = KeHoachDieuTri_DAO.layMaKeHoachTheoHangMuc(h.getMaHangMuc());
        if (maKH == null)
            throw new IllegalArgumentException(MaThongBao.BS05);
        KeHoachDieuTri_DAO.khoa(con, maKH);
        KeHoachDieuTri k = chiTiet(s, pk.getMaBenhNhan(), maKH);
        if (!s.getMaNhanVien().equals(k.getBacSi().getMaNhanVien()))
            throw new SecurityException(MaThongBao.TB08);
    }

    /**
     * Kiểm tra thực hiện.
     * @param s phiên đăng nhập của nhân viên
     * @param con kết nối JDBC đang dùng
     * @param pk phiếu khám
     * @param g ghi nhận khám
     * @param lienKetMoi liên kết mới
     */
    public static void kiemTraThucHien(SessionContext s, Connection con, PhieuKham pk, GhiNhanKham g,
            boolean lienKetMoi) throws SQLException {
        if (g.getHangMuc() == null)
            return;
        String id = KeHoachDieuTri_DAO.layMaKeHoachTheoHangMuc(g.getHangMuc().getMaHangMuc());
        if (id == null)
            throw new IllegalArgumentException(MaThongBao.BS05);
        KeHoachDieuTri_DAO.khoa(con, id);
        KeHoachDieuTri k = chiTiet(s, pk.getMaBenhNhan(), id);
        HangMuc h = k.getDsHangMuc().stream().filter(x -> x.getMaHangMuc().equals(g.getHangMuc().getMaHangMuc()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException(MaThongBao.BS05));
        boolean thucHien = g.getTrangThai() == GhiNhanKham.TrangThai.DANG_THUC_HIEN
                || g.getTrangThai() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                || g.getTrangThai() == GhiNhanKham.TrangThai.CO_KET_QUA;
        if ((lienKetMoi || thucHien) && (dong(k.getTrangThai()) || dong(h.getTrangThai())))
            throw new IllegalArgumentException(MaThongBao.BS24);
        if (thucHien && k.getDongY() != KeHoachDieuTri.DongY.DONG_Y)
            throw new IllegalArgumentException(MaThongBao.BS25);
    }

    /**
     * Chỉ đưa hạng mục còn mở của bác sĩ đang khám vào bộ chọn trong dòng khám.
     * @param s phiên đăng nhập của nhân viên
     * @param maPhieu mã phiếu khám
     * @return danh sách hạng mục
     */
    public static List<HangMuc> hangMucCoTheGhiNhan(SessionContext s, String maPhieu) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        PhieuKham pk = KhamBenh_BUS.layPhieuCuaToi(s, maPhieu);
        if (pk.getTrangThai() != TrangThaiPhieuKham.DANG_KHAM)
            return List.of();
        return danhSach(s, pk.getMaBenhNhan()).stream()
                .filter(k -> s.getMaNhanVien().equals(k.getBacSi().getMaNhanVien()) && !dong(k.getTrangThai()))
                .flatMap(k -> chiTiet(s, pk.getMaBenhNhan(), k.getMaKeHoach()).getDsHangMuc().stream())
                .filter(h -> !dong(h.getTrangThai())).toList();
    }

    /**
     * Kiểm tra trạng thái hủy, tạm hoãn hoặc hoàn thành của kế hoạch.
     * @param t trạng thái
     * @return true nếu kế hoạch đã hủy, tạm hoãn hoặc hoàn thành
     */
    private static boolean dong(KeHoachDieuTri.TrangThai t) {
        return t == KeHoachDieuTri.TrangThai.HUY || t == KeHoachDieuTri.TrangThai.TAM_HOAN
                || t == KeHoachDieuTri.TrangThai.HOAN_THANH;
    }

    /**
     * Bỏ khoảng trắng thừa và dùng null cho trường không có nội dung.
     * @param s chuỗi cần xử lý
     * @return chuỗi sau khi chuẩn hóa
     */
    private static String chuanHoa(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private KeHoachDieuTri_BUS() {
    }
}
