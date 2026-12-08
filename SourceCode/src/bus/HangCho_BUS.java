package bus;

import dao.PhieuKham_DAO;
import dao.PhongKham_DAO;
import dao.Sql;
import entity.ChucVu;
import entity.SessionContext;
import entity.TrangThaiPhieuKham;
import java.time.LocalDate;
import util.QuyenUtil;

/** Chuyển lượt đang chờ vào khám cho bác sĩ phụ trách. */
public final class HangCho_BUS {
    /** Dùng lớp qua các thành viên tĩnh. */
    private HangCho_BUS() {}

    /**
     * Kiểm tra phiếu thuộc bác sĩ và chuyển bệnh nhân đang chờ vào khám.
     * @param s phiên đăng nhập của nhân viên
     * @param phieu mã phiếu khám
     */
    public static void tiepNhanVaoKham(SessionContext s,String phieu) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.BAC_SI);
        Sql.transaction(c->{
            // Giữ khóa bác sĩ khi nhận lượt để hai cửa sổ không đồng thời mở hai phiếu khám.
            Sql.one(c,"SELECT maNhanVien FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=?",s.getMaNhanVien());
            if (Sql.one(c,"SELECT l.maNhanVien FROM LichLam l WITH(HOLDLOCK) JOIN NhanVien n ON n.maNhanVien=l.maNhanVien JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE l.maNhanVien=? AND l.ngay=? AND l.ca=? AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'",
                    s.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(java.time.LocalTime.now()))==null)
                throw new IllegalStateException("Bạn chưa được phân ca làm việc hiện tại. Liên hệ quản lý xếp ca trước khi nhận khám.");
            var phieuInfo = Sql.query(c, "SELECT maPhong, ngayKham, trangThai FROM PhieuKham WHERE maPhieuKham=? AND maNhanVien=?",
                    phieu, s.getMaNhanVien()).rows();
            if (phieuInfo.isEmpty()) throw new IllegalArgumentException("Phiếu không còn trong hàng chờ của bác sĩ.");
            LocalDate ngayPhieu = LocalDate.parse(phieuInfo.getFirst().get(1));
            if (ngayPhieu.isBefore(LocalDate.now()))
                throw new IllegalStateException("Không thể khám bệnh nhân của ngày quá khứ (" + util.FormatUtil.ngay(ngayPhieu) + ").");
            if (!ngayPhieu.equals(LocalDate.now()) || !"CHO_KHAM".equals(phieuInfo.getFirst().get(2)))
                throw new IllegalArgumentException("Phiếu không còn trong hàng chờ hôm nay của bác sĩ.");
            String phong = phieuInfo.getFirst().get(0);
            String dau = Sql.one(c, "SELECT TOP 1 maPhieuKham FROM PhieuKham WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=? AND ngayKham=? AND trangThai='CHO_KHAM' ORDER BY thoiDiemTiepNhan,maPhieuKham", s.getMaNhanVien(), LocalDate.now());
            if (!phieu.equals(dau)) throw new IllegalArgumentException("Mời bệnh nhân đầu hàng chờ trước. Phiếu tiếp theo " + dau);
            PhongKham_DAO.khoaPhong(c,phong);
            if(PhieuKham_DAO.coPhieuDangKham(c,phong) || Sql.one(c,"SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maNhanVien=? AND ngayKham=? AND trangThai='DANG_KHAM'",s.getMaNhanVien(),LocalDate.now())!=null)
                throw new IllegalStateException("Bác sĩ hoặc ghế đang có bệnh nhân.");
            if(PhieuKham_DAO.capNhatTrangThai(c,phieu,TrangThaiPhieuKham.DANG_KHAM,TrangThaiPhieuKham.CHO_KHAM)!=1)
                throw new IllegalStateException("Phiếu vừa đổi trạng thái.");
            return null;
        });
    }
}
