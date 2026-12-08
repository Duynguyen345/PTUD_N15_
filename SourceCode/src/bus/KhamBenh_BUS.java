package bus;

import entity.DieuTriRang;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.math.BigDecimal;
import connectDB.ConnectDB;
import dao.BenhNhan_DAO;
import dao.BoDem_DAO;
import dao.ChiDinhDichVu_DAO;
import dao.ChiTietCapThuoc_DAO;
import dao.DichVu_DAO;
import dao.GhiNhanKham_DAO;
import dao.KeHoachDieuTri_DAO;
import dao.KetQuaKham_DAO;
import dao.PhieuKham_DAO;
import dao.Thuoc_DAO;
import entity.BenhNhan;
import entity.ChiDinhDichVu;
import entity.ChiTietCapThuoc;
import entity.DichVu;
import entity.GhiNhanKham;
import entity.KeHoachDieuTri;
import entity.KetQuaKham;
import entity.PhieuKham;
import entity.ChucVu;
import entity.SessionContext;
import entity.Thuoc;
import entity.TrangThaiDichVu;
import entity.TrangThaiPhieuKham;
import util.MaThongBao;
import util.QuyenUtil;

/** Luồng bác sĩ: chỉ sửa phiếu đã nhận khám, đúng bác sĩ, đúng phiên bản. */
public class KhamBenh_BUS {
    /**
     * Tra các phiếu khám được giao cho bác sĩ đang đăng nhập.
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách phiếu khám
     */
    public static List<PhieuKham> danhSachKhamCuaToi(SessionContext session) {
        return danhSachKhamCuaToi(session, LocalDate.now());
    }

