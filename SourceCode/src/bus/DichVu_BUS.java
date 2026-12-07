package bus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import connectDB.ConnectDB;
import dao.BoDem_DAO;
import dao.DichVu_DAO;
import entity.ChucVu;
import entity.DichVu;
import entity.SessionContext;
import entity.TrangThaiDichVu;
import util.MaThongBao;
import util.QuyenUtil;
import util.ValidateUtil;

public class DichVu_BUS {

    public static ArrayList<DichVu> danhSachDichVuDangPhucVu(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        ArrayList<DichVu> ds = new ArrayList<>();
        for (DichVu dv : DichVu_DAO.getAllDichVu()) {
            if (dv.getTrangThai() == TrangThaiDichVu.DANG_PHUC_VU) {
                ds.add(dv);
            }
        }
        return ds;
    }

    public static ArrayList<DichVu> danhSachDichVu(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return DichVu_DAO.getAllDichVu();
    }

    public static ArrayList<DichVu> timDanhMuc(SessionContext session, String tuKhoa) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return tuKhoa == null || tuKhoa.isBlank() ? new ArrayList<>() : DichVu_DAO.timDanhMuc(tuKhoa.trim());
    }

    public static java.util.List<String> danhSachNhom(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return DichVu_DAO.danhSachNhom();
    }

    public static ArrayList<DichVu> timKiemThongMinh(SessionContext session, String tuKhoa, String nhom,
                                                     DichVu.PhamViApDung phamVi, TrangThaiDichVu trangThai,
                                                     String giaTuRaw, String giaDenRaw) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        BigDecimal giaTu = parseGiaLoc(giaTuRaw, "Giá từ không hợp lệ.");
        BigDecimal giaDen = parseGiaLoc(giaDenRaw, "Giá đến không hợp lệ.");
        if (giaTu != null && giaDen != null && giaTu.compareTo(giaDen) > 0) {
            throw new IllegalArgumentException("Giá từ không được lớn hơn giá đến.");
        }
        boolean khongDieuKien = (tuKhoa == null || tuKhoa.isBlank())
                && (nhom == null || nhom.isBlank())
                && phamVi == null && trangThai == null
                && giaTu == null && giaDen == null;
        if (khongDieuKien) return new ArrayList<>();
        return DichVu_DAO.timKiemThongMinh(tuKhoa, nhom, phamVi, trangThai, giaTu, giaDen);
    }

    private static BigDecimal parseGiaLoc(String raw, String err) {
        if (raw == null || raw.isBlank()) return null;
        try {
            BigDecimal v = new BigDecimal(raw.trim().replace(",", "").replace(".", ""));
            if (v.signum() < 0) throw new IllegalArgumentException(err);
            return v;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(err);
        }
    }

    public static DichVu layDichVuTheoMa(SessionContext session, String maDichVu) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        return DichVu_DAO.layDichVuTheoMa(maDichVu);
    }

    public static DichVu themDichVu(SessionContext session, String tenDichVu, String donGia) {
        return themDichVu(session,tenDichVu,donGia,"Chưa phân nhóm",DichVu.PhamViApDung.TOAN_CANH);
    }

    public static DichVu themDichVu(SessionContext session, String tenDichVu, String donGia, String nhom, DichVu.PhamViApDung phamVi) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        String ten = tenHopLe(tenDichVu);
        BigDecimal gia = ValidateUtil.donGia(donGia);
        if (DichVu_DAO.kiemTraTenTonTai(null, ten)) {
            throw new IllegalArgumentException(MaThongBao.TB12);
        }
        Connection con = ConnectDB.getInstance().getConnection();
        try {
            con.setAutoCommit(false);
            String maDV;
            do { maDV = BoDem_DAO.layMaMoi(con, "DV", LocalDate.now()); }
            while (DichVu_DAO.tonTaiMa(con, maDV));
            DichVu dv = new DichVu(maDV, ten, gia, TrangThaiDichVu.DANG_PHUC_VU);
            dv.setNhomDichVu(tenHopLe(nhom));
            dv.setPhamViApDung(java.util.Objects.requireNonNull(phamVi));
            DichVu_DAO.themDichVu(con, dv);
            con.commit();
            return dv;
        } catch (SQLException | RuntimeException ex) {
            rollback(con);
            if (ex instanceof RuntimeException r) throw r;
            throw new RuntimeException(MaThongBao.TB09, ex);
        } finally {
            try { con.setAutoCommit(true); } catch (SQLException ignored) { }
        }
    }

    public static void suaDichVu(SessionContext session, DichVu dv, String tenMoi, String giaMoi) {
        suaDichVu(session,dv,tenMoi,giaMoi,dv.getNhomDichVu(),dv.getPhamViApDung());
    }

    public static void suaDichVu(SessionContext session, DichVu dv, String tenMoi, String giaMoi, String nhom, DichVu.PhamViApDung phamVi) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        if (dv == null || dv.getMaDichVu() == null) throw new IllegalArgumentException(MaThongBao.QL_CHON_DV);
        String ten = tenHopLe(tenMoi);
        BigDecimal gia = ValidateUtil.donGia(giaMoi);
        if (DichVu_DAO.kiemTraTenTonTai(dv.getMaDichVu(), ten)) {
            throw new IllegalArgumentException(MaThongBao.TB12);
        }
        Connection con = ConnectDB.getInstance().getConnection();
        try {
            if (!DichVu_DAO.suaThongTin(con, dv, ten, gia, tenHopLe(nhom), phamVi)) throw new IllegalArgumentException(MaThongBao.QL_DA_DOI);
            dv.setTenDichVu(ten);
            dv.setNhomDichVu(nhom);dv.setPhamViApDung(phamVi);
            dv.setDonGiaNiemYet(gia);
        } catch (SQLException ex) {
            throw new RuntimeException(MaThongBao.TB09, ex);
        }
    }

    public static void doiTrangThai(SessionContext session, DichVu dv, TrangThaiDichVu trangThaiMoi) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        if (dv == null || dv.getMaDichVu() == null) throw new IllegalArgumentException(MaThongBao.QL_CHON_DV);
        if (trangThaiMoi == null) throw new IllegalArgumentException(MaThongBao.QL_CHON_TT);
        Connection con = ConnectDB.getInstance().getConnection();
        try {
            if (!DichVu_DAO.doiTrangThai(con, dv, trangThaiMoi)) throw new IllegalArgumentException(MaThongBao.QL_DA_DOI);
            dv.setTrangThai(trangThaiMoi);
        } catch (SQLException ex) {
            throw new RuntimeException(MaThongBao.TB09, ex);
        }
    }

    private static String tenHopLe(String nhap) {
        String ten = ValidateUtil.khongRong(nhap, MaThongBao.QL_TEN_DV);
        if (ten.length() > 100) throw new IllegalArgumentException(MaThongBao.QL_TEN_DV);
        return ten;
    }

    private static void rollback(Connection con) {
        try {
            con.rollback();
            con.setAutoCommit(true);
        } catch (SQLException ignored) { }
    }

    private DichVu_BUS() { }
}
