package bus;

import dao.BoDem_DAO;
import dao.Sql;
import entity.*;
import util.QuyenUtil;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;

/** Điều phối ca trực, lịch hẹn và các khoản thu chi của phòng khám. */
public final class DieuHanh_BUS {
    /** Dùng lớp qua các thành viên tĩnh. */
    private DieuHanh_BUS() {}
    /**
     * Yêu cầu quyền quản lý cho thao tác điều hành.
     * @param s phiên đăng nhập của nhân viên
     */
    private static void quanLy(SessionContext s) { QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY); }
    /**
     * Yêu cầu quyền lễ tân cho thao tác tại quầy.
     * @param s phiên đăng nhập của nhân viên
     */
    private static void leTan(SessionContext s) { QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN); }
    /**
     * Liệt kê nhân viên để chọn khi phân công hoặc đặt lịch.
     * @param s phiên đăng nhập của nhân viên
     * @param nhaSi nha sĩ
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid nhanVien(SessionContext s,boolean nhaSi) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read("""
            SELECT n.maNhanVien [Mã],n.hoTen [Họ tên],n.chuyenKhoa [Chuyên khoa],n.chucVu [Vai trò]
            FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien
            WHERE n.conLamViec=1 AND t.trangThai='HOAT_DONG' AND n.chucVu IN ('BAC_SI','LE_TAN') AND (?=0 OR n.chucVu='BAC_SI')
            ORDER BY CASE n.chucVu WHEN 'BAC_SI' THEN 0 ELSE 1 END, n.hoTen
            """,nhaSi?1:0);
    }
    /**
     * Cập nhật chuyên khoa của nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param nv mã nhân viên
     * @param ck chuyên khoa
     */
    public static void chuyenKhoa(SessionContext s,String nv,String ck) {
        quanLy(s);
        if(Sql.transaction(c->Sql.update(c,"UPDATE NhanVien SET chuyenKhoa=? WHERE maNhanVien=? AND chucVu='BAC_SI'",ck,nv))!=1)
            throw new IllegalArgumentException("Chọn nha sĩ.");
    }
    /**
     * Tra lịch làm việc của nhân viên theo ngày.
     * @param s phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid lichLam(SessionContext s,LocalDate ngay) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.BAC_SI,ChucVu.QUAN_LY);
        LocalDate dau=ngay.with(java.time.DayOfWeek.MONDAY);
        return Sql.read("""
            SELECT l.ngay [Ngày],l.ca [Ca],n.hoTen [Nhân viên],l.maPhong [Phòng],l.ghiChu [Ghi chú],
                   l.maNhanVien,n.chucVu,COALESCE(p.tenPhong,N'') [Tên phòng]
            FROM LichLam l JOIN NhanVien n ON n.maNhanVien=l.maNhanVien
            LEFT JOIN PhongKham p ON p.maPhong=l.maPhong
            WHERE (?=1 OR l.maNhanVien=?) AND n.chucVu IN ('BAC_SI','LE_TAN','QUAN_LY') AND ngay BETWEEN ? AND ?
            ORDER BY ngay,ca,CASE n.chucVu WHEN 'BAC_SI' THEN 0 WHEN 'LE_TAN' THEN 1 ELSE 2 END,hoTen
            """,s.getChucVu()==ChucVu.QUAN_LY?1:0,s.getMaNhanVien(),dau,dau.plusDays(6));
    }
    /**
     * Xác định ca trực đã kết thúc theo ngày và giờ hiện tại.
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @return true nếu ca được xét đã kết thúc
     */
    public static boolean caDaQua(LocalDate ngay,String ca) {
        if(ngay==null) return true;
        LocalDate homNay=LocalDate.now();
        if(ngay.isBefore(homNay)) return true;
        if(ngay.isAfter(homNay)) return false;
        int gio=LocalTime.now().getHour();
        return ("Sáng".equals(ca)&&gio>=12)||("Chiều".equals(ca)&&gio>=18);
    }
    /**
     * Phân công nhân viên làm việc vào ngày và ca đã chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param nv mã nhân viên
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @param note ghi chú
     */
    public static void xepCa(SessionContext s,String nv,LocalDate ngay,String ca,String note) {
        xepCa(s,nv,ngay,ca,note,null);
    }
    /**
     * Liệt kê phòng để phân công trực trong ca đã chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid phongPhanCa(SessionContext s,LocalDate ngay,String ca) {
        quanLy(s);
        return Sql.read("""
            SELECT p.maPhong,
                   CONCAT(p.tenPhong, N' — ',
                          COALESCE(N'Đã xếp: ' + (SELECT TOP 1 n.hoTen
                                                  FROM LichLam l JOIN NhanVien n ON n.maNhanVien=l.maNhanVien
                                                  WHERE l.ngay=? AND l.ca=? AND l.maPhong=p.maPhong),
                                   N'Trống ca này')),
                   CASE WHEN EXISTS (SELECT 1 FROM LichLam l WHERE l.ngay=? AND l.ca=? AND l.maPhong=p.maPhong) THEN '1' ELSE '0' END
            FROM PhongKham p
            WHERE p.dangNhanBenh=1
            ORDER BY p.maPhong
            """,ngay,ca,ngay,ca);
    }
    /**
     * Phân công nhân viên làm việc vào ngày và ca đã chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param nv mã nhân viên
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @param note ghi chú
     * @param phong mã phòng khám
     */
    public static void xepCa(SessionContext s,String nv,LocalDate ngay,String ca,String note,String phong) {
        quanLy(s);
        if(!Set.of("Sáng","Chiều","Tối").contains(ca)) throw new IllegalArgumentException("Chọn ca làm việc.");
        if(caDaQua(ngay,ca)) throw new IllegalArgumentException("Không thể phân ca cho thời gian đã qua.");
        Sql.transaction(c-> {
            if(Sql.one(c,"SELECT 1 FROM LichLam WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=? AND ngay=? AND ca=?",nv,ngay,ca)!=null)
                throw new IllegalArgumentException("Nhân viên đã được xếp ca này.");
            String role=Sql.one(c,"SELECT chucVu FROM NhanVien WHERE maNhanVien=? AND conLamViec=1 AND chucVu IN ('BAC_SI','LE_TAN')",nv);
            if(role==null) throw new IllegalArgumentException("Chỉ phân ca cho Bác sĩ hoặc Lễ tân đang làm việc.");
            String resolvedPhong = null;
            if ("BAC_SI".equals(role)) {
                String candidate = (phong == null || phong.isBlank())
                        ? Sql.one(c, "SELECT MIN(maPhong) FROM PhongKham WHERE maBacSi=? AND dangNhanBenh=1", nv)
                        : phong;
                resolvedPhong = (candidate == null || candidate.isBlank()) ? null : candidate;
                if (resolvedPhong != null) {
                    if (Sql.one(c, "SELECT 1 FROM PhongKham WHERE maPhong=? AND dangNhanBenh=1", resolvedPhong) == null)
                        throw new IllegalArgumentException("Phòng trực không tồn tại hoặc đã ngừng nhận bệnh.");
                    String trung = Sql.one(c, "SELECT n.hoTen FROM LichLam l WITH(UPDLOCK,HOLDLOCK) JOIN NhanVien n ON n.maNhanVien=l.maNhanVien WHERE l.ngay=? AND l.ca=? AND l.maPhong=?", ngay, ca, resolvedPhong);
                    if (trung != null)
                        throw new IllegalArgumentException("Phòng " + resolvedPhong + " đã được xếp cho " + trung + " trong ca " + ca + ".");
                }
            }
            Sql.update(c,"INSERT LichLam(maNhanVien,ngay,ca,ghiChu,maPhong) VALUES(?,?,?,?,?)",nv,ngay,ca,note,resolvedPhong); return null;
        });
    }
    /**
     * Gỡ ca trực đã chọn khỏi lịch làm việc của nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param nv mã nhân viên
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     */
    public static void xoaCa(SessionContext s,String nv,LocalDate ngay,String ca) {
        quanLy(s);
        if(nv==null||nv.isBlank()||!Set.of("Sáng","Chiều","Tối").contains(ca)) throw new IllegalArgumentException("Chọn ca cần xóa.");
        if(caDaQua(ngay,ca)) throw new IllegalArgumentException("Không thể xóa ca đã qua.");
        Sql.transaction(c-> {
            if(Sql.update(c,"DELETE FROM LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",nv,ngay,ca)!=1)
                throw new IllegalArgumentException("Không tìm thấy ca làm việc để xóa.");
            return null;
        });
    }
    /**
     * Thống kê phòng, phiếu và lịch hẹn bị ảnh hưởng khi thay bác sĩ.
     * @param maPhong mã phòng
     * @param tenPhong tên phòng
     * @param soPhieuCho số phiếu chờ
     * @param soPhieuDangKham số phiếu đang khám
     * @param soLichHen số lịch hẹn
     */
    public record XemTruocThayCa(String maPhong, String tenPhong, int soPhieuCho, int soPhieuDangKham, int soLichHen) {}
    /**
     * Các lượt khám và lịch hẹn đã chuyển hoặc cần xác nhận sau khi thay ca.
     * @param bsCu mã bác sĩ trước khi thay ca
     * @param tenBsCu tên bác sĩ bàn giao
     * @param bsMoi mã bác sĩ nhận thay ca
     * @param tenBsMoi tên bác sĩ nhận ca
     * @param maPhong mã phòng
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @param soPhieuCho số phiếu chờ
     * @param soPhieuDangKham số phiếu đang khám
     * @param soLichHenChuyen số lịch hẹn chuyển
     * @param lichHenCanXacNhan lịch hẹn cần xác nhận lại sau khi thay ca
     * @param lichHenTrungGio lịch hẹn trùng giờ
     */
    public record KetQuaThayCa(String bsCu, String tenBsCu, String bsMoi, String tenBsMoi, String maPhong, LocalDate ngay,
                               String ca, int soPhieuCho, int soPhieuDangKham, int soLichHenChuyen,
                               List<String> lichHenCanXacNhan, List<String> lichHenTrungGio) {}

    /**
     * Xác định thời điểm bắt đầu và kết thúc của ca.
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @return mảng ngày giờ
     */
    private static LocalDateTime[] khungGioCa(LocalDate ngay, String ca) {
        return switch (ca) {
            case "Sáng" -> new LocalDateTime[]{ngay.atStartOfDay(), ngay.atTime(12, 0)};
            case "Chiều" -> new LocalDateTime[]{ngay.atTime(12, 0), ngay.atTime(18, 0)};
            default -> new LocalDateTime[]{ngay.atTime(18, 0), ngay.plusDays(1).atStartOfDay()};
        };
    }

    /**
     * Đếm phiếu và lịch hẹn sẽ bị ảnh hưởng nếu thay bác sĩ trực.
     * @param s phiên đăng nhập của nhân viên
     * @param bsCu mã bác sĩ trước khi thay ca
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @return xem trước thay ca
     */
    public static XemTruocThayCa xemTruocThayCa(SessionContext s, String bsCu, LocalDate ngay, String ca) {
        quanLy(s);
        var info = Sql.read("""
            SELECT COALESCE(l.maPhong, ''), COALESCE(p.tenPhong, N'')
            FROM LichLam l LEFT JOIN PhongKham p ON p.maPhong=l.maPhong
            WHERE l.maNhanVien=? AND l.ngay=? AND l.ca=?
            """, bsCu, ngay, ca).rows();
        if (info.isEmpty()) throw new IllegalArgumentException("Không tìm thấy ca trực cần thay.");
        String maPhong = info.getFirst().get(0);
        String tenPhong = info.getFirst().get(1);
        int cho = Integer.parseInt(Sql.read(
                "SELECT COUNT(*) FROM PhieuKham WHERE maNhanVien=? AND ngayKham=? AND trangThai='CHO_KHAM' AND (?='' OR maPhong=?)",
                bsCu, ngay, maPhong, maPhong).rows().getFirst().getFirst());
        int dang = Integer.parseInt(Sql.read(
                "SELECT COUNT(*) FROM PhieuKham WHERE maNhanVien=? AND ngayKham=? AND trangThai='DANG_KHAM' AND (?='' OR maPhong=?)",
                bsCu, ngay, maPhong, maPhong).rows().getFirst().getFirst());
        var khung = khungGioCa(ngay, ca);
        int hen = Integer.parseInt(Sql.read("""
            SELECT COUNT(*) FROM LichHen
            WHERE maBacSi=? AND maPhieuKham IS NULL AND trangThai IN ('DA_HEN','DA_DEN')
              AND batDau>=? AND batDau<?
            """, bsCu, khung[0], khung[1]).rows().getFirst().getFirst());
        return new XemTruocThayCa(maPhong, tenPhong, cho, dang, hen);
    }

    /**
     * Thay ca bác sĩ đột xuất trong 1 transaction: đổi LichLam, chuyển phiếu CHO_KHAM/DANG_KHAM (giữ STT), cập nhật LichHen và ghi NhatKyNghiepVu.
     * @param s phiên đăng nhập của nhân viên
     * @param bsCu mã bác sĩ trước khi thay ca
     * @param bsMoi mã bác sĩ nhận thay ca
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     * @param lyDo lý do
     * @return kết quả thay ca
     */
    public static KetQuaThayCa thayCa(SessionContext s, String bsCu, String bsMoi, LocalDate ngay, String ca, String lyDo) {
        quanLy(s);
        if (bsCu == null || bsCu.isBlank() || bsMoi == null || bsMoi.isBlank())
            throw new IllegalArgumentException("Chọn bác sĩ thay thế.");
        if (bsCu.equals(bsMoi))
            throw new IllegalArgumentException("Bác sĩ thay thế phải khác bác sĩ hiện tại.");
        if (!Set.of("Sáng", "Chiều", "Tối").contains(ca))
            throw new IllegalArgumentException("Ca làm việc không hợp lệ.");
        if (caDaQua(ngay, ca))
            throw new IllegalArgumentException("Không thể thay ca cho khung giờ đã qua.");
        String reason = lyDo == null ? "" : lyDo.trim();
        if (reason.isBlank())
            throw new IllegalArgumentException("Nhập lý do thay ca để lưu nhật ký đối soát.");
        if (reason.length() > 500)
            throw new IllegalArgumentException("Lý do thay ca tối đa 500 ký tự.");

        return Sql.transaction(c -> {
            var oldShift = Sql.query(c, """
                SELECT n.hoTen, COALESCE(l.maPhong, ''), COALESCE(l.ghiChu, N'')
                FROM LichLam l WITH(UPDLOCK,HOLDLOCK)
                JOIN NhanVien n ON n.maNhanVien=l.maNhanVien
                WHERE l.maNhanVien=? AND l.ngay=? AND l.ca=? AND n.chucVu='BAC_SI'
                """, bsCu, ngay, ca).rows();
            if (oldShift.isEmpty())
                throw new IllegalArgumentException("Không tìm thấy ca trực của bác sĩ cũ.");
            String tenBsCu = oldShift.getFirst().get(0);
            String maPhong = oldShift.getFirst().get(1);
            String ghiChuCu = oldShift.getFirst().get(2);

            String tenBsMoi = Sql.one(c, """
                SELECT n.hoTen FROM NhanVien n WITH(UPDLOCK,HOLDLOCK)
                JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien
                WHERE n.maNhanVien=? AND n.chucVu='BAC_SI' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'
                """, bsMoi);
            if (tenBsMoi == null)
                throw new IllegalArgumentException("Bác sĩ thay thế không còn làm việc hoặc tài khoản bị khóa.");
            if (Sql.one(c, "SELECT 1 FROM LichLam WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=? AND ngay=? AND ca=?", bsMoi, ngay, ca) != null)
                throw new IllegalArgumentException("Bác sĩ " + tenBsMoi + " đã có lịch trực trong ca " + ca + " ngày " + util.FormatUtil.ngay(ngay) + ".");

            int soDangKham = Integer.parseInt(Sql.one(c, """
                SELECT COUNT(*) FROM PhieuKham WITH(UPDLOCK,HOLDLOCK)
                WHERE maNhanVien=? AND ngayKham=? AND trangThai='DANG_KHAM' AND (?='' OR maPhong=?)
                """, bsCu, ngay, maPhong, maPhong));
            if (soDangKham > 0 && Sql.one(c,
                    "SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maNhanVien=? AND ngayKham=? AND trangThai='DANG_KHAM'",
                    bsMoi, ngay) != null)
                throw new IllegalStateException("Bác sĩ " + tenBsMoi + " đang khám bệnh nhân khác, không thể nhận bàn giao ca đang khám.");

            int soChoKham = Integer.parseInt(Sql.one(c, """
                SELECT COUNT(*) FROM PhieuKham WITH(UPDLOCK,HOLDLOCK)
                WHERE maNhanVien=? AND ngayKham=? AND trangThai='CHO_KHAM' AND (?='' OR maPhong=?)
                """, bsCu, ngay, maPhong, maPhong));

            String ghiChuMoi = (ghiChuCu.isBlank() ? "" : ghiChuCu + " | ") + "Thay " + tenBsCu + ": " + reason;
            if (ghiChuMoi.length() > 250) ghiChuMoi = ghiChuMoi.substring(0, 250);

            // 1. Đổi LichLam sang bác sĩ thay thế (giữ nguyên ngày, ca, phòng)
            Sql.update(c, "UPDATE LichLam SET maNhanVien=?, ghiChu=? WHERE maNhanVien=? AND ngay=? AND ca=?",
                    bsMoi, ghiChuMoi, bsCu, ngay, ca);

            // 2. Chuyển toàn bộ phiếu CHO_KHAM và DANG_KHAM ngày đó ở phòng đó sang bác sĩ thay thế (giữ nguyên STT)
            Sql.update(c, """
                UPDATE PhieuKham SET maNhanVien=?
                WHERE maNhanVien=? AND ngayKham=? AND trangThai IN ('CHO_KHAM','DANG_KHAM')
                  AND (?='' OR maPhong=?)
                """, bsMoi, bsCu, ngay, maPhong, maPhong);

            // 3. Chuyển các LichHen sắp tới trong ca chưa lập phiếu sang bác sĩ thay thế (tách riêng nếu trùng giờ)
            var khung = khungGioCa(ngay, ca);
            var dsHen = Sql.query(c, """
                SELECT l.maLich, l.batDau, l.ketThuc, l.choGio, b.hoTen, COALESCE(b.soDienThoai, '')
                FROM LichHen l WITH(UPDLOCK,HOLDLOCK)
                JOIN BenhNhan b ON b.maBenhNhan=l.maBenhNhan
                WHERE l.maBacSi=? AND l.maPhieuKham IS NULL AND l.trangThai IN ('DA_HEN','DA_DEN')
                  AND l.batDau>=? AND l.batDau<?
                ORDER BY l.batDau, l.maLich
                """, bsCu, khung[0], khung[1]).rows();

            List<String> canXacNhan = new ArrayList<>();
            List<String> trungGio = new ArrayList<>();
            for (var h : dsHen) {
                String maLich = h.get(0);
                var bd = LocalDateTime.parse(h.get(1).replace(' ', 'T'));
                var kt = LocalDateTime.parse(h.get(2).replace(' ', 'T'));
                boolean choGio = "1".equals(h.get(3));
                String gioStr = choGio ? "Chờ xác nhận giờ"
                        : bd.toLocalTime().toString().substring(0, 5) + "–" + kt.toLocalTime().toString().substring(0, 5);
                String moTa = maLich + " · " + gioStr + " · " + h.get(4) + (h.get(5).isBlank() ? "" : " (" + h.get(5) + ")");
                boolean biTrung = !choGio && Sql.one(c, """
                    SELECT TOP 1 maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK)
                    WHERE maBacSi=? AND maLich<>? AND choGio=0 AND trangThai IN ('DA_HEN','DA_DEN')
                      AND batDau<? AND ketThuc>?
                    """, bsMoi, maLich, kt, bd) != null;
                if (biTrung) {
                    trungGio.add(moTa);
                } else {
                    Sql.update(c, "UPDATE LichHen SET maBacSi=? WHERE maLich=?", bsMoi, maLich);
                    canXacNhan.add(moTa);
                }
            }

            // 4. Ghi NhatKyNghiepVu để đối soát
            String doiTuong = util.FormatUtil.ngay(ngay) + " · Ca " + ca + (maPhong.isBlank() ? "" : " · " + maPhong);
            String chiTiet = String.format(
                    "Đổi BS %s (%s) → %s (%s) | Chuyển %d phiếu Chờ khám, %d phiếu Đang khám (giữ nguyên STT) | Cập nhật %d lịch hẹn%s",
                    tenBsCu, bsCu, tenBsMoi, bsMoi, soChoKham, soDangKham, canXacNhan.size(),
                    trungGio.isEmpty() ? "" : ", " + trungGio.size() + " lịch trùng giờ cần lễ tân liên hệ đổi");
            Sql.update(c, """
                INSERT INTO NhatKyNghiepVu(maNhanVienThucHien, loaiNghiepVu, doiTuong, chiTiet, lyDo)
                VALUES(?, 'THAY_CA_BAC_SI', ?, ?, ?)
                """, s.getMaNhanVien(), doiTuong, chiTiet, reason);

            return new KetQuaThayCa(bsCu, tenBsCu, bsMoi, tenBsMoi, maPhong, ngay, ca,
                    soChoKham, soDangKham, canXacNhan.size(), canXacNhan, trungGio);
        });
    }

    /**
     * Tra các lần thay đổi nghiệp vụ đã lưu.
     * @param s phiên đăng nhập của nhân viên
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid nhatKyNghiepVu(SessionContext s) {
        quanLy(s);
        return Sql.read("""
            SELECT CONVERT(varchar(16), k.thoiDiem, 120) [Thời điểm],
                   n.hoTen [Người thực hiện],
                   CASE k.loaiNghiepVu
                        WHEN 'THAY_CA_BAC_SI' THEN N'Thay ca bác sĩ'
                        WHEN 'HUY_PHIEU_CHO' THEN N'Hủy lượt chờ khám'
                        WHEN 'CHOT_CA_THAY' THEN N'Quản lý chốt ca thay'
                        ELSE k.loaiNghiepVu END [Nghiệp vụ],
                   COALESCE(k.doiTuong, N'') [Ca / Phòng],
                   k.lyDo [Lý do],
                   k.chiTiet [Chi tiết]
            FROM NhatKyNghiepVu k
            JOIN NhanVien n ON n.maNhanVien=k.maNhanVienThucHien
            ORDER BY k.thoiDiem DESC, k.id DESC
            """);
    }
    /**
     * Tra lịch hẹn trong khoảng thời gian được chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid lichHen(SessionContext s,LocalDate ngay) {
        return lichHen(s,ngay,ngay);
    }
    /**
     * Tra lịch hẹn trong khoảng thời gian được chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid lichHen(SessionContext s,LocalDate tu,LocalDate den) {
        leTan(s);
        if(tu==null||den==null||den.isBefore(tu)||java.time.temporal.ChronoUnit.DAYS.between(tu,den)>366)
            throw new IllegalArgumentException("Chọn khoảng lịch hợp lệ.");
        return Sql.read("""
            SELECT l.maLich [Mã hẹn],b.maBenhNhan [Mã BN],b.hoTen [Bệnh nhân],l.maBacSi [Mã BS],n.hoTen [Nha sĩ],
              CASE WHEN choGio=0 THEN CONVERT(char(5),batDau,108) END [Từ],
              CASE WHEN choGio=0 THEN CONVERT(char(5),ketThuc,108) END [Đến],
              CASE WHEN trangThai='DA_DEN' THEN N'Đã tới quầy' WHEN trangThai='DA_HUY' THEN N'Hủy lịch'
                   WHEN trangThai='VANG_MAT' THEN N'Vắng mặt (cũ)' ELSE N'Đặt lịch trước' END [Trạng thái],
              l.ghiChu [Nội dung],l.maPhieuKham [Phiếu],b.soDienThoai [SĐT],
              l.batDau,l.ketThuc,l.trangThai,l.choGio
            FROM LichHen l JOIN BenhNhan b ON b.maBenhNhan=l.maBenhNhan JOIN NhanVien n ON n.maNhanVien=l.maBacSi
            WHERE batDau>=? AND batDau<DATEADD(day,1,CAST(? AS date)) ORDER BY batDau,maLich
            """,tu,den);
    }
    /**
     * Đổi trạng thái lịch hẹn, giữ giờ hẹn và để bước tiếp nhận lập phiếu khám.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param status trạng thái được chọn
     * @param daXem giá trị đã đọc trước khi cập nhật
     */
    public static void doiTrangThaiHen(SessionContext s,String id,String status,String daXem) {
        leTan(s);
        String next=switch(status){case "Đặt lịch trước"->"DA_HEN";case "Đã tới quầy"->"DA_DEN";case "Hủy lịch"->"DA_HUY";default->throw new IllegalArgumentException("Chọn trạng thái lịch hẹn.");};
        Sql.transaction(c->{
            String bs=Sql.one(c,"SELECT maBacSi FROM LichHen WHERE maLich=?",id);
            if(bs==null)throw new IllegalArgumentException("Lịch hẹn không còn tồn tại.");
            Sql.one(c,"SELECT maNhanVien FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=?",bs);
            var rows=Sql.query(c,"SELECT trangThai,maPhieuKham,batDau,ketThuc,choGio,maBacSi FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE maLich=?",id).rows();
            var row=rows.getFirst();
            if(!row.get(5).equals(bs)||!row.get(0).equals(daXem))throw new IllegalStateException("Lịch vừa thay đổi. Làm mới trước khi thao tác.");
            if(!row.get(1).isBlank())throw new IllegalStateException("Lịch đã lập phiếu khám, không đổi trạng thái tại đây.");
            if(row.get(0).equals(next))return null;
            var start=LocalDateTime.parse(row.get(2).replace(' ','T'));var end=LocalDateTime.parse(row.get(3).replace(' ','T'));
            if(next.equals("DA_DEN")) {
                if(!row.get(0).equals("DA_HEN"))throw new IllegalArgumentException("Khôi phục lịch hẹn trước khi ghi nhận khách tới.");
                if(!start.toLocalDate().equals(LocalDate.now()))throw new IllegalArgumentException("Chỉ ghi nhận tới quầy trong ngày hẹn.");
                if(row.get(4).equals("1"))throw new IllegalArgumentException("Xác nhận giờ hẹn trước khi ghi nhận tới quầy.");
            }
            if(next.equals("DA_HEN")) {
                if(start.isBefore(LocalDateTime.now()))throw new IllegalArgumentException("Khung giờ đã qua. Tạo lịch hẹn mới nếu khách quay lại.");
                if(!row.get(4).equals("1")&&(!coCa(c,bs,start,end)||Sql.one(c,"SELECT maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE maBacSi=? AND maLich<>? AND choGio=0 AND trangThai IN ('DA_HEN','DA_DEN') AND batDau<? AND ketThuc>?",bs,id,end,start)!=null))
                    throw new IllegalArgumentException("Không thể khôi phục lịch: bác sĩ không có ca hoặc giờ đã được đặt. "+goiYTrong(c,id,bs,start,end));
            }
            Sql.update(c,"UPDATE LichHen SET trangThai=?,datTruoc=1 WHERE maLich=?",next,id);return null;
        });
    }
    /**
     * Lưu lịch hẹn của bệnh nhân với bác sĩ trong khoảng giờ đã chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param bn mã bệnh nhân
     * @param bs mã bác sĩ
     * @param dau thời điểm bắt đầu
     * @param cuoi thời điểm kết thúc
     * @param note ghi chú
     */
    public static void hen(SessionContext s,String id,String bn,String bs,LocalDateTime dau,LocalDateTime cuoi,String note) {
        hen(s,id,bn,bs,dau,cuoi,note,"Đặt lịch");
    }
    /**
     * Lưu lịch hẹn của bệnh nhân với bác sĩ trong khoảng giờ đã chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param bn mã bệnh nhân
     * @param bs mã bác sĩ
     * @param dau thời điểm bắt đầu
     * @param cuoi thời điểm kết thúc
     * @param note ghi chú
     * @param tt trạng thái
     */
    public static void hen(SessionContext s,String id,String bn,String bs,LocalDateTime dau,LocalDateTime cuoi,String note,String tt) {
        hen(s,id,bn,bs,dau,cuoi,note,tt,null);
    }
    /**
     * Lưu lịch tái khám có thời điểm bắt đầu và kết thúc.
     * @param s phiên đăng nhập của nhân viên
     * @param phieu mã phiếu khám
     * @param bs mã bác sĩ
     * @param dau thời điểm bắt đầu
     * @param cuoi thời điểm kết thúc
     * @param note ghi chú
     */
    public static void henTaiKhamCoGio(SessionContext s,String phieu,String bs,LocalDateTime dau,LocalDateTime cuoi,String note) {
        var p=KhamBenh_BUS.layPhieuCuaToi(s,phieu);
        hen(s,null,p.getMaBenhNhan(),bs,dau,cuoi,note,"Đặt lịch",phieu);
    }
    /**
     * Lưu lịch hẹn của bệnh nhân với bác sĩ trong khoảng giờ đã chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param bn mã bệnh nhân
     * @param bs mã bác sĩ
     * @param dau thời điểm bắt đầu
     * @param cuoi thời điểm kết thúc
     * @param note ghi chú
     * @param tt trạng thái
     * @param phieu mã phiếu khám
     */
    private static void hen(SessionContext s,String id,String bn,String bs,LocalDateTime dau,LocalDateTime cuoi,String note,String tt,String phieu) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.BAC_SI);
        if(s.getChucVu()==ChucVu.BAC_SI) {
            KhamBenh_BUS.kiemTraBenhNhan(s,bn);
            if(!s.getMaNhanVien().equals(bs) || id!=null || !tt.equals("Đặt lịch")) throw new IllegalArgumentException("Bác sĩ chỉ tạo lịch tái khám cho bệnh nhân đã tiếp nhận.");
        }
        if(!Set.of("Đặt lịch","Đặt lịch trước","Đã tới quầy").contains(tt)) throw new IllegalArgumentException("Chọn trạng thái hẹn.");
        boolean truoc=tt.equals("Đặt lịch trước");
        String status=tt.equals("Đã tới quầy")?"DA_DEN":"DA_HEN";
        if(status.equals("DA_DEN") && !dau.toLocalDate().equals(LocalDate.now())) throw new IllegalArgumentException("Chỉ ghi nhận tới quầy trong ngày hẹn.");
        if(!cuoi.isAfter(dau) || !cuoi.toLocalDate().equals(dau.toLocalDate())) throw new IllegalArgumentException("Giờ kết thúc phải sau giờ bắt đầu trong cùng ngày.");
        if(dau.toLocalTime().isBefore(LocalTime.of(7, 0))) throw new IllegalArgumentException("Khung giờ đặt lịch phải từ 07:00 trở đi (trong giờ hoạt động phòng khám).");
        if(Duration.between(dau, cuoi).toMinutes() > 240) throw new IllegalArgumentException("Thời lượng một lịch hẹn tối đa 4 giờ.");
        Sql.transaction(c->{
            String target=id;
            if(phieu!=null) {
                if(Sql.one(c,"SELECT maPhieuKham FROM PhieuKham WITH(UPDLOCK,HOLDLOCK) WHERE maPhieuKham=? AND maNhanVien=? AND maBenhNhan=? AND trangThai='DANG_KHAM'",phieu,s.getMaNhanVien(),bn)==null)
                    throw new IllegalStateException("Chỉ đặt lịch từ lượt khám đang thực hiện của bạn.");
                var existing=Sql.query(c,"SELECT maLich,choGio,trangThai FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE phieuChiDinh=?",phieu).rows();
                if(!existing.isEmpty()) {
                    var row=existing.getFirst();
                    if(!row.get(1).equals("1")||!row.get(2).equals("DA_HEN"))
                        throw new IllegalStateException("Lượt khám đã có lịch tái khám. Liên hệ lễ tân nếu cần đổi lịch.");
                    target=row.getFirst();
                }
            }
            if(Sql.one(c,"SELECT n.maNhanVien FROM NhanVien n WITH(UPDLOCK,HOLDLOCK) JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.maNhanVien=? AND n.chucVu='BAC_SI' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'",bs)==null)
                throw new IllegalArgumentException("Chọn nha sĩ đang làm việc.");
            boolean denLichCu = status.equals("DA_DEN") && id != null && Sql.one(c,
                    "SELECT maLich FROM LichHen WHERE maLich=? AND maBenhNhan=? AND maBacSi=? AND batDau=? AND ketThuc=? AND choGio=0 AND trangThai IN ('DA_HEN','DA_DEN')",
                    id,bn,bs,dau,cuoi) != null;
            if (dau.isBefore(LocalDateTime.now()) && !denLichCu)
                throw new IllegalArgumentException("Khung giờ đã qua. Chọn giờ hẹn từ thời điểm hiện tại.");
            if (!denLichCu && !coCa(c,bs,dau,cuoi))
                throw new IllegalArgumentException("Nha sĩ chưa có ca làm việc trong khung giờ này. " + goiYTrong(c,id,bs,dau,cuoi));
            if(Sql.one(c,"SELECT maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE maBacSi=? AND maLich<>? AND choGio=0 AND trangThai IN ('DA_HEN','DA_DEN') AND batDau<? AND ketThuc>?",bs,Objects.toString(target,""),cuoi,dau)!=null)
                throw new IllegalArgumentException("Nha sĩ đã có lịch trong khung giờ này. " + goiYTrong(c,id,bs,dau,cuoi));
            if(Sql.one(c,"SELECT maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE maBenhNhan=? AND maLich<>? AND choGio=0 AND trangThai IN ('DA_HEN','DA_DEN') AND batDau<? AND ketThuc>?",bn,Objects.toString(target,""),cuoi,dau)!=null)
                throw new IllegalArgumentException("Bệnh nhân đã có lịch hẹn khác trùng khung giờ này.");
            if(target==null) Sql.update(c,"INSERT LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,ghiChu,datTruoc,trangThai,phieuChiDinh) VALUES(?,?,?,?,?,?,?,?,?)",
                    BoDem_DAO.layMaMoi(c,"LH",LocalDate.now()),bn,bs,dau,cuoi,note,truoc,status,phieu);
            else if(Sql.update(c,"UPDATE LichHen SET maBenhNhan=?,maBacSi=?,batDau=?,ketThuc=?,ghiChu=?,choGio=0,datTruoc=?,trangThai=? WHERE maLich=? AND maPhieuKham IS NULL AND trangThai IN ('DA_HEN','DA_DEN') AND (phieuChiDinh IS NULL OR maBenhNhan=?)",bn,bs,dau,cuoi,note,truoc,status,target,bn)!=1)
                throw new IllegalStateException("Chỉ sửa lịch đang hẹn.");
            if(phieu!=null) Sql.update(c,"UPDATE PhieuKham SET ngayHenTiep=? WHERE maPhieuKham=?",dau.toLocalDate(),phieu);
            return null;
        });
    }
    /**
     * Cập nhật lịch hẹn sang trạng thái được yêu cầu.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param tt trạng thái
     */
    public static void dongHen(SessionContext s,String id,String tt) {
        leTan(s);
        if(!Set.of("DA_HUY","VANG_MAT").contains(tt)) throw new IllegalArgumentException("Trạng thái lịch không hợp lệ.");
        if(Sql.transaction(c->Sql.update(c,"UPDATE LichHen SET trangThai=? WHERE maLich=? AND maPhieuKham IS NULL AND trangThai='DA_HEN'",tt,id))!=1)
            throw new IllegalStateException("Lịch hẹn đã được xử lý.");
    }

    /**
     * Kiểm tra bác sĩ trực trong toàn bộ khoảng hẹn.
     * @param c kết nối JDBC đang dùng
     * @param bs mã bác sĩ
     * @param dau thời điểm bắt đầu
     * @param cuoi thời điểm kết thúc
     * @return true nếu bác sĩ trực suốt khoảng hẹn
     */
    private static boolean coCa(java.sql.Connection c,String bs,LocalDateTime dau,LocalDateTime cuoi) throws java.sql.SQLException {
        if (!dau.toLocalDate().equals(cuoi.toLocalDate())) return false;
        String ca = TiepNhan_BUS.caLuc(dau.toLocalTime());
        if (!ca.equals(TiepNhan_BUS.caLuc(cuoi.minusNanos(1).toLocalTime()))) return false;
        return Sql.one(c,"SELECT maNhanVien FROM LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",bs,dau.toLocalDate(),ca) != null;
    }

    /**
     * Tra lịch bác sĩ theo khoảng giờ và gợi ý thời điểm còn trống.
     * @param s phiên đăng nhập của nhân viên
     * @param id mã định danh cần tra cứu
     * @param bs mã bác sĩ
     * @param dau thời điểm bắt đầu
     * @param cuoi thời điểm kết thúc
     * @return gợi ý về bác sĩ hoặc giờ hẹn có thể chọn
     */
    public static String kiemTraLichTrong(SessionContext s,String id,String bs,LocalDateTime dau,LocalDateTime cuoi) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.BAC_SI);
        if (!cuoi.isAfter(dau) || dau.isBefore(LocalDateTime.now())) throw new IllegalArgumentException("Chọn khung giờ hợp lệ trong tương lai.");
        return Sql.transaction(c -> goiYTrong(c,id,bs,dau,cuoi));
    }

    /**
     * Tìm bác sĩ hoặc thời điểm thay thế cho lịch hẹn.
     * @param c kết nối JDBC đang dùng
     * @param id mã định danh cần tra cứu
     * @param bs mã bác sĩ
     * @param dau thời điểm bắt đầu
     * @param cuoi thời điểm kết thúc
     * @return gợi ý bác sĩ hoặc giờ còn trống
     */
    private static String goiYTrong(java.sql.Connection c,String id,String bs,LocalDateTime dau,LocalDateTime cuoi) throws java.sql.SQLException {
        var trong = new ArrayList<String>();
        for (var nv : Sql.query(c,"SELECT n.maNhanVien,n.hoTen FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.chucVu='BAC_SI' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG' ORDER BY n.hoTen").rows())
            if (coCa(c,nv.get(0),dau,cuoi) && Sql.one(c,"SELECT TOP 1 maLich FROM LichHen WHERE maBacSi=? AND maLich<>? AND choGio=0 AND trangThai IN ('DA_HEN','DA_DEN') AND batDau<? AND ketThuc>?", nv.get(0),Objects.toString(id,""),cuoi,dau)==null)
                trong.add(nv.get(1)+" ("+nv.get(0)+")");
        if (!trong.isEmpty()) return "Bác sĩ có lịch trống " + String.join(", ",trong);
        long phut = Duration.between(dau,cuoi).toMinutes();
        for (LocalDateTime slot=dau.plusMinutes(5); slot.toLocalDate().equals(dau.toLocalDate()); slot=slot.plusMinutes(5)) {
            var end = slot.plusMinutes(phut);
            if (coCa(c,bs,slot,end) && Sql.one(c,"SELECT TOP 1 maLich FROM LichHen WHERE maBacSi=? AND maLich<>? AND choGio=0 AND trangThai IN ('DA_HEN','DA_DEN') AND batDau<? AND ketThuc>?",bs,Objects.toString(id,""),end,slot)==null)
                return "Bác sĩ đã chọn có thể hẹn lúc " + slot.toLocalTime() + ", muộn hơn " + Duration.between(dau,slot).toMinutes() + " phút theo lịch đã đặt.";
        }
        return "Các ca làm việc trong ngày chưa có khoảng trống phù hợp. Chọn ngày khác.";
    }
    /**
     * Lập lịch tái khám từ phiếu vừa khám.
     * @param c kết nối JDBC đang dùng
     * @param pk phiếu khám
     * @param ngay ngày cần xử lý
     */
    static void henTaiKham(java.sql.Connection c,PhieuKham pk,LocalDate ngay) throws java.sql.SQLException {
        String id=Sql.one(c,"SELECT maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE phieuChiDinh=?",pk.getMaPhieuKham());
        if(id!=null) {
            if(ngay!=null && Sql.one(c,"SELECT maLich FROM LichHen WHERE maLich=? AND choGio=0 AND CAST(batDau AS date)<>?",id,ngay)!=null)
                throw new IllegalArgumentException("Lịch tái khám đã xác nhận giờ. Lễ tân cần đổi lịch hẹn này.");
            if(ngay==null) Sql.update(c,"DELETE LichHen WHERE maLich=? AND choGio=1 AND trangThai='DA_HEN' AND maPhieuKham IS NULL",id);
            else Sql.update(c,"UPDATE LichHen SET batDau=?,ketThuc=? WHERE maLich=? AND choGio=1 AND trangThai='DA_HEN' AND maPhieuKham IS NULL",ngay.atStartOfDay(),ngay.atStartOfDay().plusMinutes(1),id);
        } else if(ngay!=null) {
            String cu=Sql.one(c,"SELECT TOP 1 maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE phieuChiDinh IS NULL AND maBenhNhan=? AND maBacSi=? AND CAST(batDau AS date)=? AND trangThai='DA_HEN' ORDER BY batDau,maLich",pk.getMaBenhNhan(),pk.getMaNhanVien(),ngay);
            if(cu!=null) Sql.update(c,"UPDATE LichHen SET phieuChiDinh=? WHERE maLich=?",pk.getMaPhieuKham(),cu);
            else Sql.update(c,"INSERT LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,ghiChu,phieuChiDinh,choGio) VALUES(?,?,?,?,?,N'Tái khám',?,1)",
                    BoDem_DAO.layMaMoi(c,"LH",LocalDate.now()),pk.getMaBenhNhan(),pk.getMaNhanVien(),ngay.atStartOfDay(),ngay.atStartOfDay().plusMinutes(1),pk.getMaPhieuKham());
        }
    }
    /**
     * Liệt kê mặt hàng, lượng tồn và giá nhập để lập phiếu nhập kho.
     * @param s phiên đăng nhập của nhân viên
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid hang(SessionContext s) {
        quanLy(s); return Sql.read("SELECT maHangHoa [Mã],tenHangHoa [Hàng hóa],donViTinh [ĐVT],soLuongTon [Tồn],loai [Loại],giaNhap [Giá nhập] FROM HangHoa ORDER BY tenHangHoa");
    }
    /**
     * Một mặt hàng cùng số lượng và giá nhập.
     * @param hang mã hàng hóa
     * @param loai loại
     * @param sl số lượng
     * @param gia giá
     */
    public record DongNhap(String hang,String loai,int sl,BigDecimal gia) {}
    /**
     * Lưu các mặt hàng nhập từ nhà cung cấp và cập nhật kho.
     * @param s phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @param ncc nhà cung cấp
     * @param lines các dòng chi tiết
     */
    public static void nhap(SessionContext s,LocalDate ngay,String ncc,List<DongNhap> lines) {
        quanLy(s);
        if(ncc.isBlank() || lines.isEmpty()) throw new IllegalArgumentException("Nhập nhà cung cấp và ít nhất một mặt hàng.");
        Sql.transaction(c->{
            String id=BoDem_DAO.layMaMoi(c,"PN",LocalDate.now());
            Sql.update(c,"INSERT PhieuNhap VALUES(?,?,?,?)",id,ngay,ncc,s.getMaNhanVien());
            Set<String> ids=new HashSet<>();
            for(DongNhap d:lines) {
                if(!ids.add(d.hang()) || d.sl()<=0 || d.gia().signum()<0 || d.gia().scale()>2 || !Set.of("Thuốc","Dụng cụ").contains(d.loai()))
                    throw new IllegalArgumentException("Kiểm tra dòng hàng trùng, số lượng hoặc giá nhập.");
                Sql.update(c,"INSERT DongNhap VALUES(?,?,?,?)",id,d.hang(),d.sl(),d.gia());
                Sql.update(c,"UPDATE HangHoa SET soLuongTon=soLuongTon+?,giaNhap=?,loai=? WHERE maHangHoa=?",d.sl(),d.gia(),d.loai(),d.hang());
            }
            return null;
        });
    }
    /**
     * Ghi khoản chi theo ngày và lý do.
     * @param s phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @param lyDo lý do
     * @param tien tiền
     */
    public static void chi(SessionContext s,LocalDate ngay,String lyDo,BigDecimal tien) {
        quanLy(s);
        if(lyDo.isBlank() || tien.signum()<=0 || tien.scale()>2) throw new IllegalArgumentException("Nhập lý do và số tiền chi hợp lệ.");
        Sql.transaction(c->Sql.update(c,"INSERT PhieuChi VALUES(?,?,?,?,?)",BoDem_DAO.layMaMoi(c,"PC",LocalDate.now()),ngay,lyDo,tien,s.getMaNhanVien()));
    }
    /** Truy vấn thu thập các khoản chi cho báo cáo. */
    private static final String CHI="""
        SELECT p.ngay,p.maPhieu,p.nhaCungCap noiDung,SUM(d.soLuong*d.donGia) tien FROM PhieuNhap p JOIN DongNhap d ON d.maPhieu=p.maPhieu GROUP BY p.ngay,p.maPhieu,p.nhaCungCap
        UNION ALL SELECT ngay,maPhieu,noiDung,soTien FROM PhieuChi
        """;
    /**
     * Tổng hợp số liệu thu chi theo loại báo cáo và khoảng ngày.
     * @param s phiên đăng nhập của nhân viên
     * @param loai loại
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid baoCao(SessionContext s,String loai,LocalDate tu,LocalDate den) {
        quanLy(s);
        if(den.isBefore(tu)) throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
        LocalDate sau=den.plusDays(1);
        return switch(loai) {
            case "Thu chi" -> Sql.read("WITH chi AS ("+CHI+"), k AS (SELECT (SELECT COALESCE(SUM(soTien),0) FROM DotThanhToan WHERE thoiDiem>=? AND thoiDiem<?) thu,(SELECT COALESCE(SUM(tien),0) FROM chi WHERE ngay>=? AND ngay<?) chi) SELECT thu [Thực thu],chi [Tổng chi],thu-chi [Số dư] FROM k",tu,sau,tu,sau);
            case "Chứng từ chi" -> Sql.read("WITH chi AS ("+CHI+") SELECT maPhieu [Mã],ngay [Ngày],noiDung [Nội dung],tien [Số tiền] FROM chi WHERE ngay>=? AND ngay<? ORDER BY ngay,maPhieu",tu,sau);
            case "Theo nha sĩ" -> Sql.read("SELECT COALESCE(n.hoTen,N'Phí cũ') [Nha sĩ],SUM(t.soTien) [Thực thu] FROM DotThanhToan t JOIN HoaDon h ON h.maHoaDon=t.maHoaDon LEFT JOIN PhieuKham p ON p.maPhieuKham=h.maPhieuKham LEFT JOIN NhanVien n ON n.maNhanVien=p.maNhanVien WHERE t.thoiDiem>=? AND t.thoiDiem<? GROUP BY n.maNhanVien,n.hoTen",tu,sau);
            case "Theo dịch vụ" -> Sql.read("""
                WITH w AS (SELECT d.*,SUM(soLuong*donGia) OVER(PARTITION BY maHoaDon ORDER BY id ROWS UNBOUNDED PRECEDING) luyKe,
                  SUM(soLuong*donGia) OVER(PARTITION BY maHoaDon) tong FROM DongDieuTri d)
                SELECT w.tenDichVu [Dịch vụ],SUM(ROUND(t.soTien*(CAST(w.luyKe AS decimal(19,2))/NULLIF(CAST(w.tong AS decimal(19,2)),0)),2)
                 - ROUND(t.soTien*(CAST(w.luyKe-w.soLuong*w.donGia AS decimal(19,2))/NULLIF(CAST(w.tong AS decimal(19,2)),0)),2)) [Thực thu]
                FROM DotThanhToan t JOIN w ON w.maHoaDon=t.maHoaDon WHERE t.thoiDiem>=? AND t.thoiDiem<? GROUP BY w.tenDichVu
                """,tu,sau);
            case "Dịch vụ phổ biến" -> Sql.read("SELECT d.tenDichVu [Dịch vụ],SUM(d.soLuong) [Số lần] FROM DongDieuTri d JOIN HoaDon h ON h.maHoaDon=d.maHoaDon WHERE h.ngayThu>=? AND h.ngayThu<? GROUP BY d.tenDichVu ORDER BY SUM(d.soLuong) DESC",tu,sau);
            case "Bệnh nhân và lượt khám" -> Sql.read("""
                WITH n AS (SELECT ngayTao ngay,1 bn,0 luot FROM BenhNhan WHERE ngayTao>=? AND ngayTao<?
                UNION ALL SELECT ngayKham,0,1 FROM PhieuKham WHERE ngayKham>=? AND ngayKham<?)
                SELECT ngay [Ngày],SUM(bn) [Bệnh nhân mới],SUM(luot) [Lượt khám] FROM n GROUP BY ngay ORDER BY ngay
                """,tu,sau,tu,sau);
            case "Theo ngày","Theo tháng" -> {
                String nhom=loai.equals("Theo ngày")?"CONVERT(char(10),thoiDiem,23)":"CONVERT(char(7),thoiDiem,126)";
                yield Sql.read("SELECT "+nhom+" [Kỳ],SUM(soTien) [Thực thu] FROM DotThanhToan WHERE thoiDiem>=? AND thoiDiem<? GROUP BY "+nhom+" ORDER BY 1",tu,sau);
            }
            default -> throw new IllegalArgumentException("Chọn loại báo cáo.");
        };
    }
}