    /**
     * Tra các phiếu khám được giao cho bác sĩ đang đăng nhập.
     * @param session phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @return danh sách phiếu khám
     */
    public static List<PhieuKham> danhSachKhamCuaToi(SessionContext session, LocalDate ngay) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        return PhieuKham_DAO.layDanhSachTheoBacSi(session.getMaNhanVien(), Objects.requireNonNull(ngay));
    }

    /**
     * Tìm dịch vụ.
     * @param s phiên đăng nhập của nhân viên
     * @param tu từ khóa cần tìm
     * @param nhom nhóm
     * @param trang trang cần hiển thị
     * @return danh sách dịch vụ
     */
    public static List<DichVu> timDichVu(SessionContext s, String tu, String nhom, int trang) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        return DichVu_DAO.timDichVu(tu == null ? "" : tu.trim(), nhom == null ? "" : nhom, Math.max(0, trang));
    }

    /**
     * Tra các nhóm dịch vụ dùng để lọc danh mục.
     * @param s phiên đăng nhập của nhân viên
     * @return các nhóm dịch vụ dùng làm bộ lọc
     */
    public static List<String> nhomDichVu(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        return DichVu_DAO.layNhom();
    }

    /**
     * Xác định đơn giá dịch vụ áp dụng cho lượt khám.
     * @param phieu phiếu khám đang xử lý
     * @param dichVu dịch vụ
     * @return đơn giá áp dụng cho lượt khám
     */
    public static BigDecimal donGiaTrongLuot(PhieuKham phieu, DichVu dichVu) {
        return phieu != null && phieu.getMaHoaDonPhiKham() != null
                && HoaDon_BUS.MA_DICH_VU_PHI_KHAM.equals(dichVu.getMaDichVu())
                        ? BigDecimal.ZERO : dichVu.getDonGiaNiemYet();
    }

    /**
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách thuốc
     */
    public static List<Thuoc> danhSachThuoc(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        return Thuoc_DAO.getAllThuoc();
    }

    /**
     * Tra phiếu khám thuộc bác sĩ đang đăng nhập.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return phiếu khám
     */
    public static PhieuKham layPhieuCuaToi(SessionContext session, String ma) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        PhieuKham pk = PhieuKham_DAO.layPhieuKhamTheoMa(ma);
        if (pk == null || !session.getMaNhanVien().equals(pk.getMaNhanVien()))
            throw new SecurityException(MaThongBao.TB08);
        return pk;
    }

    /**
     * Tra chỉ định trên phiếu thuộc bác sĩ đang đăng nhập.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return danh sách chỉ định dịch vụ
     */
    public static List<ChiDinhDichVu> layChiDinhCuaToi(SessionContext session, String ma) {
        PhieuKham phieu = layPhieuCuaToi(session, ma);
        List<ChiDinhDichVu> ds = ChiDinhDichVu_DAO.layTheoPhieu(ma);
        if (phieu.getMaHoaDonPhiKham() != null)
            ds.stream().filter(d -> HoaDon_BUS.MA_DICH_VU_PHI_KHAM.equals(d.getMaDichVu()))
                    .forEach(d -> d.setDonGia(BigDecimal.ZERO));
        return ds;
    }

    /**
     * Tra thuốc đã kê trên phiếu của bác sĩ đang đăng nhập.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return danh sách chi tiết cấp thuốc
     */
    public static List<ChiTietCapThuoc> layThuocCapCuaToi(SessionContext session, String ma) {
        layPhieuCuaToi(session, ma);
        return ChiTietCapThuoc_DAO.layTheoPhieu(ma);
    }

    /**
     * Kiểm tra bệnh nhân.
     * @param s phiên đăng nhập của nhân viên
     * @param bn mã bệnh nhân
     */
    static void kiemTraBenhNhan(SessionContext s, String bn) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        if (dao.Sql.read("SELECT TOP 1 1 FROM PhieuKham WHERE maBenhNhan=? AND maNhanVien=?",bn,s.getMaNhanVien()).rows().isEmpty())
            throw new SecurityException(MaThongBao.TB08);
    }

    /**
     * Kiểm tra quyền xem thông tin khám đã lưu.
     * @param s phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     */
    static void kiemTraLichSu(SessionContext s, String ma) {
        PhieuKham pk=PhieuKham_DAO.layPhieuKhamTheoMa(ma);
        if(pk==null) throw new IllegalArgumentException("Không tìm thấy phiếu khám.");
        kiemTraBenhNhan(s,pk.getMaBenhNhan());
    }

    /**
     * Tra các ghi nhận chuyên môn thuộc lượt khám.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return danh sách ghi nhận khám
     */
    public static List<GhiNhanKham> layGhiNhan(SessionContext session, String ma) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        kiemTraLichSu(session,ma);
        return GhiNhanKham_DAO.layTheoPhieu(ma);
    }

    /**
     * Tra các thuốc đã ghi nhận trong lượt khám trước.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return danh sách chi tiết cấp thuốc
     */
    public static List<ChiTietCapThuoc> layThuocLichSu(SessionContext session, String ma) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        kiemTraLichSu(session,ma);
        return ChiTietCapThuoc_DAO.layTheoPhieu(ma);
    }
    /**
     * Đọc thông tin một lượt khám để xem lại hồ sơ.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return phiếu khám
     */
    public static PhieuKham layPhieuLichSu(SessionContext session, String ma) {
        kiemTraLichSu(session,ma);
        return PhieuKham_DAO.layPhieuKhamTheoMa(ma);
    }
    /**
     * Tra các chỉ định điều trị trong phiếu khám trước.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return danh sách chỉ định dịch vụ
     */
    public static List<ChiDinhDichVu> layDieuTriLichSu(SessionContext session,String ma) {
        kiemTraLichSu(session,ma);
        return ChiDinhDichVu_DAO.layTheoPhieu(ma);
    }

    /**
     * Lấy nhật ký.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return các mục nhật ký của phiếu khám
     */
    public static List<String> layNhatKy(SessionContext session, String ma) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        kiemTraLichSu(session,ma);
        return GhiNhanKham_DAO.layNhatKy(ma);
    }

    /**
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return bệnh nhân
     */
    public static BenhNhan layBenhNhan(SessionContext session, String ma) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        kiemTraBenhNhan(session,ma);
        return BenhNhan_DAO.layBenhNhanTheoMa(ma);
    }

    /**
     * Tìm bệnh nhân.
     * @param session phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return danh sách bệnh nhân
     */
    public static List<BenhNhan> timBenhNhan(SessionContext session, String tuKhoa) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        if (tuKhoa == null || tuKhoa.isBlank())
            return List.of();
        return BenhNhan_DAO.timTheoTieuChi(tuKhoa.trim(), 0,session.getMaNhanVien());
    }

    /**
     * Tìm bệnh nhân.
     * @param s phiên đăng nhập của nhân viên
     * @param tu từ khóa cần tìm
     * @param trang trang cần hiển thị
     * @return danh sách bệnh nhân
     */
    public static List<BenhNhan> timBenhNhan(SessionContext s, String tu, int trang) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        if (tu == null || tu.isBlank())
            return List.of();
        if (trang < 0 || trang > 1000000)
            throw new IllegalArgumentException(MaThongBao.VL05);
        return BenhNhan_DAO.timTheoTieuChi(tu.trim(), trang,s.getMaNhanVien());
    }

    /**
     * Lấy lịch sử.
     * @param session phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param trang trang cần hiển thị
     * @return danh sách phiếu khám
     */
    public static List<PhieuKham> lichSu(SessionContext session, String ma, LocalDate tu, LocalDate den, int trang) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        if (tu != null && den != null && tu.isAfter(den))
            throw new IllegalArgumentException(MaThongBao.VL10);
        if (ma == null || ma.isBlank() || trang < 0 || trang > 1000000)
            throw new IllegalArgumentException(MaThongBao.VL05);
        kiemTraBenhNhan(session,ma);
        return PhieuKham_DAO.lichSuBenhNhan(ma, tu, den, trang, 30);
    }

    /** Số lượt lịch sử. */
    public static final int SO_LUOT_LICH_SU = 10;

    /**
     * Lấy đơn thuốc lịch sử.
     * @param s phiên đăng nhập của nhân viên
     * @param benhNhan bệnh nhân
     * @param trang trang cần hiển thị
     * @return danh sách phiếu khám
     */
    public static List<PhieuKham> donThuocLichSu(SessionContext s, String benhNhan, int trang) {
        kiemTraBenhNhan(s, benhNhan);
        if (trang < 0 || trang > 1000000) throw new IllegalArgumentException(MaThongBao.VL05);
        return PhieuKham_DAO.donThuocBenhNhan(benhNhan, trang, 30);
    }

    /**
     * Tra cứu trực tiếp lượt hoàn tất; 10 dòng và một dòng báo còn trang sau.
     * @param session phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param trang trang cần hiển thị
     * @return danh sách phiếu khám
     */
    public static List<PhieuKham> traCuuLichSu(SessionContext session, String tuKhoa, LocalDate tu, LocalDate den,
            int trang) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        if (tu != null && den != null && tu.isAfter(den))
            throw new IllegalArgumentException(MaThongBao.VL10);
        if (trang < 0 || trang > 1000000)
            throw new IllegalArgumentException(MaThongBao.VL05);
        return PhieuKham_DAO.timLichSuHoanTat(tuKhoa == null ? "" : tuKhoa.trim(), tu, den, trang, SO_LUOT_LICH_SU,session.getMaNhanVien());
    }

    /**
     * Kiểm tra mã răng theo hệ thống đánh số FDI.
     * @param ma mã định danh cần xử lý
     * @return true nếu mã răng hợp lệ
     */
    public static boolean laRangHopLe(String ma) {
        if (ma == null || !ma.matches("[1-8][1-8]"))
            return false;
        int q = ma.charAt(0) - '0', n = ma.charAt(1) - '0';
        return q <= 4 || n <= 5;
    }

    /**
     * Kiểm tra nội dung và vị trí răng của ghi nhận khám.
     * @param g ghi nhận khám
     */
    public static void kiemTraGhiNhan(GhiNhanKham g) {
        if (g == null || g.getPhamVi() == null || g.getTrangThai() == null)
            throw new IllegalArgumentException(MaThongBao.BS02);
        if (g.getPhamVi() == GhiNhanKham.PhamVi.THEO_RANG) {
            if (g.getDsRang().isEmpty() || g.getDsRang().stream().anyMatch(r -> !laRangHopLe(r)))
                throw new IllegalArgumentException(MaThongBao.BS02);
        } else if (!g.getDsRang().isEmpty())
            throw new IllegalArgumentException(MaThongBao.BS02);
        if (rong(g.getChanDoan()) && rong(g.getNoiDung()))
            throw new IllegalArgumentException(MaThongBao.BS03);
        if ((g.getTrangThai() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                || g.getTrangThai() == GhiNhanKham.TrangThai.CO_KET_QUA) && rong(g.getKetQua()))
            throw new IllegalArgumentException(MaThongBao.BS04);
        boolean thucHien = g.getTrangThai() == GhiNhanKham.TrangThai.DA_THUC_HIEN
                || g.getTrangThai() == GhiNhanKham.TrangThai.CO_KET_QUA;
        if (thucHien && g.getNgayThucHien() == null)
            throw new IllegalArgumentException(MaThongBao.BS14);
        if (g.getNgayThucHien() != null && g.getNgayThucHien().isAfter(java.time.LocalDateTime.now()))
            throw new IllegalArgumentException(MaThongBao.BS14);
        gioiHan(g.getChanDoan(), 1000);
        gioiHan(g.getNoiDung(), 2000);
        gioiHan(g.getKetQua(), 2000);
        gioiHan(g.getViTriKhac(), 300);
    }

    /**
     * API cũ vẫn dùng được; lưu nháp không bắt buộc chẩn đoán/dịch vụ/thuốc.
     * @param s phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @param cd văn bản
     * @param kq kết quả
     * @param thuocTuMua thuốc bệnh nhân tự mua
     * @param dichVu dịch vụ
     * @param thuoc thuốc
     * @param phacDo phác đồ
     * @param hen hẹn
     */
    public static void luuKham(SessionContext s, String ma, String cd, String kq, String thuocTuMua,
            List<ChiDinhDichVu> dichVu, List<ChiTietCapThuoc> thuoc, String phacDo, LocalDate hen) {
        PhieuKham pk = layPhieuCuaToi(s, ma);
        pk.setChanDoan(cd);
        pk.setKetQuaDieuTri(kq);
        pk.setGhiChuThuocTuMua(thuocTuMua);
        pk.setPhacDieuTri(phacDo);
        pk.setNgayHenTiep(hen);
        luuKham(s, pk, layGhiNhan(s, ma), dichVu, thuoc, false);
    }

    /**
     * Một transaction cho toàn bộ phiếu, bệnh án, ghi nhận, dịch vụ và thuốc; hoàn tất là tùy chọn của cùng giao dịch.
     * @param s phiên đăng nhập của nhân viên
     * @param data dữ liệu cần xử lý
     * @param ghiNhan ghi nhận
     * @param dichVu dịch vụ
     * @param thuoc thuốc
     * @param hoanTat hoàn tất
     */
    public static void luuKham(SessionContext s, PhieuKham data, List<GhiNhanKham> ghiNhan, List<ChiDinhDichVu> dichVu,
            List<ChiTietCapThuoc> thuoc, boolean hoanTat) {
        luuKham(s,data,ghiNhan,dichVu,thuoc,hoanTat,Map.of());
    }

    /**
     * Lưu nội dung khám, các chỉ định và đơn thuốc của lượt khám.
     * @param s phiên đăng nhập của nhân viên
     * @param data dữ liệu cần xử lý
     * @param ghiNhan ghi nhận
     * @param dichVu dịch vụ
     * @param thuoc thuốc
     * @param hoanTat hoàn tất
     * @param giaRang bảng giá theo vị trí răng
     */
    public static void luuKham(SessionContext s, PhieuKham data, List<GhiNhanKham> ghiNhan, List<ChiDinhDichVu> dichVu,
            List<ChiTietCapThuoc> thuoc, boolean hoanTat, Map<String,BigDecimal> giaRang) {
        luuKham(s,data,ghiNhan,dichVu,thuoc,hoanTat,giaRang,null);
    }
    /**
     * Lưu nội dung khám, các chỉ định và đơn thuốc của lượt khám.
     * @param s phiên đăng nhập của nhân viên
     * @param data dữ liệu cần xử lý
     * @param ghiNhan ghi nhận
     * @param dichVu dịch vụ
     * @param thuoc thuốc
     * @param hoanTat hoàn tất
     * @param giaRang bảng giá theo vị trí răng
     * @param daXacNhan đã xác nhận thao tác
     */
    public static void luuKham(SessionContext s,PhieuKham data,List<GhiNhanKham> ghiNhan,List<ChiDinhDichVu> dichVu,
            List<ChiTietCapThuoc> thuoc,boolean hoanTat,Map<String,BigDecimal> giaRang,BigDecimal daXacNhan) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        if (data == null || data.getMaPhieuKham() == null)
            throw new IllegalArgumentException(MaThongBao.VL05);
        String ma = data.getMaPhieuKham();
        List<GhiNhanKham> dsG = ghiNhan == null ? List.of() : ghiNhan;
        List<ChiDinhDichVu> dsD = dichVu == null ? List.of() : dichVu;
        List<ChiTietCapThuoc> dsT = thuoc == null ? List.of() : thuoc;
        data.setChanDoan(chuanHoa(data.getChanDoan()));
        data.setKetQuaDieuTri(chuanHoa(data.getKetQuaDieuTri()));
        data.setTrieuChung(chuanHoa(data.getTrieuChung()));
        data.setKhamLamSang(chuanHoa(data.getKhamLamSang()));
        data.setTienSuTaiLanKham(chuanHoa(data.getTienSuTaiLanKham()));
        data.setDiUngTaiLanKham(chuanHoa(data.getDiUngTaiLanKham()));
        data.setThuocDangDung(chuanHoa(data.getThuocDangDung()));
        data.setDanDo(chuanHoa(data.getDanDo()));
        for (GhiNhanKham g : dsG) {
            g.setChanDoan(chuanHoa(g.getChanDoan()));
            g.setNoiDung(chuanHoa(g.getNoiDung()));
            g.setKetQua(chuanHoa(g.getKetQua()));
            g.setViTriKhac(chuanHoa(g.getViTriKhac()));
            kiemTraGhiNhan(g);
        }
        gioiHan(data.getChanDoan(), 500);
        gioiHan(data.getKetQuaDieuTri(), 500);
        gioiHan(data.getPhacDieuTri(), 500);
        gioiHan(data.getGhiChuThuocTuMua(), 500);
        gioiHan(data.getTrieuChung(), 1000);
        gioiHan(data.getKhamLamSang(), 2000);
        gioiHan(data.getTienSuTaiLanKham(), 1000);
        gioiHan(data.getDiUngTaiLanKham(), 1000);
        gioiHan(data.getThuocDangDung(), 1000);
        gioiHan(data.getDanDo(), 2000);
        gioiHan(data.getTenDonThuoc(), 200);
        if (hoanTat && dsD.isEmpty() && rong(data.getChanDoan()) && dsG.stream()
                .noneMatch(g -> !rong(g.getChanDoan()) || g.getTrangThai() == GhiNhanKham.TrangThai.CHO_THUC_HIEN))
            throw new IllegalArgumentException(MaThongBao.BS07);
        Set<String> seen = new HashSet<>();
        for (ChiDinhDichVu d : dsD) {
            if (d == null || d.getMaDichVu() == null || !seen.add(d.getMaDichVu()))
                throw new IllegalArgumentException(MaThongBao.BS06);
            if (!ma.equals(d.getMaPhieuKham()))
                throw new IllegalArgumentException(MaThongBao.BS05);
            if (d.getSoLuong() < 1)
                throw new IllegalArgumentException(MaThongBao.VL12);
            if (!rong(d.getSoRang()))
                for (String r : d.getSoRang().split(","))
                    if (!laRangHopLe(r.trim()))
                        throw new IllegalArgumentException(MaThongBao.BS02);
        }
        seen.clear();
        for (ChiTietCapThuoc t : dsT) {
            if (t == null || t.getMaThuoc() == null || !seen.add(t.getMaThuoc()))
                throw new IllegalArgumentException(MaThongBao.BS06);
            if (!ma.equals(t.getMaPhieuKham()))
                throw new IllegalArgumentException(MaThongBao.BS05);
            if (t.getSoLuong() < 1)
                throw new IllegalArgumentException(MaThongBao.VL12);
            kiemTraThuoc(t);
            if (hoanTat && rong(t.getHuongDanString()))
                throw new IllegalArgumentException(MaThongBao.BS16);
        }
        Connection con = ConnectDB.getInstance().getConnection();
        // Source dùng một Connection singleton. Không cho hai thao tác bác sĩ trộn transaction trên cùng phiên.
        synchronized (con) {
            Map<GhiNhanKham, String> maMoi = new IdentityHashMap<>();
            boolean batDau = false;
            try {
                if (!con.getAutoCommit())
                    throw new IllegalStateException(MaThongBao.TB09);
                con.setAutoCommit(false);
                batDau = true;
                PhieuKham_DAO.khoaPhieu(con, ma);
                PhieuKham pk = layPhieuCuaToi(s, ma);
                if (pk.getNgayKham() != null && pk.getNgayKham().isBefore(LocalDate.now()))
                    throw new IllegalStateException("Không thể khám hoặc chỉnh sửa phiếu của ngày quá khứ (" + util.FormatUtil.ngay(pk.getNgayKham()) + ").");
                if (pk.getTrangThai() != TrangThaiPhieuKham.DANG_KHAM)
                    throw new IllegalArgumentException(MaThongBao.TB10);
                if (pk.getPhienBan() != data.getPhienBan())
                    throw new IllegalArgumentException(MaThongBao.BS01);
                if (data.getNgayHenTiep() != null && data.getNgayHenTiep().isBefore(LocalDate.now())
                        && !Objects.equals(data.getNgayHenTiep(), pk.getNgayHenTiep()))
                    throw new IllegalArgumentException("Ngày tái khám đã qua. Chọn hôm nay hoặc ngày tiếp theo.");
                for (ChiDinhDichVu chiDinh : dsD)
                    chiDinh.setPhieuKham(pk);
                for (ChiTietCapThuoc capThuoc : dsT)
                    capThuoc.setPhieuKham(pk);
                Map<String, GhiNhanKham> cu = new LinkedHashMap<>();
                for (GhiNhanKham g : GhiNhanKham_DAO.layTheoPhieu(ma))
                    cu.put(g.getMaGhiNhan(), g);
                seen.clear();
                for (GhiNhanKham g : dsG) {
                    KeHoachDieuTri_BUS.kiemTraLienKet(s, con, pk, g.getHangMuc());
                    GhiNhanKham truoc = g.getMaGhiNhan() == null ? null : cu.get(g.getMaGhiNhan());
                    boolean doiHangMuc = truoc == null
                            || !Objects.equals(truoc.getHangMuc() == null ? null : truoc.getHangMuc().getMaHangMuc(),
                                    g.getHangMuc() == null ? null : g.getHangMuc().getMaHangMuc());
                    boolean doiThucHien = doiHangMuc || truoc.getTrangThai() != g.getTrangThai()
                            || !Objects.equals(truoc.getNgayThucHien(), g.getNgayThucHien());
                    if (doiHangMuc || doiThucHien)
                        KeHoachDieuTri_BUS.kiemTraThucHien(s, con, pk, g, doiHangMuc);
                    if (g.getPhieuKham() != null && !ma.equals(g.getPhieuKham().getMaPhieuKham()))
                        throw new IllegalArgumentException(MaThongBao.BS05);
                    if (g.getMaGhiNhan() != null && (!cu.containsKey(g.getMaGhiNhan()) || !seen.add(g.getMaGhiNhan())))
                        throw new IllegalArgumentException(MaThongBao.BS05);
                }
                Map<String, ChiDinhDichVu> dvCu = new HashMap<>();
                for (ChiDinhDichVu d : ChiDinhDichVu_DAO.layTheoPhieu(ma))
                    dvCu.put(d.getMaDichVu(), d);
                Map<String,DieuTriRang> rangCuTheoMa = new HashMap<>();
                for (var old : dvCu.values())
                    for (var r : old.getChiTietRang().values()) rangCuTheoMa.put(r.getMaKeHoach(),r);
                Set<String> guiLen = new HashSet<>();
                for (var d : dsD)
                    for (var r : d.getChiTietRang().values())
                        if (r == null || !guiLen.add(r.getMaKeHoach()))
                            throw new IllegalArgumentException("Mỗi dòng điều trị cần một mã kế hoạch riêng.");
                for (var r : rangCuTheoMa.values())
                    if (!r.getTienTrinh().isEmpty() && !guiLen.contains(r.getMaKeHoach()))
                        throw new IllegalArgumentException("Không được xóa thủ thuật đã có tiến trình.");
                List<ChiDinhDichVu> dvLuu = new ArrayList<>();
                for (ChiDinhDichVu d : dsD) {
                    List<GhiNhanKham> lienKet = new ArrayList<>();
                    Set<GhiNhanKham> ids = Collections.newSetFromMap(new IdentityHashMap<>());
                    for (GhiNhanKham ref : d.getDsGhiNhan()) {
                        GhiNhanKham actual = dsG.stream()
                                .filter(g -> g == ref
                                        || (g.getMaGhiNhan() != null && g.getMaGhiNhan().equals(ref.getMaGhiNhan())))
                                .findFirst().orElseThrow(() -> new IllegalArgumentException(MaThongBao.BS05));
                        if (!ids.add(actual))
                            throw new IllegalArgumentException(MaThongBao.BS06);
                        lienKet.add(actual);
                    }
                    if (d.getHangMuc() != null && !lienKet.isEmpty()
                            && lienKet.stream().noneMatch(g -> g.getHangMuc() != null
                                    && Objects.equals(g.getHangMuc().getMaHangMuc(), d.getHangMuc().getMaHangMuc())))
                        throw new IllegalArgumentException(MaThongBao.BS05);
                    d.setDsGhiNhan(lienKet);
                    if (!lienKet.isEmpty() && d.getChiTietRang().isEmpty())
                        d.setSoRang(String.join(",",
                                lienKet.stream().flatMap(g -> g.getDsRang().stream()).distinct().sorted().toList()));
                    for (KeHoachDieuTri.HangMuc h : d.getDsHangMuc()) {
                        KeHoachDieuTri_BUS.kiemTraLienKet(s, con, pk, h);
                        String phieuDaTinh = KeHoachDieuTri_DAO.phieuDaTinhPhi(con, h.getMaHangMuc(), d.getMaDichVu());
                        if (phieuDaTinh != null && !ma.equals(phieuDaTinh))
                            throw new IllegalArgumentException(MaThongBao.BS15 + " " + phieuDaTinh);
                    }
                    DichVu dv = DichVu_DAO.layDichVuTheoMa(d.getMaDichVu());
                    if (dv == null || dv.getTrangThai() != TrangThaiDichVu.DANG_PHUC_VU)
                        throw new IllegalArgumentException(MaThongBao.TB15);
                    kiemTraPhamViDichVu(dv, d);
                    ChiDinhDichVu n = new ChiDinhDichVu(ma, d.getMaDichVu());
                    n.setDichVu(dv);
                    int soLuong = switch (dv.getPhamViApDung()) {
                        case THEO_RANG -> (int) java.util.Arrays.stream(d.getSoRang().split(",")).map(String::trim).distinct().count();
                        case TOAN_CANH -> 1;
                        case LINH_HOAT -> d.getSoLuong();
                    };
                    n.setSoLuong(soLuong);
                    n.setSoRang(d.getSoRang());
                    n.setDonViTinh(dv.getDonViTinh());
                    n.setHangMuc(d.getHangMuc());
                    n.setDsGhiNhan(d.getDsGhiNhan());
                    n.setDonGia(dvCu.containsKey(d.getMaDichVu()) ? dvCu.get(d.getMaDichVu()).getDonGia()
                            : dv.getDonGiaNiemYet());
                    if (d.getChiTietRang().isEmpty() && !dvCu.containsKey(d.getMaDichVu())) {
                        var codes = rong(d.getSoRang()) ? List.of("") : java.util.Arrays.asList(d.getSoRang().split(","));
                        for (String code : codes) {
                            BigDecimal price=LieuTrinh_BUS.donGia(con,pk,dv,code.trim());
                            if (code.isBlank() && d.getSoLuong()>1 && dv.getPhamViApDung()==DichVu.PhamViApDung.LINH_HOAT) {
                                if (price.compareTo(n.getDonGia())!=0) throw new IllegalArgumentException("Dịch vụ toàn hàm tính một lần.");
                                continue;
                            }
                            var line=new DieuTriRang(code.trim(),price);
                            line.setTrangThai(DieuTriRang.TrangThai.XONG);
                            d.getChiTietRang().put(code.trim(),line);
                        }
                    }
                    kiemTraChiTietRang(con, s, d, dvCu.get(d.getMaDichVu()), rangCuTheoMa);
                    for (var r : d.getChiTietRang().values()) {
                        var old = dvCu.containsKey(d.getMaDichVu()) ? dvCu.get(d.getMaDichVu()).getChiTietRang().get(r.getRang()) : null;
                        var prior = dao.Sql.query(con,"""
                            SELECT TOP 1 r.donGia,ISNULL(r.buoiLieuTrinh,0),r.trangThai,p.maPhieuKham
                            FROM ChiTietDieuTriRang r WITH(UPDLOCK,HOLDLOCK) JOIN PhieuKham p ON p.maPhieuKham=r.maPhieuKham
                            WHERE r.maKeHoach=? AND p.maPhieuKham<>? ORDER BY p.thoiDiemTiepNhan DESC,p.maPhieuKham DESC
                            """,r.getMaKeHoach(),ma).rows();
                        var gia = old!=null && old.getMaKeHoach().equals(r.getMaKeHoach()) ? old.getGia() : prior.isEmpty() ? LieuTrinh_BUS.donGia(con,pk,dv,r.getRang()) : new BigDecimal(prior.getFirst().get(0));
                        if (r.getGia().compareTo(gia)!=0) throw new IllegalArgumentException("Giá phải khớp bảng giá phòng khám. Hãy tải lại phiếu.");
                        int buoi=r.getBuoiLieuTrinh();
                        int expected=prior.isEmpty()?1:Integer.parseInt(prior.getFirst().get(1)) + ("DANG".equals(prior.getFirst().get(2))?1:0);
                        if (old!=null && old.getMaKeHoach().equals(r.getMaKeHoach()) && old.getBuoiLieuTrinh()!=buoi || !prior.isEmpty() && Integer.parseInt(prior.getFirst().get(1))>0 && buoi!=expected)
                            throw new IllegalArgumentException("Buổi điều trị không khớp kế hoạch đã lưu.");
                        if (buoi>0) {
                            var mau=LieuTrinh_BUS.cacBuoi(con,d.getMaDichVu());
                            if (buoi!=expected || buoi>mau.size()) throw new IllegalArgumentException("Buổi điều trị ngoài trình tự mẫu.");
                            if (hoanTat && (r.getTrangThai()==DieuTriRang.TrangThai.XONG && buoi<mau.size()
                                    || r.getTrangThai()==DieuTriRang.TrangThai.DANG && buoi==mau.size()))
                                throw new IllegalArgumentException("Kiểm tra trạng thái và buổi hiện tại của liệu trình.");
                            if (hoanTat && r.getTrangThai()==DieuTriRang.TrangThai.DANG && (data.getNgayHenTiep()==null || !data.getNgayHenTiep().isAfter(pk.getNgayKham())))
                                throw new IllegalArgumentException("Chọn ngày hẹn buổi tiếp theo.");
                        }
                    }
                    d.getChiTietRang().forEach((rang, chiTiet) -> n.getChiTietRang().put(rang, chiTiet.saoChep()));
                    if (HoaDon_BUS.MA_DICH_VU_PHI_KHAM.equals(d.getMaDichVu()) && pk.getMaHoaDonPhiKham() != null)
                        n.setDonGia(donGiaTrongLuot(pk, dv));
                    dvLuu.add(n);
                }
                Map<String, Thuoc> danhMucThuoc = new HashMap<>();
                for (Thuoc t : Thuoc_DAO.getAllThuoc())
                    danhMucThuoc.put(t.getMaThuoc(), t);
                for (ChiTietCapThuoc t : dsT)
                    if (!danhMucThuoc.containsKey(t.getMaThuoc()))
                        throw new IllegalArgumentException(MaThongBao.BS06);
                GhiNhanKham_DAO.ghiNhatKy(con, ma, s.getMaNhanVien(), "TRUOC_LUU", null, null);
                data.setMaHoSo(HoSoBenhAn_BUS.taoHoSoNeuChuaCo(con, pk.getMaBenhNhan(), data.getTienSuTaiLanKham()));
                if (PhieuKham_DAO.luuChuyenMon(con, data, s.getMaNhanVien(), hoanTat) != 1)
                    throw new IllegalArgumentException(MaThongBao.BS01);
                dao.Sql.update(con,"UPDATE PhieuKham SET tenDonThuoc=? WHERE maPhieuKham=?",chuanHoa(data.getTenDonThuoc()),ma);
                KeHoachDieuTri_DAO.xoaLienKetPhi(con, ma);
                ChiDinhDichVu_DAO.xoaTheoPhieu(con, ma);
                for (GhiNhanKham g : dsG) {
                    boolean moi = g.getMaGhiNhan() == null;
                    String id = moi ? BoDem_DAO.layMaMoi(con, "GN", LocalDate.now()) : g.getMaGhiNhan();
                    GhiNhanKham_DAO.luu(con, id, ma, s.getMaNhanVien(), g, moi);
                    if (moi)
                        maMoi.put(g, id);
                    else
                        cu.remove(id);
                }
                Set<String> coKetQua = new HashSet<>();
                for (KetQuaKham k : KetQuaKham_DAO.layTheoPhieu(ma))
                    coKetQua.add(k.getGhiNhan().getMaGhiNhan());
                for (String id : cu.keySet()) {
                    if (coKetQua.contains(id))
                        throw new IllegalArgumentException(MaThongBao.BS22);
                    GhiNhanKham_DAO.xoa(con, id, ma);
                }
                for (ChiDinhDichVu d : dvLuu) {
                    List<GhiNhanKham> luuLienKet = new ArrayList<>();
                    for (GhiNhanKham g : d.getDsGhiNhan()) {
                        if (maMoi.containsKey(g)) {
                            GhiNhanKham n = new GhiNhanKham(maMoi.get(g));
                            n.setHangMuc(g.getHangMuc());
                            luuLienKet.add(n);
                        } else
                            luuLienKet.add(g);
                    }
                    d.setDsGhiNhan(luuLienKet);
                    ChiDinhDichVu_DAO.themChiDinh(con, d);
                    ChiDinhDichVu_DAO.themLienKet(con, d);
                    KeHoachDieuTri_DAO.ghiLienKetPhi(con, d);
                }
                ChiTietCapThuoc_DAO.xoaTheoPhieu(con, ma);
                for (ChiTietCapThuoc t : dsT) {
                    ChiTietCapThuoc n = t.saoChep(ma);
                    if (n.getNgayKe() == null)
                        n.setNgayKe(java.time.LocalDateTime.now());
                    n.setThuoc(danhMucThuoc.get(t.getMaThuoc()));
                    ChiTietCapThuoc_DAO.themChiTiet(con, n);
                }
                if (hoanTat) {
                    BigDecimal tong=SoThu_BUS.phatHanh(con,pk,dvLuu,giaRang);
                    if(daXacNhan!=null && daXacNhan.compareTo(tong)!=0)
                        throw new IllegalStateException("Đơn giá vừa thay đổi. Tải lại phiếu và xác nhận tổng tiền mới.");
                }
                if (hoanTat || !Objects.equals(pk.getNgayHenTiep(), data.getNgayHenTiep()))
                    DieuHanh_BUS.henTaiKham(con,pk,data.getNgayHenTiep());
                if (hoanTat)
                    GhiNhanKham_DAO.ghiNhatKy(con, ma, s.getMaNhanVien(), "HOAN_TAT", null, null);
                con.commit();
                maMoi.forEach(GhiNhanKham::setMaGhiNhan);
                data.setPhienBan(data.getPhienBan() + 1);
                data.setTrangThai(hoanTat ? TrangThaiPhieuKham.HOAN_TAT : TrangThaiPhieuKham.DANG_KHAM);
            } catch (SQLException | RuntimeException ex) {
                if (batDau)
                    try {
                        con.rollback();
                    } catch (SQLException rollback) {
                        ex.addSuppressed(rollback);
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
     * Hoàn tất lượt khám sau khi kiểm tra thông tin bắt buộc.
     * @param s phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     */
    public static void hoanTat(SessionContext s, String ma) {
        PhieuKham pk = layPhieuCuaToi(s, ma);
        luuKham(s, pk, layGhiNhan(s, ma), layChiDinhCuaToi(s, ma), layThuocCapCuaToi(s, ma), true);
    }

    /**
     * Kiểm tra dữ liệu thủ thuật và tiến trình theo từng răng.
     * @param con kết nối JDBC đang dùng
     * @param s phiên đăng nhập của nhân viên
     * @param d chỉ định dịch vụ
     * @param cu chỉ định dịch vụ
     * @param rangCuTheoMa răng cũ theo mã
     */
    private static void kiemTraChiTietRang(Connection con, SessionContext s, ChiDinhDichVu d,
            ChiDinhDichVu cu, Map<String,DieuTriRang> rangCuTheoMa) throws SQLException {
        if (d.getChiTietRang().isEmpty()) {
            if (cu != null && cu.isChiTietDaLuu())
                throw new IllegalArgumentException("Cần giữ chi tiết từng răng của dịch vụ.");
            return;
        }
        Set<String> rang = rong(d.getSoRang()) ? Set.of("")
                : new HashSet<>(java.util.Arrays.asList(d.getSoRang().split(",")));
        if (!rang.equals(d.getChiTietRang().keySet()))
            throw new IllegalArgumentException("Danh sách răng và đơn giá chưa khớp.");
        for (var entry : d.getChiTietRang().entrySet()) {
            var r = entry.getValue();
            if (r == null || !entry.getKey().equals(r.getRang()))
                throw new IllegalArgumentException("Chi tiết không khớp mã răng.");
            java.util.UUID.fromString(r.getMaKeHoach());
            var nguon = dao.Sql.query(con, "SELECT r.maPhieuKham,p.maBenhNhan,r.maDichVu,r.soRang,r.trangThai FROM ChiTietDieuTriRang r WITH(UPDLOCK,HOLDLOCK) JOIN PhieuKham p ON p.maPhieuKham=r.maPhieuKham WHERE r.maKeHoach=? AND r.maPhieuKham<>?", r.getMaKeHoach(),d.getMaPhieuKham()).rows();
            for (var dong : nguon) {
                if (!d.getPhieuKham().getMaBenhNhan().equals(dong.get(1)) || !d.getMaDichVu().equals(dong.get(2)) || !r.getRang().equals(dong.get(3)))
                    throw new IllegalArgumentException("Kế hoạch thuộc bệnh nhân hoặc thủ thuật khác.");
                if (dong.get(4).equals("XONG")) throw new IllegalArgumentException("Thủ thuật này đã hoàn thành ở lượt " + dong.get(0));
            }
            if (r.getGia() == null || r.getGia().signum() < 0 || r.getGia().scale() > 2
                    || r.getGia().precision() > 18 || r.getTrangThai() == null)
                throw new IllegalArgumentException("Kiểm tra đơn giá và tình trạng điều trị từng răng.");
            gioiHan(r.getTinhTrang(), 1000);
            var truoc = rangCuTheoMa.get(r.getMaKeHoach());
            if (truoc == null && cu != null && cu.getChiTietRang().containsKey(r.getRang()))
                throw new IllegalArgumentException("Mã kế hoạch đã lưu phải được giữ nguyên.");
            var lichSu = truoc == null ? List.<entity.DieuTriRang.TienTrinh>of() : truoc.getTienTrinh();
            if (r.getTienTrinh().size() < lichSu.size()
                    || !r.getTienTrinh().subList(0, lichSu.size()).equals(lichSu))
                throw new IllegalArgumentException("Giữ các lần điều trị đã lưu, thêm lần cập nhật mới.");
            var moi = r.getTienTrinh().subList(lichSu.size(), r.getTienTrinh().size());
            if (moi.isEmpty() && truoc != null && r.getTrangThai() != truoc.getTrangThai())
                throw new IllegalArgumentException("Thêm ngày điều trị để thay đổi trạng thái đã lưu.");
            if (!moi.isEmpty() && moi.getLast().trangThai() != r.getTrangThai())
                throw new IllegalArgumentException("Trạng thái phải khớp cập nhật điều trị mới nhất.");
            LocalDate ngayCuoi = lichSu.stream().map(entity.DieuTriRang.TienTrinh::ngay)
                    .max(LocalDate::compareTo).orElse(null);
            Set<String> maTienTrinh = new HashSet<>();
            for (var t : r.getTienTrinh()) {
                java.util.UUID.fromString(t.id());
                if (!maTienTrinh.add(t.id()) || t.trangThai() == null)
                    throw new IllegalArgumentException("Tiến trình bị trùng hoặc thiếu trạng thái.");
                gioiHan(t.ghiChu(), 2000);
                if (lichSu.contains(t)) continue;
                if (t.ngay() == null || t.ngay().isBefore(d.getPhieuKham().getNgayKham()) || t.ngay().isAfter(LocalDate.now())
                        || (ngayCuoi != null && t.ngay().isBefore(ngayCuoi)) || !s.getMaNhanVien().equals(t.bacSi()) || !s.getMaNhanVien().equals(t.nguoiGhi())
                        || dao.Sql.one(con, "SELECT maNhanVien FROM NhanVien WHERE maNhanVien=? AND chucVu='BAC_SI' AND conLamViec=1", t.bacSi()) == null)
                    throw new IllegalArgumentException("Kiểm tra ngày tiến trình và bác sĩ thực hiện của phiếu khám.");
                ngayCuoi = t.ngay();
            }
        }
    }

    /**
     * Tra các chỉ định còn cần tiếp tục từ kế hoạch điều trị.
     * @param s phiên đăng nhập của nhân viên
     * @param maPhieu mã phiếu khám
     * @return danh sách chỉ định dịch vụ
     */
    public static List<ChiDinhDichVu> keHoachConLai(SessionContext s,String maPhieu) {
        var pk=layPhieuCuaToi(s,maPhieu);
        var ketQua=new ArrayList<ChiDinhDichVu>();
        var cacPhieu=dao.Sql.read("""
            SELECT DISTINCT r.maPhieuKham FROM ChiTietDieuTriRang r JOIN PhieuKham p ON p.maPhieuKham=r.maPhieuKham
            WHERE p.maBenhNhan=? AND p.trangThai='HOAN_TAT' AND r.maPhieuKham<>? AND r.trangThai IN ('CHO','DANG')
              AND NOT EXISTS(SELECT 1 FROM ChiTietDieuTriRang x JOIN PhieuKham px ON px.maPhieuKham=x.maPhieuKham
                WHERE x.maKeHoach=r.maKeHoach AND (px.thoiDiemTiepNhan>p.thoiDiemTiepNhan
                OR (px.thoiDiemTiepNhan=p.thoiDiemTiepNhan AND px.maPhieuKham>p.maPhieuKham)))
            """,pk.getMaBenhNhan(),maPhieu);
        for(var row:cacPhieu.rows()) for(var d:ChiDinhDichVu_DAO.layTheoPhieu(row.getFirst())) {
            var moi=new ChiDinhDichVu(maPhieu,d.getMaDichVu());
            moi.setDichVu(d.getDichVu());moi.setDonGia(d.getDonGia());moi.setDonViTinh(d.getDonViTinh());
            for(var r:d.getChiTietRang().values()) {
                if(r.getTrangThai()!=entity.DieuTriRang.TrangThai.CHO && r.getTrangThai()!=entity.DieuTriRang.TrangThai.DANG) continue;
                String moiNhat=dao.Sql.read("SELECT TOP 1 r.maPhieuKham FROM ChiTietDieuTriRang r JOIN PhieuKham p ON p.maPhieuKham=r.maPhieuKham WHERE r.maKeHoach=? ORDER BY p.thoiDiemTiepNhan DESC,p.maPhieuKham DESC",r.getMaKeHoach()).rows().getFirst().getFirst();
                if(!moiNhat.equals(row.getFirst())) continue;
                var copy=r.saoChep();copy.getTienTrinh().clear();
                if (copy.getBuoiLieuTrinh()>0 && r.getTrangThai()==DieuTriRang.TrangThai.DANG) { copy.setBuoiLieuTrinh(copy.getBuoiLieuTrinh()+1); copy.setTrangThai(DieuTriRang.TrangThai.CHO); }moi.getChiTietRang().put(copy.getRang(),copy);
            }
            if(!moi.getChiTietRang().isEmpty()) {
                moi.setSoRang(String.join(",",moi.getChiTietRang().keySet()));moi.setSoLuong(moi.getChiTietRang().size());ketQua.add(moi);
            }
        }
        return ketQua;
    }

    /**
     * Ghi phần bổ sung vào hồ sơ đã hoàn tất kèm lý do.
     * @param s phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @param lyDo lý do
     * @param noiDung nội dung cần hiển thị hoặc lưu
     */
    public static void boSungSauHoanTat(SessionContext s, String ma, String lyDo, String noiDung) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        if (rong(lyDo) || rong(noiDung))
            throw new IllegalArgumentException(MaThongBao.BS08);
        gioiHan(lyDo, 1000);
        gioiHan(noiDung, 4000);
        Connection con = ConnectDB.getInstance().getConnection();
        synchronized (con) {
            boolean batDau = false;
            try {
                if (!con.getAutoCommit())
                    throw new IllegalStateException(MaThongBao.TB09);
                con.setAutoCommit(false);
                batDau = true;
                PhieuKham_DAO.khoaPhieu(con, ma);
                if (layPhieuCuaToi(s, ma).getTrangThai() != TrangThaiPhieuKham.HOAN_TAT)
                    throw new IllegalArgumentException(MaThongBao.TB10);
                GhiNhanKham_DAO.ghiNhatKy(con, ma, s.getMaNhanVien(), "BO_SUNG", lyDo.trim(), noiDung.trim());
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                if (batDau)
                    try {
                        con.rollback();
                    } catch (SQLException rollback) {
                        ex.addSuppressed(rollback);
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
     * Giữ tương thích API cũ; đây là số lượt khám, tuyệt đối không dùng làm số buổi của kế hoạch.
     * @param s phiên đăng nhập của nhân viên
     * @param ma mã định danh cần xử lý
     * @return số nguyên
     */
    @Deprecated
    public static int lanDieuTriThuHienTai(SessionContext s, String ma) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        return PhieuKham_DAO.demTheoBenhNhan(ma);
    }

    /**
     * Tra các lần ghi nhận điều trị trên răng được chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param benhNhan bệnh nhân
     * @param rang mã răng hoặc vị trí điều trị
     * @return danh sách ghi nhận khám
     */
    public static List<GhiNhanKham> lichSuRang(SessionContext s, String benhNhan, String rang) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        if (!laRangHopLe(rang))
            throw new IllegalArgumentException(MaThongBao.BS02);
        kiemTraBenhNhan(s,benhNhan);
        return GhiNhanKham_DAO.lichSuRang(benhNhan, rang);
    }

    /**
     * Đối chiếu vị trí răng được chọn với phạm vi áp dụng của dịch vụ.
     * @param dv dịch vụ
     * @param d chỉ định dịch vụ
     */
    public static void kiemTraPhamViDichVu(DichVu dv, ChiDinhDichVu d) {
        if (d.getChiTietRang().containsKey("") && d.getChiTietRang().size()>1) throw new IllegalArgumentException("Chọn toàn hàm hoặc các răng riêng cho cùng dịch vụ.");
        if (dv.getPhamViApDung() == DichVu.PhamViApDung.THEO_RANG && (rong(d.getSoRang())
                || d.getDsGhiNhan().stream().anyMatch(x -> x.getPhamVi() != GhiNhanKham.PhamVi.THEO_RANG)))
            throw new IllegalArgumentException(MaThongBao.VL19);
        if (dv.getPhamViApDung() == DichVu.PhamViApDung.TOAN_CANH
                && (!rong(d.getSoRang()) || d.getDsGhiNhan().stream().anyMatch(
                        x -> x.getPhamVi() != GhiNhanKham.PhamVi.HAI_HAM && x.getPhamVi() != GhiNhanKham.PhamVi.KHAC)))
            throw new IllegalArgumentException(MaThongBao.BS17);
    }

    /**
     * Kiểm tra các dòng thuốc trước khi lưu đơn.
     * @param t chi tiết cấp thuốc
     */
    public static void kiemTraThuoc(ChiTietCapThuoc t) {
        if (t == null || t.getMaThuoc() == null || t.getSoLuong() < 1)
            throw new IllegalArgumentException(MaThongBao.VL12);
        gioiHan(t.getGhiChuCapThuoc(), 300);
        gioiHan(t.getHamLuongDangDung(), 100);
        gioiHan(t.getLieuMoiLan(), 100);
        gioiHan(t.getDuongDung(), 50);
        gioiHan(t.getBuoiDung(), 100);
        gioiHan(t.getChanDoanLienQuan(), 500);
        if ((t.getSoLanNgay() != null && t.getSoLanNgay() < 1) || (t.getSoNgay() != null && t.getSoNgay() < 1))
            throw new IllegalArgumentException(MaThongBao.VL12);
    }

    /**
     * Bỏ khoảng trắng thừa và dùng null cho trường không có nội dung.
     * @param s chuỗi cần xử lý
     * @return chuỗi sau khi chuẩn hóa
     */
    private static String chuanHoa(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /**
     * Kiểm tra dữ liệu văn bản có thiếu hoặc chỉ gồm khoảng trắng.
     * @param s chuỗi cần xử lý
     * @return true nếu giá trị thiếu nội dung
     */
    private static boolean rong(String s) {
        return s == null || s.isBlank();
    }

    /**
     * Kiểm tra độ dài văn bản so với giới hạn cho phép.
     * @param s chuỗi cần xử lý
     * @param max giới hạn tối đa
     */
    static void gioiHan(String s, int max) {
        if (s != null && s.length() > max)
            throw new IllegalArgumentException(MaThongBao.BS10);
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private KhamBenh_BUS() {
    }
}
