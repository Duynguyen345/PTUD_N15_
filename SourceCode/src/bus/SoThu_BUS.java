package bus;

import dao.BoDem_DAO;
import dao.Sql;
import entity.*;
import util.QuyenUtil;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Phát hành hóa đơn, ghi các đợt thu và đối chiếu tiền khi bàn giao ca. */
public final class SoThu_BUS {
    /** Dùng lớp qua các thành viên tĩnh. */
    private SoThu_BUS() {}
    /**
     * Dòng tính phí của một dịch vụ trên hóa đơn.
     * @param dichVu mã dịch vụ
     * @param ten tên hiển thị
     * @param rang mã răng hoặc vị trí điều trị
     * @param soLuong số lượng
     * @param gia giá
     * @param maKeHoach mã kế hoạch
     * @param dangDieuTri đang điều trị
     */
    public record Dong(String dichVu, String ten, String rang, int soLuong, BigDecimal gia, String maKeHoach, boolean dangDieuTri) {
        /**
         * Tạo dòng tính phí cho dịch vụ chưa gắn với kế hoạch điều trị.
         * @param dichVu mã dịch vụ
         * @param ten tên hiển thị
         * @param rang mã răng hoặc vị trí điều trị
         * @param soLuong số lượng
         * @param gia giá
         */
        public Dong(String dichVu, String ten, String rang, int soLuong, BigDecimal gia) {
            this(dichVu, ten, rang, soLuong, gia, null, false);
        }
    }

    /**
     * Tách các chỉ định thành dòng tính phí theo dịch vụ và vị trí răng.
     * @param ds danh sách chỉ định dịch vụ
     * @return danh sách dòng
     */
    public static List<Dong> tachDong(List<ChiDinhDichVu> ds) {
        List<Dong> result = new ArrayList<>();
        for (ChiDinhDichVu dv : ds) {
            if (!dv.getChiTietRang().isEmpty()) {
                // Implant ở danh mục cũ tính theo răng dù bán trọn liệu trình.
                boolean dichVuGoi = "Gói".equalsIgnoreCase(dv.getDichVu().getDonViTinh())
                        || "DV0018".equals(dv.getMaDichVu());
                for (var r : dv.getChiTietRang().values()) {
                    boolean dangLamGoi = r.getTrangThai() == DieuTriRang.TrangThai.DANG
                            && (r.getBuoiLieuTrinh() > 0 || dichVuGoi);
                    if (r.getTrangThai() == DieuTriRang.TrangThai.XONG || dangLamGoi)
                        result.add(new Dong(dv.getMaDichVu(), dv.getTenDichVu(), r.getRang(), 1, r.getGia(),
                                r.getMaKeHoach(), dangLamGoi));
                }
                continue;
            }
            boolean theoRang = dv.getDichVu().getPhamViApDung() == DichVu.PhamViApDung.THEO_RANG;
            if (theoRang && (dv.getSoRang()==null || dv.getSoRang().isBlank()))
                throw new IllegalArgumentException("Chọn răng cho " + dv.getTenDichVu());
            List<String> rang = theoRang ? Arrays.stream(dv.getSoRang().split(",")).map(String::trim).distinct().toList() : List.of("");
            for (String r : rang) {
                if (theoRang && !KhamBenh_BUS.laRangHopLe(r)) throw new IllegalArgumentException("Số răng FDI chưa hợp lệ.");
                result.add(new Dong(dv.getMaDichVu(),dv.getTenDichVu(),r,theoRang || dv.getDichVu().getPhamViApDung()==DichVu.PhamViApDung.TOAN_CANH ? 1 : dv.getSoLuong(),dv.getDonGia()));
            }
        }
        return result;
    }

