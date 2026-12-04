package bus;

import dao.BoDem_DAO;
import dao.Sql;
import entity.*;
import util.QuyenUtil;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public final class SoThu_BUS {
    private SoThu_BUS() {}
    public record Dong(String dichVu, String ten, String rang, int soLuong, BigDecimal gia) {}
    public static List<Dong> tachDong(List<ChiDinhDichVu> ds) {
        List<Dong> result = new ArrayList<>();
        for (ChiDinhDichVu dv : ds) {
            if (!dv.getChiTietRang().isEmpty()) {
                for (var r : dv.getChiTietRang().values())
                    if (r.getTrangThai() == DieuTriRang.TrangThai.XONG)
                        result.add(new Dong(dv.getMaDichVu(), dv.getTenDichVu(), r.getRang(), 1, r.getGia()));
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

    public static BigDecimal tongChuyen(SessionContext s,PhieuKham pk,List<Dong> dong,Map<String,BigDecimal> giaRang) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.BAC_SI);
        BigDecimal tong=BigDecimal.ZERO;
        for(Dong d:dong) tong=tong.add(giaRang.getOrDefault(d.dichVu()+"/"+d.rang(),d.gia()).multiply(BigDecimal.valueOf(d.soLuong())));
        String giam=Sql.transaction(c->Sql.one(c,"SELECT giamGia FROM HoaDon WHERE maPhieuKham=?",pk.getMaPhieuKham()));
        return giam==null?tong:tong.subtract(new BigDecimal(giam));
    }

    /** Gọi sau khi đã lưu điều trị, trong cùng giao dịch với hoàn tất phiếu. */
    static BigDecimal phatHanh(Connection c, PhieuKham pk, List<ChiDinhDichVu> dv, Map<String,BigDecimal> giaRang) throws SQLException {
        String hd = Sql.one(c,"SELECT maHoaDon FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maPhieuKham=?",pk.getMaPhieuKham());
        if (hd==null) {
            hd=BoDem_DAO.layMaMoi(c,"HD",LocalDate.now());
            Sql.update(c,"INSERT HoaDon(maHoaDon,maPhieuKham,maBenhNhan,maNhanVien,ngayThu,hinhThucThanhToan) VALUES(?,?,?,?,SYSDATETIME(),'TIEN_MAT')",
                    hd,pk.getMaPhieuKham(),pk.getMaBenhNhan(),pk.getMaNhanVien());
        } else {
            if(Sql.one(c,"SELECT TOP 1 id FROM DotThanhToan WHERE maHoaDon=?",hd)!=null)
                throw new IllegalStateException("Hóa đơn đã có đợt thu.");
            Sql.update(c,"DELETE DongDieuTri WHERE maHoaDon=?",hd);
        }
        BigDecimal tong=BigDecimal.ZERO;
        for (Dong d : tachDong(dv)) {
            BigDecimal gia = d.rang().isEmpty() ? d.gia() : giaRang.getOrDefault(d.dichVu()+"/"+d.rang(),d.gia());
            if (gia==null || gia.signum()<0 || gia.scale()>2) throw new IllegalArgumentException("Đơn giá không hợp lệ.");
            Sql.update(c,"INSERT DongDieuTri(maHoaDon,maDichVu,tenDichVu,soRang,soLuong,donGia) VALUES(?,?,?,?,?,?)",
                    hd,d.dichVu(),d.ten(),d.rang().isEmpty()?null:d.rang(),d.soLuong(),gia);
            tong=tong.add(gia.multiply(BigDecimal.valueOf(d.soLuong())));
        }
        if(Sql.update(c,"UPDATE HoaDon SET daThanhToan=CASE WHEN giamGia=? THEN 1 ELSE 0 END WHERE maHoaDon=? AND giamGia<=?",tong,hd,tong)!=1)
            throw new IllegalArgumentException("Giá trị sau sửa thấp hơn giảm giá đã duyệt.");
        return new BigDecimal(Sql.one(c,"SELECT tong FROM SoHoaDon WHERE maHoaDon=?",hd));

    }

    public static Sql.Grid danhSach(SessionContext s, String tuKhoa, String tt, LocalDate tu, LocalDate den) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        if (den != null && tu != null && den.isBefore(tu)) throw new IllegalArgumentException("Ngày kết thúc trước ngày bắt đầu.");
        return hoaDon(tuKhoa,tt,tu,den,false);
    }

    public static Sql.Grid conNo(SessionContext s,String tuKhoa) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return hoaDon(tuKhoa,"Tất cả",null,null,true);
    }
    public static Sql.Grid choThu(SessionContext s,String tuKhoa) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return hoaDon(tuKhoa,"Chờ thu cuối lượt",null,null,false);
    }

    private static Sql.Grid hoaDon(String tuKhoa,String tt,LocalDate tu,LocalDate den,boolean congNo) {
        String k="%"+tuKhoa.trim().replace("!","!!").replace("%","!%").replace("_","!_").replace("[","![")+"%";
        String sql="""
            SELECT h.maHoaDon [Mã HĐ],h.maPhieuKham [Phiếu],h.maBenhNhan [Mã BN],h.hoTen [Bệnh nhân],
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
    public record PhieuThu(List<String> hoaDon,Sql.Grid dichVu,Sql.Grid dotThu) {}

    public static PhieuThu phieuThu(SessionContext s,String hd) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.transaction(c->{
            // Các đợt thu và duyệt giảm giá đều khóa dòng HoaDon trước khi ghi.
            if(Sql.one(c,"SELECT maHoaDon FROM HoaDon WITH(HOLDLOCK) WHERE maHoaDon=?",hd)==null)
                throw new IllegalArgumentException("Hóa đơn không còn tồn tại.");
            var header=Sql.query(c,"""
                    SELECT h.maHoaDon,CAST(h.ngayLap AS date),h.hoTen,h.maBenhNhan,b.soDienThoai,
                           h.giamGia,h.tong,h.daThu,h.conNo
                    FROM SoHoaDon h JOIN BenhNhan b ON b.maBenhNhan=h.maBenhNhan WHERE h.maHoaDon=?
                    """,hd).rows().getFirst();
            return new PhieuThu(header,Sql.query(c,DONG_DIEU_TRI,hd),Sql.query(c,DOT_THU,hd));
        });
    }

    private static final String DONG_DIEU_TRI="SELECT tenDichVu [Dịch vụ],soRang [Răng],soLuong [SL],donGia [Đơn giá],soLuong*donGia [Thành tiền] FROM DongDieuTri WHERE maHoaDon=? ORDER BY id";
    private static final String DOT_THU="""
            SELECT thoiDiem [Thời điểm],soTien [Số tiền],
                CASE hinhThuc WHEN 'TIEN_MAT' THEN N'Tiền mặt' WHEN 'THE' THEN N'Thẻ' ELSE N'Chuyển khoản' END [Hình thức],
                maNhanVien [Người thu],maCa [Ca] FROM DotThanhToan WHERE maHoaDon=? ORDER BY id
            """;
    public static Sql.Grid dong(SessionContext s,String hd) {
        kiemTraXem(s,hd);
        return Sql.read(DONG_DIEU_TRI,hd);
    }
    private static void kiemTraXem(SessionContext s,String hd) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY,ChucVu.BAC_SI);
        if(s.getChucVu()==ChucVu.BAC_SI && Sql.read("SELECT 1 FROM HoaDon h JOIN PhieuKham p ON p.maBenhNhan=h.maBenhNhan WHERE h.maHoaDon=? AND p.maNhanVien=?",hd,s.getMaNhanVien()).rows().isEmpty())
            throw new SecurityException("Phiếu khám thuộc nha sĩ khác.");
    }
    public static Sql.Grid dot(SessionContext s,String hd) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read(DOT_THU,hd);
    }
    public static String hoaDonCuaPhieu(SessionContext s,String pk) {
        KhamBenh_BUS.kiemTraLichSu(s,pk);
        return Sql.transaction(c -> Sql.one(c,"SELECT maHoaDon FROM HoaDon WHERE maPhieuKham=?",pk));
    }
    private static final String KHOA_CA="SELECT maCa FROM CaThuNgan WITH(UPDLOCK,HOLDLOCK) WHERE trangThai='DANG_MO' AND maNhanVien=?";
    private static String caMo(Connection c,SessionContext s) throws SQLException {
        String ca=Sql.one(c,KHOA_CA,s.getMaNhanVien());
        if(ca==null) throw new IllegalStateException("Hãy nhận ca của bạn trước.");
        return ca;
    }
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
    public static Sql.Grid lichNhanCa(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        return Sql.read("SELECT ca,ngay FROM LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",s.getMaNhanVien(),LocalDate.now(),TiepNhan_BUS.caLuc(java.time.LocalTime.now()));
    }
    public static Sql.Grid quayDangMo(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read("SELECT c.maCa,c.maNhanVien,n.hoTen,c.thoiGianMo FROM CaThuNgan c JOIN NhanVien n ON n.maNhanVien=c.maNhanVien WHERE c.trangThai='DANG_MO'");
    }
    private static void khoaHoaDon(Connection c,String hd) throws SQLException {
        if(Sql.one(c,"SELECT maHoaDon FROM HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE maHoaDon=? AND EXISTS(SELECT 1 FROM PhieuKham p WHERE p.maPhieuKham=HoaDon.maPhieuKham AND p.trangThai='HOAN_TAT')",hd)==null)
            throw new IllegalArgumentException("Chọn hóa đơn của lượt khám đã hoàn tất.");
    }
    public static void thu(SessionContext s,String hd,BigDecimal soTien,String hinhThuc) {
        thu(s,hd,soTien,hinhThuc,null);
    }
    public static void thu(SessionContext s,String hd,BigDecimal soTien,String hinhThuc,BigDecimal duNoDaXem) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        if(soTien.signum()<=0 || soTien.scale()>2 || !Set.of("TIEN_MAT","CHUYEN_KHOAN").contains(hinhThuc))
            throw new IllegalArgumentException("Kiểm tra số tiền và hình thức thu.");
        Sql.transaction(c -> {
            String ca=caMo(c,s);
            kiemTraCaHienTai(c,s,ca);
            khoaHoaDon(c,hd);
            BigDecimal no=new BigDecimal(Sql.one(c,"SELECT conNo FROM SoHoaDon WHERE maHoaDon=?",hd));
            if(duNoDaXem!=null && no.compareTo(duNoDaXem)!=0)
                throw new IllegalStateException("Số dư vừa thay đổi. Làm mới hóa đơn và kiểm tra lại.");
            if(soTien.compareTo(no)>0) throw new IllegalArgumentException("Số thu vượt dư nợ "+no.toPlainString());
            Sql.update(c,"INSERT DotThanhToan(maHoaDon,soTien,hinhThuc,maNhanVien,maCa) VALUES(?,?,?,?,?)",hd,soTien,hinhThuc,s.getMaNhanVien(),ca);
            if(no.compareTo(soTien)==0) Sql.update(c,"UPDATE HoaDon SET daThanhToan=1 WHERE maHoaDon=?",hd);
            return null;
        });
    }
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
    public static void nhanCa(SessionContext s) {
        nhanCa(s,LocalDate.now(),TiepNhan_BUS.caLuc(java.time.LocalTime.now()));
    }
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
    public static void chot(SessionContext s,String nguoiNhan) {
        chot(s,nguoiNhan,null,null);
    }
    public static Sql.Grid nguoiNhanCa(SessionContext s) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        return Sql.read("SELECT n.maNhanVien,n.hoTen FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.conLamViec=1 AND t.trangThai='HOAT_DONG' AND n.chucVu IN ('LE_TAN','QUAN_LY') AND n.maNhanVien<>? ORDER BY n.hoTen",s.getMaNhanVien());
    }
    public static void chotChoNhanVien(SessionContext s,String nguoiNhan,String ca,BigDecimal daXem) {
        var nv=nguoiNhanCa(s).rows().stream().filter(r->r.get(0).equals(nguoiNhan)).findFirst()
                .orElseThrow(()->new IllegalArgumentException("Chọn nhân viên nhận bàn giao đang làm việc."));
        chot(s,nv.get(0),ca,daXem);
    }
    public static void chot(SessionContext s,String nguoiNhan,String maCa,BigDecimal daDoiChieu) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN);
        if(nguoiNhan==null||nguoiNhan.isBlank()) throw new IllegalArgumentException("Chọn người nhận bàn giao.");
        Sql.transaction(c -> {
            String ca=caMo(c,s);
            String receiver=Sql.one(c,"SELECT CONCAT(n.maNhanVien,N' · ',n.hoTen) FROM NhanVien n WITH(HOLDLOCK) JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.maNhanVien=? AND n.maNhanVien<>? AND n.conLamViec=1 AND t.trangThai='HOAT_DONG' AND n.chucVu IN ('LE_TAN','QUAN_LY')",nguoiNhan,s.getMaNhanVien());
            if(receiver==null)throw new IllegalArgumentException("Chọn lễ tân hoặc quản lý đang làm việc, khác người chốt ca.");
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
