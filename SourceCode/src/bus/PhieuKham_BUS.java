package bus;

import java.time.LocalDate;
import java.util.ArrayList;
import dao.PhieuKham_DAO;
import entity.ChucVu;
import entity.PhieuKham;
import entity.SessionContext;
import entity.TrangThaiPhieuKham;
import util.QuyenUtil;
import util.ValidateUtil;

public class PhieuKham_BUS {

    /** UC003 - lap phieu kham: ma PK + STT (BoDem) + INSERT trong 1 transaction, trang thai CHO_KHAM. */
    public static PhieuKham lapPhieuKham(SessionContext session, entity.BenhNhan benhNhan, String maBacSi,
                                         String maPhong, String lyDoKham, String maLichHen) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        if (benhNhan == null || benhNhan.getMaBenhNhan() == null) {
            throw new IllegalArgumentException(util.MaThongBao.VL05);
        }
        String lyDo = lyDoKham == null ? "" : lyDoKham.trim();
        if (lyDo.length()>500) throw new IllegalArgumentException("Lý do khám tối đa 500 ký tự.");
        LocalDate ngayKham = LocalDate.now();
        return dao.Sql.transaction(con -> {
            if (dao.Sql.one(con,"SELECT maBenhNhan FROM BenhNhan WITH(UPDLOCK,HOLDLOCK) WHERE maBenhNhan=?",benhNhan.getMaBenhNhan())==null)
                throw new IllegalArgumentException("Hồ sơ bệnh nhân không tồn tại.");
            if (dao.Sql.one(con,"SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maBenhNhan=? AND (trangThai='DANG_KHAM' OR (ngayKham=? AND trangThai='CHO_KHAM'))",
                    benhNhan.getMaBenhNhan(),ngayKham)!=null)
                throw new IllegalStateException("Bệnh nhân đã có lượt chờ khám hoặc đang khám.");
            String tenBS=dao.Sql.one(con,"""
                    SELECT n.hoTen FROM LichLam l WITH(HOLDLOCK)
                    JOIN NhanVien n WITH(HOLDLOCK) ON n.maNhanVien=l.maNhanVien
                    JOIN TaiKhoan t WITH(HOLDLOCK) ON t.maNhanVien=n.maNhanVien
                    WHERE l.ngay=? AND l.ca=? AND n.maNhanVien=? AND n.conLamViec=1
                      AND n.chucVu='BAC_SI' AND t.trangThai='HOAT_DONG'
                    """,ngayKham,TiepNhan_BUS.caLuc(java.time.LocalTime.now()),maBacSi);
            if (tenBS==null) throw new IllegalStateException("Bác sĩ không có lịch trực trong ca hiện tại.");
            String tenPhong=dao.Sql.one(con,"SELECT tenPhong FROM PhongKham WITH(HOLDLOCK) WHERE maPhong=? AND dangNhanBenh=1",maPhong);
            if (tenPhong==null) throw new IllegalStateException("Phòng đã ngừng nhận bệnh.");
            if(maLichHen!=null) {
                var lich=dao.Sql.query(con,"SELECT maBacSi,choGio FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE maLich=? AND maBenhNhan=? AND maPhieuKham IS NULL AND trangThai IN ('DA_HEN','DA_DEN') AND CAST(batDau AS date)=?",maLichHen,benhNhan.getMaBenhNhan(),ngayKham).rows();
                if(lich.isEmpty())throw new IllegalStateException("Lịch hẹn khác ngày, đã hủy hoặc đã tiếp nhận. Làm mới hồ sơ bệnh nhân.");
                if(lich.getFirst().get(1).equals("1"))throw new IllegalStateException("Lịch tái khám chưa xác nhận giờ. Cập nhật khung giờ tại Lịch hẹn trước khi lập phiếu.");
                if(!lich.getFirst().get(0).equals(maBacSi))throw new IllegalStateException("Bác sĩ tiếp nhận phải khớp lịch hẹn. Cập nhật bác sĩ tại Lịch hẹn trước khi đổi người khám.");
            }
            var bacSi=new entity.NhanVien(maBacSi);
            bacSi.setHoTen(tenBS);
            var phong=new entity.PhongKham(maPhong,tenPhong,true);
            String maPK;
            do { maPK = dao.BoDem_DAO.layMaMoi(con, "PK", ngayKham); }
            while (PhieuKham_DAO.tonTaiMa(con, maPK));
            int stt;
            do { stt = dao.BoDem_DAO.laySoThuTuTiepTheo(con, ngayKham, maPhong); }
            while (PhieuKham_DAO.tonTaiSoThuTu(con, ngayKham, maPhong, stt));
            PhieuKham pk = new PhieuKham();
            pk.setMaPhieuKham(maPK);
            pk.setNgayKham(ngayKham);
            pk.setSoThuTu(stt);
            pk.setLyDoKham(lyDo);
            pk.setTrangThai(TrangThaiPhieuKham.CHO_KHAM);
            pk.setBenhNhan(benhNhan);        // dung doi tuong co san (P2-1)
            pk.setNhanVien(bacSi);
            pk.setPhong(phong);
            // Gắn phí khám đã nộp theo luồng cũ để DV0001 được đối trừ đúng một lần.
            pk.setMaHoaDonPhiKham(dao.Sql.one(con,"""
                SELECT TOP 1 h.maHoaDon FROM HoaDon h WITH(UPDLOCK,HOLDLOCK)
                WHERE h.maBenhNhan=? AND h.daThanhToan=1 AND h.maPhieuKham IS NULL
                  AND EXISTS(SELECT 1 FROM ChiTietHoaDon d WHERE d.maHoaDon=h.maHoaDon AND d.maDichVu='DV0001')
                  AND NOT EXISTS(SELECT 1 FROM PhieuKham p WHERE p.maHoaDonPhiKham=h.maHoaDon)
                ORDER BY h.ngayThu DESC,h.maHoaDon DESC
                """,benhNhan.getMaBenhNhan()));
            PhieuKham_DAO.themPhieuKham(con, pk);
            dao.Sql.update(con,"UPDATE PhieuKham SET maLeTan=? WHERE maPhieuKham=?",session.getMaNhanVien(),maPK);
            if (maLichHen != null && dao.Sql.update(con, "UPDATE LichHen SET trangThai='DA_DEN',maPhieuKham=? "
                    + "WHERE maLich=? AND maBenhNhan=? AND maPhieuKham IS NULL AND trangThai IN ('DA_HEN','DA_DEN') AND CAST(batDau AS date)=?",
                    maPK,maLichHen,benhNhan.getMaBenhNhan(),ngayKham)!=1)
                throw new IllegalStateException("Lịch hẹn khác ngày, đã thay đổi hoặc đã tiếp nhận.");
            return pk;
        });
    }

    /** Lich su kham toan he thong (man hinh Lich su kham — BAC_SI). */
    public static java.util.List<PhieuKham> layToanBoLichSu(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        return PhieuKham_DAO.layToanBoLichSu(session.getMaNhanVien());
    }

    /** (Gop y GV 2/5) Lich su kham theo khoang ngay + gioi han — khong tai toan bo. */
    public static java.util.List<PhieuKham> layLichSuKhoang(SessionContext session, LocalDate tu,
                                                            LocalDate den, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI, ChucVu.QUAN_LY, ChucVu.LE_TAN);
        return PhieuKham_DAO.layLichSuKhoang(tu, den, gioiHan,session.getChucVu()==ChucVu.BAC_SI?session.getMaNhanVien():null);
    }

    /** (Gop y GV P1-7) Nhu layLichSuKhoang nhung kem "lan dieu tri thu N" cua tung benh nhan. */
    public static java.util.List<PhieuKham> layLichSuKhoangLanThu(SessionContext session, LocalDate tu,
                                                                  LocalDate den, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI, ChucVu.QUAN_LY, ChucVu.LE_TAN);
        return PhieuKham_DAO.layLichSuKhoangLanThu(tu, den, gioiHan,session.getChucVu()==ChucVu.BAC_SI?session.getMaNhanVien():null);
    }

    /** (Gop y GV P1-7) Chi dinh dich vu (kem so rang FDI) cua mot luot kham — dung cho popup lich su. */
    public static java.util.List<entity.ChiDinhDichVu> layChiDinhTheoPhieu(SessionContext session,
                                                                           String maPhieuKham) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI, ChucVu.QUAN_LY, ChucVu.LE_TAN);
        if(session.getChucVu()==ChucVu.BAC_SI) KhamBenh_BUS.kiemTraLichSu(session,maPhieuKham);
        return PhieuKham_DAO.layPhieuKhamTheoMa(maPhieuKham) == null
                ? java.util.List.of()
                : dao.ChiDinhDichVu_DAO.layTheoPhieu(maPhieuKham);
    }

    /** Phieu hoan tat co dich vu phat sinh, chua thanh toan (LE_TAN). */
    public static java.util.List<PhieuKham> layPhieuHoanTatChuaThanhToan(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        return PhieuKham_DAO.layPhieuHoanTatChuaThanhToan();
    }

    /** (Báo cáo — UC008) Thống kê lượt khám theo phòng trong khoảng ngày. */
    public static java.util.List<Object[]> thongKeTheoPhong(SessionContext session, LocalDate tu, LocalDate den) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return PhieuKham_DAO.thongKeTheoPhong(tu, den);
    }

    /** (Tối ưu UX lễ tân) Số phiếu đang chờ/đang khám HÔM NAY của bác sĩ — gợi ý bác sĩ ít chờ nhất. */
    public static int soPhieuDangChoCuaBacSi(SessionContext session, String maBacSi) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY, ChucVu.BAC_SI);
        return PhieuKham_DAO.layDanhSachTheoBacSi(maBacSi, LocalDate.now()).size();
    }

    /** (Quầy hôm nay — tile SoDoPhong N11) Lượt khám của một phòng trong ngày theo trạng thái. */
    public static java.util.List<PhieuKham> layDanhSachTheoNgayVaPhong(SessionContext session,
            LocalDate ngay, String maPhong, TrangThaiPhieuKham trangThai) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY, ChucVu.BAC_SI);
        var ds = PhieuKham_DAO.layDanhSachTheoNgayVaPhong(ngay, maPhong, trangThai);
        return session.getChucVu()==ChucVu.BAC_SI ? ds.stream().filter(p->p.getMaNhanVien().equals(session.getMaNhanVien())).toList() : ds;
    }

    private static void rollback(java.sql.Connection con) {
        try {
            con.rollback();
            con.setAutoCommit(true);
        } catch (java.sql.SQLException ignored) { }
    }

    private PhieuKham_BUS() { }
}
