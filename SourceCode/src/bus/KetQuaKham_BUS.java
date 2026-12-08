package bus;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import entity.GhiNhanKham;
import entity.KetQuaKham;
import entity.NhanVien;
import entity.PhieuKham;
import entity.ChucVu;
import entity.SessionContext;
import entity.TrangThaiPhieuKham;
import dao.BoDem_DAO;
import dao.GhiNhanKham_DAO;
import dao.KetQuaKham_DAO;
import dao.PhieuKham_DAO;
import connectDB.ConnectDB;
import util.MaThongBao;
import util.QuyenUtil;
import util.ValidateUtil;

/** Gắn nhận xét và tệp kết quả vào ghi nhận khám. */
public class KetQuaKham_BUS {
    /**
     * @param s phiên đăng nhập của nhân viên
     * @param phieu mã phiếu khám
     * @return danh sách kết quả khám
     */
    public static List<KetQuaKham> danhSach(SessionContext s, String phieu) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        KhamBenh_BUS.kiemTraLichSu(s,phieu);
        return KetQuaKham_DAO.layTheoPhieu(phieu);
    }

    /**
     * Đọc nội dung tệp kết quả khám đã lưu.
     * @param s phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @param phieu mã phiếu khám
     * @return các byte của tệp kết quả khám
     */
    public static byte[] docTep(SessionContext s, String ma, String phieu) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        KhamBenh_BUS.kiemTraLichSu(s,phieu);
        return KetQuaKham_DAO.docTep(ma, phieu);
    }

    /**
     * Nhận dạng định dạng ảnh hoặc PDF từ nội dung tệp và kiểm tra giới hạn dung lượng.
     * @param tep tệp
     * @return kiểu MIME của tệp hợp lệ hoặc null nếu không có tệp
     */
    public static String loaiTep(byte[] tep) {
        if (tep == null)
            return null;
        if (tep.length < 4 || tep.length > 10485760)
            throw new IllegalArgumentException(MaThongBao.BS20);
        if (tep.length >= 8 && tep[0] == (byte) 137 && tep[1] == 80 && tep[2] == 78 && tep[3] == 71 && tep[4] == 13
                && tep[5] == 10 && tep[6] == 26 && tep[7] == 10)
            return "image/png";
        if (tep[0] == (byte) 255 && tep[1] == (byte) 216 && tep[2] == (byte) 255)
            return "image/jpeg";
        if (tep[0] == '%' && tep[1] == 'P' && tep[2] == 'D' && tep[3] == 'F')
            return "application/pdf";
        throw new IllegalArgumentException(MaThongBao.BS20);
    }

    /**
     * Thêm kết quả khám.
     * @param s phiên đăng nhập của nhân viên
     * @param k kết quả khám
     * @param tep tệp
     * @return mã kết quả khám được lưu
     */
    public static String them(SessionContext s, KetQuaKham k, byte[] tep) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        if (k == null || k.getGhiNhan() == null || k.getGhiNhan().getPhieuKham() == null
                || k.getGhiNhan().getMaGhiNhan() == null)
            throw new IllegalArgumentException(MaThongBao.BS21);
        ValidateUtil.khongRong(k.getNhanXet(), MaThongBao.BS04);
        KhamBenh_BUS.gioiHan(k.getNhanXet(), 2000);
        KhamBenh_BUS.gioiHan(k.getLyDoBoSung(), 1000);
        if (k.getNgayThucHien() == null || k.getNgayThucHien().isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException(MaThongBao.BS14);
        k.setLoaiTep(loaiTep(tep));
        if (tep != null) {
            ValidateUtil.khongRong(k.getTenTep(), MaThongBao.BS20);
            KhamBenh_BUS.gioiHan(k.getTenTep(), 200);
        } else
            k.setTenTep(null);
        String bam;
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            d.update((k.getNgayThucHien() + "\n" + k.getNhanXet()).getBytes(StandardCharsets.UTF_8));
            if (tep != null)
                d.update(tep);
            bam = HexFormat.of().formatHex(d.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
        Connection con = ConnectDB.getInstance().getConnection();
        String maPhieu = k.getGhiNhan().getPhieuKham().getMaPhieuKham();
        synchronized (con) {
            boolean batDau = false;
            try {
                if (!con.getAutoCommit())
                    throw new IllegalStateException(MaThongBao.TB09);
                con.setAutoCommit(false);
                batDau = true;
                PhieuKham_DAO.khoaPhieu(con, maPhieu);
                PhieuKham pk = KhamBenh_BUS.layPhieuCuaToi(s, maPhieu);
                if (pk.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM)
                    throw new IllegalArgumentException(MaThongBao.TB10);
                if (pk.getTrangThai() == TrangThaiPhieuKham.HOAN_TAT || pk.getTrangThai() == TrangThaiPhieuKham.DA_THU_DU)
                    ValidateUtil.khongRong(k.getLyDoBoSung(), MaThongBao.BS08);
                GhiNhanKham g = GhiNhanKham_DAO.layTheoPhieu(maPhieu).stream()
                        .filter(x -> x.getMaGhiNhan().equals(k.getGhiNhan().getMaGhiNhan())).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException(MaThongBao.BS05));
                String cu = KetQuaKham_DAO.daCo(con, g.getMaGhiNhan(), bam);
                if (cu != null) {
                    con.commit();
                    return cu;
                }
                GhiNhanKham_DAO.ghiNhatKy(con, maPhieu, s.getMaNhanVien(), "TRUOC_KET_QUA", k.getLyDoBoSung(), null);
                String id = BoDem_DAO.layMaMoi(con, "KQ", LocalDate.now());
                k.setNguoiGhi(new NhanVien(s.getMaNhanVien()));
                KetQuaKham_DAO.them(con, k, id, bam, tep);
                if (pk.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM) {
                    g.setKetQua(k.getNhanXet());
                    g.setNgayThucHien(k.getNgayThucHien());
                    g.setTrangThai(GhiNhanKham.TrangThai.CO_KET_QUA);
                    KeHoachDieuTri_BUS.kiemTraThucHien(s, con, pk, g, false);
                    GhiNhanKham_DAO.luu(con, g.getMaGhiNhan(), maPhieu, s.getMaNhanVien(), g, false);
                    if (PhieuKham_DAO.luuChuyenMon(con, pk, s.getMaNhanVien(), false) != 1)
                        throw new IllegalArgumentException(MaThongBao.BS01);
                }
                GhiNhanKham_DAO.ghiNhatKy(con, maPhieu, s.getMaNhanVien(), "KET_QUA", k.getLyDoBoSung(),
                        id + ": " + k.getNhanXet());
                con.commit();
                k.setMaKetQua(id);
                return id;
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

    /** Dùng lớp qua các thành viên tĩnh. */
    private KetQuaKham_BUS() {
    }
}
