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

/** Lập phiếu, cấp số theo phòng và quản lý lượt chờ khám. */
public class PhieuKham_BUS {

    /**
     * Cấp mã phiếu và số thứ tự theo phòng rồi ghi phiếu chờ khám trong cùng giao dịch.
     * @param session phiên đăng nhập của nhân viên
     * @param benhNhan bệnh nhân
     * @param maBacSi mã bác sĩ
     * @param maPhong mã phòng
     * @param lyDoKham lý do khám
     * @param maLichHen mã lịch hẹn liên kết, có thể để trống khi tiếp nhận trực tiếp
     * @return phiếu khám
     */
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
            // Khóa hồ sơ trước khi kiểm tra lượt chờ để hai quầy không tiếp nhận trùng bệnh nhân.
            if (dao.Sql.one(con,"SELECT maBenhNhan FROM BenhNhan WITH(UPDLOCK,HOLDLOCK) WHERE maBenhNhan=?",benhNhan.getMaBenhNhan())==null)
                throw new IllegalArgumentException("Hồ sơ bệnh nhân không tồn tại.");
            if (dao.Sql.one(con,"SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maBenhNhan=? AND ngayKham=? AND trangThai IN ('DANG_KHAM','CHO_KHAM')",
                    benhNhan.getMaBenhNhan(),ngayKham)!=null)
                throw new IllegalStateException("Bệnh nhân đã có lượt chờ khám hoặc đang khám.");
            String caHienTai = TiepNhan_BUS.caLuc(java.time.LocalTime.now());
            var caRows = dao.Sql.query(con,"""
                    SELECT n.hoTen, COALESCE(l.maPhong,(SELECT MIN(maPhong) FROM PhongKham WHERE maBacSi=n.maNhanVien AND dangNhanBenh=1))
                    FROM LichLam l WITH(HOLDLOCK)
                    JOIN NhanVien n WITH(HOLDLOCK) ON n.maNhanVien=l.maNhanVien
                    JOIN TaiKhoan t WITH(HOLDLOCK) ON t.maNhanVien=n.maNhanVien
                    WHERE l.ngay=? AND l.ca=? AND n.maNhanVien=? AND n.conLamViec=1
                      AND n.chucVu='BAC_SI' AND t.trangThai='HOAT_DONG'
                    """,ngayKham,caHienTai,maBacSi).rows();
            if (caRows.isEmpty()) throw new IllegalStateException("Bác sĩ không có lịch trực trong ca hiện tại.");
            String tenBS = caRows.getFirst().get(0);
            // Dùng phòng theo ca trực nếu biểu mẫu chưa chỉ định phòng.
            String phongResolved = (maPhong == null || maPhong.isBlank()) ? caRows.getFirst().get(1) : maPhong;
            if (phongResolved == null || phongResolved.isBlank())
                throw new IllegalStateException("Bác sĩ chưa được phân phòng trực cho ca " + caHienTai + ". Quản lý cần gán phòng ở Lịch làm việc.");
            String tenPhong=dao.Sql.one(con,"SELECT tenPhong FROM PhongKham WITH(HOLDLOCK) WHERE maPhong=? AND dangNhanBenh=1",phongResolved);
            if (tenPhong==null) throw new IllegalStateException("Phòng đã ngừng nhận bệnh.");
            if(maLichHen!=null) {
                var lich=dao.Sql.query(con,"SELECT maBacSi,choGio FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE maLich=? AND maBenhNhan=? AND maPhieuKham IS NULL AND trangThai IN ('DA_HEN','DA_DEN') AND CAST(batDau AS date)=?",maLichHen,benhNhan.getMaBenhNhan(),ngayKham).rows();
                if(lich.isEmpty())throw new IllegalStateException("Lịch hẹn khác ngày, đã hủy hoặc đã tiếp nhận. Làm mới hồ sơ bệnh nhân.");
                if(lich.getFirst().get(1).equals("1"))throw new IllegalStateException("Lịch tái khám chưa xác nhận giờ. Cập nhật khung giờ tại Lịch hẹn trước khi lập phiếu.");
                if(!lich.getFirst().get(0).equals(maBacSi))throw new IllegalStateException("Bác sĩ tiếp nhận phải khớp lịch hẹn. Cập nhật bác sĩ tại Lịch hẹn trước khi đổi người khám.");
            }
            var bacSi=new entity.NhanVien(maBacSi);
            bacSi.setHoTen(tenBS);
            var phong=new entity.PhongKham(phongResolved,tenPhong,true);
            String maPK;
            do { maPK = dao.BoDem_DAO.layMaMoi(con, "PK", ngayKham); }
            while (PhieuKham_DAO.tonTaiMa(con, maPK));
            int stt;
            do { stt = dao.BoDem_DAO.laySoThuTuTiepTheo(con, ngayKham, phongResolved); }
            while (PhieuKham_DAO.tonTaiSoThuTu(con, ngayKham, phongResolved, stt));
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
            // Chỉ gắn phiếu với lịch hẹn còn trống trong chính giao dịch tiếp nhận.
            if (maLichHen != null && dao.Sql.update(con, "UPDATE LichHen SET trangThai='DA_DEN',maPhieuKham=? "
                    + "WHERE maLich=? AND maBenhNhan=? AND maPhieuKham IS NULL AND trangThai IN ('DA_HEN','DA_DEN') AND CAST(batDau AS date)=?",
                    maPK,maLichHen,benhNhan.getMaBenhNhan(),ngayKham)!=1)
                throw new IllegalStateException("Lịch hẹn khác ngày, đã thay đổi hoặc đã tiếp nhận.");
            return pk;
        });
    }

    /**
     * Hủy lượt chờ khám (chỉ áp dụng cho phiếu CHO_KHAM trong ngày, chưa khám, chưa có hóa đơn) và ghi Nhật ký nghiệp vụ.
     * @param session phiên đăng nhập của nhân viên
     * @param maPhieuKham mã phiếu khám
     * @param lyDo lý do
     */
    public static void huyChoKham(SessionContext session, String maPhieuKham, String lyDo) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        if (maPhieuKham == null || maPhieuKham.isBlank()) throw new IllegalArgumentException("Chọn phiếu chờ khám cần hủy.");
        String reason = lyDo == null ? "" : lyDo.trim();
        if (reason.isBlank()) throw new IllegalArgumentException("Nhập lý do hủy lượt chờ khám.");
        if (reason.length() > 500) throw new IllegalArgumentException("Lý do tối đa 500 ký tự.");
        LocalDate homNay = LocalDate.now();
        dao.Sql.transaction(con -> {
            var rows = dao.Sql.query(con, """
                SELECT p.trangThai, p.ngayKham, p.maBenhNhan, b.hoTen, p.maNhanVien, n.hoTen, p.maPhong, p.soThuTu
                FROM PhieuKham p WITH(UPDLOCK,HOLDLOCK)
                JOIN BenhNhan b ON b.maBenhNhan=p.maBenhNhan
                JOIN NhanVien n ON n.maNhanVien=p.maNhanVien
                WHERE p.maPhieuKham=?
                """, maPhieuKham).rows();
            if (rows.isEmpty()) throw new IllegalArgumentException("Phiếu khám không còn tồn tại.");
            var r = rows.getFirst();
            if (!"CHO_KHAM".equals(r.get(0)))
                throw new IllegalStateException("Chỉ được hủy phiếu đang ở trạng thái Chờ khám (chưa vào khám).");
            if (!homNay.toString().equals(r.get(1)))
                throw new IllegalStateException("Chỉ được hủy phiếu chờ khám của ngày hôm nay.");
            if (dao.Sql.one(con, "SELECT TOP 1 maHoaDon FROM HoaDon WHERE maPhieuKham=?", maPhieuKham) != null
                    || dao.Sql.one(con, "SELECT TOP 1 maDichVu FROM ChiDinhDichVu WHERE maPhieuKham=?", maPhieuKham) != null
                    || dao.Sql.one(con, "SELECT TOP 1 maGhiNhan FROM GhiNhanKham WHERE maPhieuKham=?", maPhieuKham) != null
                    || dao.Sql.one(con, "SELECT TOP 1 maThuoc FROM ChiTietCapThuoc WHERE maPhieuKham=?", maPhieuKham) != null)
                throw new IllegalStateException("Phiếu đã phát sinh dữ liệu chuyên môn/hóa đơn, không thể hủy.");
            dao.Sql.update(con, "UPDATE LichHen SET maPhieuKham=NULL WHERE maPhieuKham=?", maPhieuKham);
            String chiTiet = String.format("Hủy phiếu %s · BN %s (%s) · BS %s · Phòng %s · STT %s",
                    maPhieuKham, r.get(3), r.get(2), r.get(5), r.get(6), r.get(7));
            dao.Sql.update(con, """
                INSERT INTO NhatKyNghiepVu(maNhanVienThucHien, loaiNghiepVu, doiTuong, chiTiet, lyDo)
                VALUES(?, 'HUY_PHIEU_CHO', ?, ?, ?)
                """, session.getMaNhanVien(), maPhieuKham, chiTiet, reason);
            if (dao.Sql.update(con, "DELETE FROM PhieuKham WHERE maPhieuKham=? AND trangThai='CHO_KHAM'", maPhieuKham) != 1)
                throw new IllegalStateException("Phiếu vừa đổi trạng thái, không thể hủy.");
            return null;
        });
    }

    /**
     * Hủy lượt chờ khám của bệnh nhân.
     * @param session phiên đăng nhập của nhân viên
     * @param maBenhNhan mã bệnh nhân
     * @param lyDo lý do
     */
    public static void huyChoKhamCuaBenhNhan(SessionContext session, String maBenhNhan, String lyDo) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        String maPK = dao.Sql.transaction(con -> dao.Sql.one(con,
                "SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maBenhNhan=? AND ngayKham=? AND trangThai='CHO_KHAM' ORDER BY maPhieuKham DESC",
                maBenhNhan, LocalDate.now()));
        if (maPK == null) throw new IllegalStateException("Bệnh nhân không có phiếu Chờ khám nào trong hôm nay.");
        huyChoKham(session, maPK, lyDo);
    }

    /**
     * Tra lịch sử phiếu khám trên toàn hệ thống cho màn hình của bác sĩ.
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách phiếu khám
     */
    public static java.util.List<PhieuKham> layToanBoLichSu(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI);
        return PhieuKham_DAO.layToanBoLichSu(session.getMaNhanVien());
    }

    /**
     * Tra lịch sử theo khoảng ngày và giới hạn số dòng trả về.
     * @param session phiên đăng nhập của nhân viên
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param gioiHan số kết quả tối đa
     * @return danh sách phiếu khám
     */
    public static java.util.List<PhieuKham> layLichSuKhoang(SessionContext session, LocalDate tu,
                                                            LocalDate den, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI, ChucVu.QUAN_LY, ChucVu.LE_TAN);
        return PhieuKham_DAO.layLichSuKhoang(tu, den, gioiHan,session.getChucVu()==ChucVu.BAC_SI?session.getMaNhanVien():null);
    }

    /**
     * Tra lịch sử trong khoảng ngày, kèm số lần điều trị của từng bệnh nhân.
     * @param session phiên đăng nhập của nhân viên
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param gioiHan số kết quả tối đa
     * @return danh sách phiếu khám
     */
    public static java.util.List<PhieuKham> layLichSuKhoangLanThu(SessionContext session, LocalDate tu,
                                                                  LocalDate den, int gioiHan) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI, ChucVu.QUAN_LY, ChucVu.LE_TAN);
        return PhieuKham_DAO.layLichSuKhoangLanThu(tu, den, gioiHan,session.getChucVu()==ChucVu.BAC_SI?session.getMaNhanVien():null);
    }

    /**
     * Tra dịch vụ chỉ định và vị trí răng của lượt khám.
     * @param session phiên đăng nhập của nhân viên
     * @param maPhieuKham mã phiếu khám
     * @return danh sách chỉ định dịch vụ
     */
    public static java.util.List<entity.ChiDinhDichVu> layChiDinhTheoPhieu(SessionContext session,
                                                                           String maPhieuKham) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.BAC_SI, ChucVu.QUAN_LY, ChucVu.LE_TAN);
        if(session.getChucVu()==ChucVu.BAC_SI) KhamBenh_BUS.kiemTraLichSu(session,maPhieuKham);
        return PhieuKham_DAO.layPhieuKhamTheoMa(maPhieuKham) == null
                ? java.util.List.of()
                : dao.ChiDinhDichVu_DAO.layTheoPhieu(maPhieuKham);
    }

    /**
     * Tra các phiếu đã hoàn tất có dịch vụ cần thanh toán tại quầy.
     * @param session phiên đăng nhập của nhân viên
     * @return danh sách phiếu khám
     */
    public static java.util.List<PhieuKham> layPhieuHoanTatChuaThanhToan(SessionContext session) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN);
        return PhieuKham_DAO.layPhieuHoanTatChuaThanhToan();
    }

    /**
     * Đếm phiếu theo phòng và trạng thái trong khoảng ngày.
     * @param session phiên đăng nhập của nhân viên
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @return mỗi dòng gồm tên phòng kèm mã, số lượt chờ, đang khám, hoàn tất và tổng số lượt
     */
    public static java.util.List<Object[]> thongKeTheoPhong(SessionContext session, LocalDate tu, LocalDate den) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.QUAN_LY);
        return PhieuKham_DAO.thongKeTheoPhong(tu, den);
    }

    /**
     * (Tối ưu UX lễ tân) Số phiếu đang chờ/đang khám HÔM NAY của bác sĩ — gợi ý bác sĩ ít chờ nhất.
     * @param session phiên đăng nhập của nhân viên
     * @param maBacSi mã bác sĩ
     * @return số lượt đang chờ bác sĩ
     */
    public static int soPhieuDangChoCuaBacSi(SessionContext session, String maBacSi) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY, ChucVu.BAC_SI);
        return PhieuKham_DAO.layDanhSachTheoBacSi(maBacSi, LocalDate.now()).size();
    }

    /**
     * (Quầy hôm nay — tile SoDoPhong N11) Lượt khám của một phòng trong ngày theo trạng thái.
     * @param session phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @param maPhong mã phòng
     * @param trangThai trạng thái nghiệp vụ
     * @return danh sách phiếu khám
     */
    public static java.util.List<PhieuKham> layDanhSachTheoNgayVaPhong(SessionContext session,
            LocalDate ngay, String maPhong, TrangThaiPhieuKham trangThai) {
        QuyenUtil.kiemTraQuyen(session, ChucVu.LE_TAN, ChucVu.QUAN_LY, ChucVu.BAC_SI);
        var ds = PhieuKham_DAO.layDanhSachTheoNgayVaPhong(ngay, maPhong, trangThai);
        return session.getChucVu()==ChucVu.BAC_SI ? ds.stream().filter(p->p.getMaNhanVien().equals(session.getMaNhanVien())).toList() : ds;
    }

    /**
     * Hoàn tác các thay đổi chưa xác nhận trên kết nối.
     * @param con kết nối JDBC đang dùng
     */
    private static void rollback(java.sql.Connection con) {
        try {
            con.rollback();
            con.setAutoCommit(true);
        } catch (java.sql.SQLException ignored) { }
    }

    /** Dùng lớp qua các thành viên tĩnh. */
    private PhieuKham_BUS() { }
}