    /**
     * Lọc bỏ các dòng liệu trình (maKeHoach) đã được phát hành hóa đơn ở lượt khám trước để tránh thu trùng.
     * @param s phiên đăng nhập của nhân viên
     * @param pk phiếu khám
     * @param ds danh sách chỉ định dịch vụ
     * @return danh sách dòng
     */
    public static List<Dong> tachDongChuaLapHoaDon(SessionContext s, PhieuKham pk, List<ChiDinhDichVu> ds) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.BAC_SI);
        return Sql.transaction(c -> {
            String hd = Sql.one(c, "SELECT maHoaDon FROM HoaDon WHERE maPhieuKham=?", pk.getMaPhieuKham());
            return tachDongChuaLapHoaDon(c, hd, ds);
        });
    }

    /**
     * Tách dòng chưa lập hóa đơn.
     * @param c kết nối JDBC đang dùng
     * @param currentHd mã hóa đơn đang xét
     * @param ds danh sách chỉ định dịch vụ
     * @return danh sách dòng
     */
    private static List<Dong> tachDongChuaLapHoaDon(Connection c, String currentHd, List<ChiDinhDichVu> ds) throws SQLException {
        List<Dong> all = tachDong(ds);
        List<Dong> result = new ArrayList<>();
        for (Dong d : all) {
            if (d.maKeHoach() != null && !d.maKeHoach().isBlank()) {
                String billedHd = Sql.one(c,
                        "SELECT TOP 1 maHoaDon FROM DongDieuTri WHERE maKeHoach=? AND (? IS NULL OR maHoaDon<>?)",
                        d.maKeHoach(), currentHd, currentHd);
                // Bỏ dòng liệu trình đã xuất hóa đơn ở lượt trước để tránh thu hai lần.
                if (billedHd != null) continue;
            }
            result.add(d);
        }
        return result;
    }

    /**
     * Dựng đối tượng entity.HoaDon và thêm từng ChiTietHoaDon để chính Entity tính tổng tiền dẫn xuất (getTongTien).
     * @param maHd mã hóa đơn
     * @param pk phiếu khám
     * @param dong dòng
     * @param giaRang bảng giá theo vị trí răng
     * @return hóa đơn
     */
    private static HoaDon dungHoaDon(String maHd, PhieuKham pk, List<Dong> dong, Map<String, BigDecimal> giaRang) {
        if (!giaRang.isEmpty()) throw new IllegalArgumentException("Chỉ dùng giá niêm yết của phòng khám.");
        HoaDon hoaDon = maHd == null ? new HoaDon() : new HoaDon(maHd);
        if (pk != null) {
            hoaDon.setPhieuKham(pk);
            if (pk.getBenhNhan() != null) hoaDon.setBenhNhan(pk.getBenhNhan());
            else if (pk.getMaBenhNhan() != null) hoaDon.setMaBenhNhan(pk.getMaBenhNhan());
            if (pk.getNhanVien() != null) hoaDon.setNhanVien(pk.getNhanVien());
            else if (pk.getMaNhanVien() != null) hoaDon.setMaNhanVien(pk.getMaNhanVien());
        }
        for (Dong d : dong) {
            BigDecimal gia = d.gia();
            if (gia == null || gia.signum() < 0 || gia.scale() > 2)
                throw new IllegalArgumentException("Đơn giá không hợp lệ.");
            ChiTietHoaDon ct = new ChiTietHoaDon(maHd, d.dichVu(), d.rang(), d.soLuong(), gia);
            hoaDon.themChiTiet(ct);
        }
        return hoaDon;
    }

    /**
     * Tính tổng tiền chuyển từ lượt khám sang quầy thanh toán.
     * @param s phiên đăng nhập của nhân viên
     * @param pk phiếu khám
     * @param dong dòng
     * @param giaRang bảng giá theo vị trí răng
     * @return tổng phí dịch vụ cần thu
     */
    public static BigDecimal tongChuyen(SessionContext s,PhieuKham pk,List<Dong> dong,Map<String,BigDecimal> giaRang) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.BAC_SI);
        BigDecimal tong = dungHoaDon(null, pk, dong, giaRang).getTongTien();
        String giam=Sql.transaction(c->Sql.one(c,"SELECT giamGia FROM HoaDon WHERE maPhieuKham=?",pk.getMaPhieuKham()));
        return giam==null?tong:tong.subtract(new BigDecimal(giam));
    }

    /**
     * Lập các dòng hóa đơn trong cùng giao dịch hoàn tất phiếu khám.
     * @param c kết nối JDBC đang dùng
     * @param pk phiếu khám
     * @param dv danh sách chỉ định dịch vụ
     * @param giaRang bảng giá theo vị trí răng
     * @return số tiền trên hóa đơn phát hành
     */
    static BigDecimal phatHanh(Connection c, PhieuKham pk, List<ChiDinhDichVu> dv, Map<String,BigDecimal> giaRang) throws SQLException {
        String hd = Sql.one(c,"SELECT maHoaDon FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maPhieuKham=?",pk.getMaPhieuKham());
        var lines = tachDongChuaLapHoaDon(c, hd, dv);
        if (lines.isEmpty()) {
            if (hd != null) {
                if (Sql.one(c,"SELECT TOP 1 id FROM DotThanhToan WHERE maHoaDon=?",hd)!=null)
                    throw new IllegalStateException("Hóa đơn đã có đợt thu.");
                Sql.update(c,"DELETE DongDieuTri WHERE maHoaDon=?",hd);
                Sql.update(c,"DELETE HoaDon WHERE maHoaDon=?",hd);
            }
            return BigDecimal.ZERO;
        }
        if (hd==null) {
            hd=BoDem_DAO.layMaMoi(c,"HD",LocalDate.now());
            Sql.update(c,"INSERT HoaDon(maHoaDon,maPhieuKham,maBenhNhan,maNhanVien,ngayThu,hinhThucThanhToan) VALUES(?,?,?,?,SYSDATETIME(),'TIEN_MAT')",
                    hd,pk.getMaPhieuKham(),pk.getMaBenhNhan(),pk.getMaNhanVien());
        } else {
            if(Sql.one(c,"SELECT TOP 1 id FROM DotThanhToan WHERE maHoaDon=?",hd)!=null)
                throw new IllegalStateException("Hóa đơn đã có đợt thu.");
            Sql.update(c,"DELETE DongDieuTri WHERE maHoaDon=?",hd);
        }
        HoaDon hoaDon = dungHoaDon(hd, pk, lines, giaRang);
        var chiTiets = hoaDon.getChiTiets();
        for (int i = 0; i < lines.size(); i++) {
            Dong d = lines.get(i);
            ChiTietHoaDon ct = chiTiets.get(i);
            Sql.update(c,"INSERT DongDieuTri(maHoaDon,maDichVu,tenDichVu,soRang,soLuong,donGia,maKeHoach) VALUES(?,?,?,?,?,?,?)",
                    hd, ct.getMaDichVu(), d.ten(), ct.getSoRang().isEmpty() ? null : ct.getSoRang(), ct.getSoLuong(), ct.getDonGia(), d.maKeHoach());
        }
        BigDecimal tong = hoaDon.getTongTien();
        if(Sql.update(c,"UPDATE HoaDon SET daThanhToan=CASE WHEN giamGia=? THEN 1 ELSE 0 END WHERE maHoaDon=? AND giamGia<=?",tong,hd,tong)!=1)
            throw new IllegalArgumentException("Giá trị sau sửa thấp hơn giảm giá đã duyệt.");
        return new BigDecimal(Sql.one(c,"SELECT tong FROM SoHoaDon WHERE maHoaDon=?",hd));
    }

    /**
     * Tra danh sách sổ thu tiền.
     * @param s phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param tt trạng thái
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid danhSach(SessionContext s, String tuKhoa, String tt, LocalDate tu, LocalDate den) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        if (den != null && tu != null && den.isBefore(tu)) throw new IllegalArgumentException("Ngày kết thúc trước ngày bắt đầu.");
        return hoaDon(tuKhoa,tt,tu,den,false);
    }

    /**
     * Tra các hóa đơn còn dư nợ theo từ khóa.
     * @param s phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid conNo(SessionContext s,String tuKhoa) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return hoaDon(tuKhoa,"Tất cả",null,null,true);
    }
    /**
     * Tra hóa đơn chưa thu để hiển thị tại quầy.
     * @param s phiên đăng nhập của nhân viên
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid choThu(SessionContext s,String tuKhoa) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return hoaDon(tuKhoa,"Chờ thu cuối lượt",null,null,false);
    }

    /**
     * Tra hóa đơn theo khoảng ngày, trạng thái và công nợ.
     * @param tuKhoa chuỗi tìm theo tiêu chí đã chọn
     * @param tt trạng thái
     * @param tu ngày bắt đầu
     * @param den ngày kết thúc
     * @param congNo công nợ
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    private static Sql.Grid hoaDon(String tuKhoa,String tt,LocalDate tu,LocalDate den,boolean congNo) {
        String k="%"+tuKhoa.trim().replace("!","!!").replace("%","!%").replace("_","!_").replace("[","![")+"%";
        String sql="""
            SELECT TOP 50 h.maHoaDon [Mã HĐ],h.maPhieuKham [Phiếu],h.maBenhNhan [Mã BN],h.hoTen [Bệnh nhân],
              h.tong [Tổng tiền],h.daThu [Đã thu],h.conNo [Còn nợ],h.trangThai [Trạng thái],
              CAST(h.ngayLap AS date) [Ngày lập],p.ngayHenTiep [Tái khám],h.giamGia [Giảm giá],b.soDienThoai [SĐT]
            FROM SoHoaDon h JOIN BenhNhan b ON b.maBenhNhan=h.maBenhNhan
            LEFT JOIN PhieuKham p ON p.maPhieuKham=h.maPhieuKham
            WHERE (b.soDienThoai LIKE ? ESCAPE '!' OR h.maBenhNhan LIKE ? ESCAPE '!'
              OR h.hoTen COLLATE Latin1_General_CI_AI LIKE ? ESCAPE '!' OR h.maHoaDon LIKE ? ESCAPE '!')
            """;
        if(congNo) return Sql.read(sql+" AND p.trangThai='HOAN_TAT' AND h.conNo>0 AND h.daThu>0 ORDER BY h.conNo DESC,h.maHoaDon",k,k,k,k);
        if("Chờ thu cuối lượt".equals(tt))return Sql.read(sql+" AND p.trangThai='HOAN_TAT' AND h.conNo>0 AND h.daThu=0 ORDER BY h.ngayLap,h.maHoaDon",k,k,k,k);
        return Sql.read(sql+" AND (p.trangThai='HOAN_TAT' OR h.maPhieuKham IS NULL) AND (? IS NULL OR h.ngayLap>=?) AND (? IS NULL OR h.ngayLap<DATEADD(day,1,CAST(? AS date))) AND (?=N'Tất cả' OR h.trangThai=?) ORDER BY h.ngayLap DESC,h.maHoaDon DESC",k,k,k,k,tu,tu,den,den,tt,tt);
    }
    /**
     * Gom thông tin hóa đơn, các dịch vụ và các lần thu tiền.
     * @param hoaDon hóa đơn
     * @param dichVu dịch vụ
     * @param dotThu các lần thu tiền của ca
     */
    public record PhieuThu(List<String> hoaDon,Sql.Grid dichVu,Sql.Grid dotThu) {}

    /**
     * Ghép thông tin hóa đơn, dịch vụ và các lần thu để lập chứng từ.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @return phiếu thu
     */
    public static PhieuThu phieuThu(SessionContext s,String hd) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.transaction(c->{
            // Các đợt thu và duyệt giảm giá đều khóa dòng HoaDon trước khi ghi.
            if(Sql.one(c,"SELECT maHoaDon FROM HoaDon WITH(HOLDLOCK) WHERE maHoaDon=?",hd)==null)
                throw new IllegalArgumentException("Hóa đơn không còn tồn tại.");
            var header=Sql.query(c,"""
                    SELECT h.maHoaDon,CAST(h.ngayLap AS date),h.hoTen,h.maBenhNhan,b.soDienThoai,
                           h.giamGia,h.tong,h.daThu,h.conNo,
                           CONVERT(varchar(16),h.ngayLap,120),
                           COALESCE(h.maPhieuKham,''),
                           COALESCE(bs.hoTen,N''),
                           h.trangThai,
                           COALESCE(nv.hoTen,N'')
                    FROM SoHoaDon h
                    JOIN BenhNhan b ON b.maBenhNhan=h.maBenhNhan
                    JOIN HoaDon hd ON hd.maHoaDon=h.maHoaDon
                    LEFT JOIN PhieuKham p ON p.maPhieuKham=h.maPhieuKham
                    LEFT JOIN NhanVien bs ON bs.maNhanVien=p.maNhanVien
                    LEFT JOIN NhanVien nv ON nv.maNhanVien=hd.maNhanVien
                    WHERE h.maHoaDon=?
                    """,hd).rows().getFirst();
            return new PhieuThu(header,Sql.query(c,DONG_DIEU_TRI,hd),Sql.query(c,DOT_THU,hd));
        });
    }

    /** Truy vấn các dòng điều trị trên hóa đơn. */
    private static final String DONG_DIEU_TRI="SELECT tenDichVu [Dịch vụ],soRang [Răng],soLuong [SL],donGia [Đơn giá],soLuong*donGia [Thành tiền] FROM DongDieuTri WHERE maHoaDon=? ORDER BY id";
    /** Truy vấn các lần thanh toán của hóa đơn. */
    private static final String DOT_THU="""
            SELECT thoiDiem [Thời điểm],soTien [Số tiền],
                CASE hinhThuc WHEN 'TIEN_MAT' THEN N'Tiền mặt' WHEN 'THE' THEN N'Thẻ' ELSE N'Chuyển khoản' END [Hình thức],
                maNhanVien [Người thu],maCa [Ca] FROM DotThanhToan WHERE maHoaDon=? ORDER BY id
            """;
    /**
     * Lấy các dòng điều trị và số tiền tương ứng trên hóa đơn.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid dong(SessionContext s,String hd) {
        kiemTraXem(s,hd);
        return Sql.read(DONG_DIEU_TRI,hd);
    }
    /**
     * Kiểm tra quyền xem hóa đơn đang tra cứu.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     */
    private static void kiemTraXem(SessionContext s,String hd) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY,ChucVu.BAC_SI);
        if(s.getChucVu()==ChucVu.BAC_SI && Sql.read("SELECT 1 FROM HoaDon h JOIN PhieuKham p ON p.maBenhNhan=h.maBenhNhan WHERE h.maHoaDon=? AND p.maNhanVien=?",hd,s.getMaNhanVien()).rows().isEmpty())
            throw new SecurityException("Phiếu khám thuộc nha sĩ khác.");
    }
    /**
     * Tra các lần thu tiền của hóa đơn.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid dot(SessionContext s,String hd) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read(DOT_THU,hd);
    }
    /**
     * Tra mã hóa đơn liên kết với phiếu khám.
     * @param s phiên đăng nhập của nhân viên
     * @param pk mã phiếu khám
     * @return mã hóa đơn gắn với phiếu khám
     */
    public static String hoaDonCuaPhieu(SessionContext s,String pk) {
        KhamBenh_BUS.kiemTraLichSu(s,pk);
        return Sql.transaction(c -> Sql.one(c,"SELECT maHoaDon FROM HoaDon WHERE maPhieuKham=?",pk));
    }
    /** Truy vấn khóa ca của thu ngân trong lúc ghi nhận giao dịch. */
    private static final String KHOA_CA="SELECT maCa FROM CaThuNgan WITH(UPDLOCK,HOLDLOCK) WHERE trangThai='DANG_MO' AND maNhanVien=?";
    /**
     * Xác định ca đang mở của thu ngân trên kết nối hiện tại.
     * @param c kết nối JDBC đang dùng
     * @param s phiên đăng nhập của nhân viên
     * @return mã ca đang mở của thu ngân
     */
    private static String caMo(Connection c,SessionContext s) throws SQLException {
        String ca=Sql.one(c,KHOA_CA,s.getMaNhanVien());
        if(ca==null) throw new IllegalStateException("Hãy nhận ca của bạn trước.");
        return ca;
    }
    /**
     * Kiểm tra ca hiện tại.
     * @param c kết nối JDBC đang dùng
     * @param s phiên đăng nhập của nhân viên
     * @param ca ca làm việc
     */
    private static void kiemTraCaHienTai(Connection c,SessionContext s,String ca) throws SQLException {
        String shift=TiepNhan_BUS.caLuc(java.time.LocalTime.now());
        if(Sql.one(c,"SELECT l.maNhanVien FROM LichLam l WITH(HOLDLOCK) JOIN NhanVien n ON n.maNhanVien=l.maNhanVien JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE l.maNhanVien=? AND l.ngay=? AND l.ca=? AND n.chucVu='LE_TAN' AND n.conLamViec=1 AND t.trangThai='HOAT_DONG'",s.getMaNhanVien(),LocalDate.now(),shift)==null)
            throw new IllegalStateException("Bạn chưa có lịch làm ca hiện tại. Quản lý cần phân ca trước khi nhận ca hoặc thu tiền.");
        if(ca!=null) {
            String opened=Sql.one(c,"SELECT thoiGianMo FROM CaThuNgan WHERE maCa=?",ca);
            var start=java.time.LocalDateTime.parse(opened.replace(' ','T'));
            if(!start.toLocalDate().equals(LocalDate.now())||!TiepNhan_BUS.caLuc(start.toLocalTime()).equals(shift))
                throw new IllegalStateException("Ca thu ngân đã qua ngày hoặc qua ca làm việc. Chốt ca cũ rồi nhận ca hiện tại.");
        }
    }
    /**
     * Tra lịch phân công để xác định ca thu ngân có thể nhận.
     * @param s phiên đăng nhập của nhân viên
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid lichNhanCa(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        return Sql.read("SELECT ca,ngay FROM LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",s.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(java.time.LocalTime.now()));
    }
    /**
     * Tra thông tin ca đang mở tại quầy thu ngân.
     * @param s phiên đăng nhập của nhân viên
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid quayDangMo(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read("SELECT c.maCa,c.maNhanVien,n.hoTen,c.thoiGianMo FROM CaThuNgan c JOIN NhanVien n ON n.maNhanVien=c.maNhanVien WHERE c.trangThai='DANG_MO'");
    }
    /**
     * Khóa bản ghi hóa đơn trong giao dịch thu tiền.
     * @param c kết nối JDBC đang dùng
     * @param hd mã hóa đơn
     */
    private static void khoaHoaDon(Connection c,String hd) throws SQLException {
        if(Sql.one(c,"SELECT maHoaDon FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maHoaDon=? AND EXISTS(SELECT 1 FROM PhieuKham p WHERE p.maPhieuKham=HoaDon.maPhieuKham AND p.trangThai='HOAN_TAT')",hd)==null)
            throw new IllegalArgumentException("Chọn hóa đơn của lượt khám đã hoàn tất.");
    }
    /**
     * Ghi lần thanh toán và cập nhật số dư hóa đơn trong ca đang mở.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @param soTien số tiền của giao dịch
     * @param hinhThuc hình thức thanh toán
     */
    public static void thu(SessionContext s,String hd,BigDecimal soTien,String hinhThuc) {
        thu(s,hd,soTien,hinhThuc,null);
    }
    /**
     * Kiểm tra hóa đơn có được phép đặt cọc / thu theo đợt hay không.
     * Quy tắc chuẩn:
     * 1) Thủ thuật đã Hoàn thành (XONG) -> BẮT BUỘC thanh toán đủ 100% (không ghi nợ).
     * 2) Chỉ cho phép đặt cọc / trả theo đợt khi hóa đơn thuộc liệu trình ĐANG điều trị nhiều buổi (trangThai = 'DANG',
     * ví dụ Niềng răng trọn gói, Implant 2 giai đoạn...) hoặc đã có đợt cọc/thu trước (đang theo dõi ở tab Còn nợ).
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @return true nếu hóa đơn được phép thanh toán qua nhiều lần
     */
    public static boolean choPhepTraTheoDot(SessionContext s, String hd) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.LE_TAN, ChucVu.QUAN_LY);
        return Sql.transaction(c -> choPhepTraTheoDot(c, hd));
    }

    /**
     * Kiểm tra hóa đơn có liệu trình được phép thu nhiều đợt.
     * @param c kết nối JDBC đang dùng
     * @param hd mã hóa đơn
     * @return true nếu hóa đơn được phép thanh toán qua nhiều lần
     */
    private static boolean choPhepTraTheoDot(Connection c, String hd) throws SQLException {
        return Sql.one(c, """
            SELECT TOP 1 1
            FROM SoHoaDon s
            WHERE s.maHoaDon = ? AND (
                s.daThu > 0
                OR EXISTS (
                    SELECT 1 FROM DongDieuTri d
                    JOIN ChiTietDieuTriRang r ON r.maKeHoach = d.maKeHoach AND r.maPhieuKham = s.maPhieuKham
                    WHERE d.maHoaDon = s.maHoaDon AND r.trangThai = 'DANG'
                )
            )
            """, hd) != null;
    }

    /**
     * Ghi lần thanh toán và cập nhật số dư hóa đơn trong ca đang mở.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @param soTien số tiền của giao dịch
     * @param hinhThuc hình thức thanh toán
     * @param duNoDaXem số dư lúc mở hóa đơn để đối chiếu khi thu
     */
    public static void thu(SessionContext s,String hd,BigDecimal soTien,String hinhThuc,BigDecimal duNoDaXem) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        if(soTien.signum()<=0 || soTien.scale()>2 || !Set.of("TIEN_MAT","CHUYEN_KHOAN").contains(hinhThuc))
            throw new IllegalArgumentException("Kiểm tra số tiền và hình thức thu.");
        Sql.transaction(c -> {
            String ca=caMo(c,s);
            kiemTraCaHienTai(c,s,ca);
            khoaHoaDon(c,hd);
            BigDecimal no=new BigDecimal(Sql.one(c,"SELECT conNo FROM SoHoaDon WHERE maHoaDon=?",hd));
            // Đối chiếu dư nợ với lúc mở biểu mẫu để phát hiện lần thu từ quầy khác.
            if(duNoDaXem!=null && no.compareTo(duNoDaXem)!=0)
                throw new IllegalStateException("Số dư vừa thay đổi. Làm mới hóa đơn và kiểm tra lại.");
            if(soTien.compareTo(no)>0) throw new IllegalArgumentException("Số thu vượt dư nợ "+no.toPlainString());
            if(soTien.compareTo(no)<0 && !choPhepTraTheoDot(c,hd))
                throw new IllegalArgumentException("Dịch vụ đã hoàn thành bắt buộc thanh toán đủ 100% ("
                        + util.FormatUtil.tien(no) + "). Chỉ liệu trình Đang điều trị nhiều buổi mới được đặt cọc / thu theo đợt.");
            Sql.update(c,"INSERT DotThanhToan(maHoaDon,soTien,hinhThuc,maNhanVien,maCa) VALUES(?,?,?,?,?)",hd,soTien,hinhThuc,s.getMaNhanVien(),ca);
            if(no.compareTo(soTien)==0) Sql.update(c,"UPDATE HoaDon SET daThanhToan=1 WHERE maHoaDon=?",hd);
            return null;
        });
    }
    /**
     * Mở lại hóa đơn và lưu lý do điều chỉnh.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @param lyDo lý do
     */
    public static void moLai(SessionContext s,String hd,String lyDo) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        if(lyDo.isBlank()) throw new IllegalArgumentException("Ghi lý do mở lại phiếu.");
        Sql.transaction(c->{
            khoaHoaDon(c,hd);
            if(Sql.one(c,"SELECT TOP 1 id FROM DotThanhToan WHERE maHoaDon=?",hd)!=null)
                throw new IllegalStateException("Hóa đơn đã có đợt thu. Giữ nguyên chứng từ đã thu.");
            var row=Sql.query(c,"SELECT p.maPhieuKham,p.maPhong,p.maNhanVien FROM PhieuKham p JOIN HoaDon h ON h.maPhieuKham=p.maPhieuKham WHERE h.maHoaDon=?",hd).rows().getFirst();
            Sql.one(c,"SELECT maNhanVien FROM NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=?",row.get(2));
            if(Sql.one(c,"SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maNhanVien=? AND trangThai='DANG_KHAM'",row.get(2))!=null)
                throw new IllegalStateException("Bác sĩ đang khám bệnh nhân khác.");
            String bn=Sql.one(c,"SELECT b.maBenhNhan FROM BenhNhan b WITH(UPDLOCK,HOLDLOCK) JOIN HoaDon h ON h.maBenhNhan=b.maBenhNhan WHERE h.maHoaDon=?",hd);
            if(Sql.one(c,"SELECT TOP 1 maPhieuKham FROM PhieuKham WHERE maBenhNhan=? AND (trangThai='DANG_KHAM' OR (trangThai='CHO_KHAM' AND ngayKham=?))",bn,LocalDate.now())!=null)
                throw new IllegalStateException("Bệnh nhân đang có lượt khám khác.");
            dao.PhongKham_DAO.khoaPhong(c,row.get(1));
            if(dao.PhieuKham_DAO.coPhieuDangKham(c,row.get(1))) throw new IllegalStateException("Ghế đang có bệnh nhân.");
            dao.GhiNhanKham_DAO.ghiNhatKy(c,row.get(0),s.getMaNhanVien(),"MO_LAI",lyDo,null);
            if(Sql.update(c,"UPDATE PhieuKham SET trangThai='DANG_KHAM',phienBan=phienBan+1 WHERE maPhieuKham=? AND trangThai='HOAN_TAT'",row.get(0))!=1)
                throw new IllegalStateException("Phiếu đã đổi trạng thái.");
            return null;
        });
    }
    /**
     * Ghi khoản giảm trên hóa đơn được chọn.
     * @param s phiên đăng nhập của nhân viên
     * @param hd mã hóa đơn
     * @param tien số tiền giảm trên hóa đơn
     */
    public static void giamGia(SessionContext s,String hd,BigDecimal tien) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY);
        Sql.transaction(c -> {
            khoaHoaDon(c,hd);
            int n=Sql.update(c,"""
                UPDATE h SET giamGia=?, daThanhToan=CASE WHEN v.tong+v.giamGia=? THEN 1 ELSE 0 END
                FROM HoaDon h JOIN SoHoaDon v ON v.maHoaDon=h.maHoaDon
                WHERE h.maHoaDon=? AND v.daThu=0 AND ? BETWEEN 0 AND v.tong+v.giamGia
                """,tien,tien,hd,tien);
            if(n!=1 || tien.scale()>2) throw new IllegalArgumentException("Chỉ duyệt giảm giá trong giá trị hóa đơn trước lần thu đầu.");
            return null;
        });
    }
    /**
     * Ghi nhận nhân viên bắt đầu ca thu ngân.
     * @param s phiên đăng nhập của nhân viên
     */
    public static void nhanCa(SessionContext s) {
        nhanCa(s,LocalDate.now(),TiepNhan_BUS.caLuc(java.time.LocalTime.now()));
    }
    /**
     * Ghi nhận nhân viên bắt đầu ca thu ngân.
     * @param s phiên đăng nhập của nhân viên
     * @param ngay ngày cần xử lý
     * @param ca ca làm việc
     */
    public static void nhanCa(SessionContext s,LocalDate ngay,String ca) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        Sql.transaction(c -> {
            if(!LocalDate.now().equals(ngay)||!TiepNhan_BUS.caLuc(java.time.LocalTime.now()).equals(ca))throw new IllegalArgumentException("Chỉ nhận ca làm việc hiện tại.");
            kiemTraCaHienTai(c,s,null);
            if(Sql.one(c,"SELECT maCa FROM CaThuNgan WITH(UPDLOCK,HOLDLOCK) WHERE trangThai='DANG_MO'")!=null)
                throw new IllegalStateException("Quầy đang có ca mở.");
            Sql.update(c,"INSERT CaThuNgan(maCa,maNhanVien,thoiGianMo,trangThai) VALUES(?,?,SYSDATETIME(),'DANG_MO')",
                    BoDem_DAO.layMaMoi(c,"KC",LocalDate.now()),s.getMaNhanVien());
            return null;
        });
    }
    /**
     * Đối chiếu số tiền và ghi nhận bàn giao ca thu ngân.
     * @param s phiên đăng nhập của nhân viên
     * @param nguoiNhan mã người nhận bàn giao
     */
    public static void chot(SessionContext s,String nguoiNhan) {
        chot(s,nguoiNhan,null,null);
    }
    /**
     * Tra danh sách nhân viên có thể nhận bàn giao.
     * @param s phiên đăng nhập của nhân viên
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid nguoiNhanCa(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        return Sql.read("SELECT n.maNhanVien,n.hoTen FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.conLamViec=1 AND t.trangThai='HOAT_DONG' AND n.chucVu IN ('LE_TAN','QUAN_LY') AND n.maNhanVien<>? ORDER BY n.hoTen",s.getMaNhanVien());
    }
    /**
     * Đối chiếu số liệu và bàn giao ca của nhân viên.
     * @param s phiên đăng nhập của nhân viên
     * @param nguoiNhan mã người nhận bàn giao
     * @param ca ca làm việc
     * @param daXem giá trị đã đọc trước khi cập nhật
     */
    public static void chotChoNhanVien(SessionContext s,String nguoiNhan,String ca,BigDecimal daXem) {
        var nv=nguoiNhanCa(s).rows().stream().filter(r->r.get(0).equals(nguoiNhan)).findFirst()
                .orElseThrow(()->new IllegalArgumentException("Chọn nhân viên nhận bàn giao đang làm việc."));
        chot(s,nv.get(0),ca,daXem);
    }
    /**
     * Đối chiếu số tiền và ghi nhận bàn giao ca thu ngân.
     * @param s phiên đăng nhập của nhân viên
     * @param nguoiNhan mã người nhận bàn giao
     * @param maCa mã ca
     * @param daDoiChieu số tiền đã kiểm đếm khi bàn giao
     */
    public static void chot(SessionContext s,String nguoiNhan,String maCa,BigDecimal daDoiChieu) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        if(nguoiNhan==null||nguoiNhan.isBlank()) throw new IllegalArgumentException("Chọn người nhận bàn giao.");
        Sql.transaction(c -> {
            String ca=caMo(c,s);
            String receiver=Sql.one(c,"SELECT CONCAT(n.maNhanVien,N' · ',n.hoTen) FROM NhanVien n WITH(HOLDLOCK) JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.maNhanVien=? AND n.maNhanVien<>? AND n.conLamViec=1 AND t.trangThai='HOAT_DONG' AND n.chucVu IN ('LE_TAN','QUAN_LY')",nguoiNhan,s.getMaNhanVien());
            if(receiver==null)throw new IllegalArgumentException("Chọn lễ tân hoặc quản lý đang làm việc, khác người chốt ca.");
            // Đọc lại tổng tiền trong giao dịch chốt ca để phát hiện khoản thu sau lúc kiểm đếm.
            if(maCa!=null && (!maCa.equals(ca) || daDoiChieu==null || daDoiChieu.compareTo(new BigDecimal(Sql.one(c,"SELECT COALESCE(SUM(soTien),0) FROM DotThanhToan WHERE maCa=?",ca)))!=0))
                throw new IllegalStateException("Bảng kê vừa thay đổi. Làm mới để đối chiếu trước khi chốt.");
            Sql.update(c,"""
                UPDATE CaThuNgan SET trangThai='DA_CHOT',thoiGianChot=SYSDATETIME(),nguoiNhan=?,
                  tienMat=a.tm,chuyenKhoan=a.ck,the=a.the,doanhThuDichVu=a.tm+a.ck+a.the,phiThuHo=0
                FROM CaThuNgan CROSS APPLY(SELECT
                  COALESCE(SUM(CASE WHEN hinhThuc='TIEN_MAT' THEN soTien END),0) tm,
                  COALESCE(SUM(CASE WHEN hinhThuc='CHUYEN_KHOAN' THEN soTien END),0) ck,
                  COALESCE(SUM(CASE WHEN hinhThuc='THE' THEN soTien END),0) the
                  FROM DotThanhToan WHERE maCa=? AND maNhanVien=?)a WHERE CaThuNgan.maCa=?
                """,receiver,ca,s.getMaNhanVien(),ca);
            return null;
        });
    }
    /**
     * Quản lý chốt ca thay khi lễ tân ca trước quên chốt khiến quầy thu ngân bị khóa.
     * @param s phiên đăng nhập của nhân viên
     * @param maCa mã ca
     * @param lyDo lý do
     */
    public static void chotCaThay(SessionContext s, String maCa, String lyDo) {
        QuyenUtil.kiemTraQuyen(s, ChucVu.QUAN_LY);
        if (maCa == null || maCa.isBlank()) throw new IllegalArgumentException("Chọn ca đang mở cần chốt thay.");
        String reason = lyDo == null ? "" : lyDo.trim();
        if (reason.isBlank()) throw new IllegalArgumentException("Nhập lý do chốt ca thay để lưu nhật ký đối soát.");
        if (reason.length() > 500) throw new IllegalArgumentException("Lý do tối đa 500 ký tự.");
        Sql.transaction(c -> {
            var rows = Sql.query(c, """
                SELECT c.maNhanVien, n.hoTen
                FROM CaThuNgan c WITH(UPDLOCK,HOLDLOCK)
                JOIN NhanVien n ON n.maNhanVien=c.maNhanVien
                WHERE c.maCa=? AND c.trangThai='DANG_MO'
                """, maCa).rows();
            if (rows.isEmpty()) throw new IllegalStateException("Ca thu ngân không còn ở trạng thái đang mở.");
            String nvMo = rows.getFirst().get(0);
            String tenNvMo = rows.getFirst().get(1);
            String receiver = s.getMaNhanVien() + " · " + s.getHoTen() + " (QL chốt thay)";
            if (receiver.length() > 150) receiver = receiver.substring(0, 150);
            Sql.update(c, """
                UPDATE CaThuNgan SET trangThai='DA_CHOT',thoiGianChot=SYSDATETIME(),nguoiNhan=?,
                  tienMat=a.tm,chuyenKhoan=a.ck,the=a.the,doanhThuDichVu=a.tm+a.ck+a.the,phiThuHo=0
                FROM CaThuNgan CROSS APPLY(SELECT
                  COALESCE(SUM(CASE WHEN hinhThuc='TIEN_MAT' THEN soTien END),0) tm,
                  COALESCE(SUM(CASE WHEN hinhThuc='CHUYEN_KHOAN' THEN soTien END),0) ck,
                  COALESCE(SUM(CASE WHEN hinhThuc='THE' THEN soTien END),0) the
                  FROM DotThanhToan WHERE maCa=?)a WHERE CaThuNgan.maCa=?
                """, receiver, maCa, maCa);
            String chiTiet = String.format("Quản lý %s chốt thay ca %s của lễ tân %s (%s)",
                    s.getHoTen(), maCa, tenNvMo, nvMo);
            Sql.update(c, """
                INSERT INTO NhatKyNghiepVu(maNhanVienThucHien, loaiNghiepVu, doiTuong, chiTiet, lyDo)
                VALUES(?, 'CHOT_CA_THAY', ?, ?, ?)
                """, s.getMaNhanVien(), maCa, chiTiet, reason);
            return null;
        });
    }

    /**
     * Tra lịch sử các ca thu ngân.
     * @param s phiên đăng nhập của nhân viên
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid ca(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read("""
            SELECT c.maCa [Mã ca],c.maNhanVien [Mã NV],c.thoiGianMo [Mở ca],c.thoiGianChot [Chốt ca],
              a.tm [Tiền mặt],a.ck [Chuyển khoản],a.theCu [Thẻ cũ],a.tong [Tổng thực thu],c.nguoiNhan [Người nhận],n.hoTen [Nhân viên]
            FROM CaThuNgan c JOIN NhanVien n ON n.maNhanVien=c.maNhanVien
            CROSS APPLY(SELECT COALESCE(SUM(soTien),0) tong,
              COALESCE(SUM(CASE WHEN hinhThuc='TIEN_MAT' THEN soTien END),0) tm,
              COALESCE(SUM(CASE WHEN hinhThuc='CHUYEN_KHOAN' THEN soTien END),0) ck,
              COALESCE(SUM(CASE WHEN hinhThuc='THE' THEN soTien END),0) theCu
              FROM DotThanhToan WHERE maCa=c.maCa)a
            WHERE (?=1 OR c.maNhanVien=?) ORDER BY c.thoiGianMo DESC,c.maCa DESC
            """,s.getChucVu()==ChucVu.QUAN_LY?1:0,s.getMaNhanVien());
    }

    /**
     * Tra các lần thu thuộc ca để lập bảng kê bàn giao.
     * @param s phiên đăng nhập của nhân viên
     * @param ca ca làm việc
     * @return bảng kết quả gồm tên cột và các dòng dữ liệu
     */
    public static Sql.Grid bangKe(SessionContext s,String ca) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read("""
            SELECT t.maHoaDon [Mã HĐ],t.thoiDiem [Thời điểm thu],b.hoTen [Bệnh nhân],
              CASE t.hinhThuc WHEN 'TIEN_MAT' THEN N'Tiền mặt' WHEN 'THE' THEN N'Thẻ' ELSE N'Chuyển khoản' END [Hình thức],
              t.soTien [Thực thu],n.hoTen [Người thu]
            FROM DotThanhToan t JOIN HoaDon h ON h.maHoaDon=t.maHoaDon JOIN BenhNhan b ON b.maBenhNhan=h.maBenhNhan
            JOIN NhanVien n ON n.maNhanVien=t.maNhanVien JOIN CaThuNgan c ON c.maCa=t.maCa
            WHERE t.maCa=? AND (?=1 OR c.maNhanVien=?) ORDER BY t.thoiDiem,t.id
            """,ca,s.getChucVu()==ChucVu.QUAN_LY?1:0,s.getMaNhanVien());
    }
}
