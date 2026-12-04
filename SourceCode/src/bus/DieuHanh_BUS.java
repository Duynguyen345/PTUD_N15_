package bus;

import dao.BoDem_DAO;
import dao.Sql;
import entity.*;
import util.QuyenUtil;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;

public final class DieuHanh_BUS {
    private DieuHanh_BUS() {}
    private static void quanLy(SessionContext s) { QuyenUtil.kiemTraQuyen(s,ChucVu.QUAN_LY); }
    private static void leTan(SessionContext s) { QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN); }
    public static Sql.Grid nhanVien(SessionContext s,boolean nhaSi) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.QUAN_LY);
        return Sql.read("SELECT n.maNhanVien [Mã],n.hoTen [Họ tên],n.chuyenKhoa [Chuyên khoa] FROM NhanVien n JOIN TaiKhoan t ON t.maNhanVien=n.maNhanVien WHERE n.conLamViec=1 AND t.trangThai='HOAT_DONG' AND n.chucVu IN ('BAC_SI','LE_TAN','QUAN_LY') AND (?=0 OR n.chucVu='BAC_SI') ORDER BY hoTen",nhaSi?1:0);
    }
    public static void chuyenKhoa(SessionContext s,String nv,String ck) {
        quanLy(s);
        if(Sql.transaction(c->Sql.update(c,"UPDATE NhanVien SET chuyenKhoa=? WHERE maNhanVien=? AND chucVu='BAC_SI'",ck,nv))!=1)
            throw new IllegalArgumentException("Chọn nha sĩ.");
    }
    public static Sql.Grid lichLam(SessionContext s,LocalDate ngay) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.BAC_SI,ChucVu.QUAN_LY);
        LocalDate dau=ngay.with(java.time.DayOfWeek.MONDAY);
        return Sql.read("SELECT l.ngay [Ngày],l.ca [Ca],n.hoTen [Nhân viên],l.maPhong [Phòng],l.ghiChu [Ghi chú] FROM LichLam l JOIN NhanVien n ON n.maNhanVien=l.maNhanVien WHERE (?=1 OR l.maNhanVien=?) AND n.chucVu IN ('BAC_SI','LE_TAN','QUAN_LY') AND ngay BETWEEN ? AND ? ORDER BY ngay,ca,hoTen",
                s.getChucVu()==ChucVu.QUAN_LY?1:0,s.getMaNhanVien(),dau,dau.plusDays(6));
    }
    public static void xepCa(SessionContext s,String nv,LocalDate ngay,String ca,String note) {
        xepCa(s,nv,ngay,ca,note,null);
    }
    public static void xepCa(SessionContext s,String nv,LocalDate ngay,String ca,String note,String phong) {
        quanLy(s);
        if(!Set.of("Sáng","Chiều","Tối").contains(ca)) throw new IllegalArgumentException("Chọn ca làm việc.");
        Sql.transaction(c-> {
            if(Sql.one(c,"SELECT 1 FROM LichLam WITH(UPDLOCK,HOLDLOCK) WHERE maNhanVien=? AND ngay=? AND ca=?",nv,ngay,ca)!=null)
                throw new IllegalArgumentException("Nhân viên đã được xếp ca này.");
            String role=Sql.one(c,"SELECT chucVu FROM NhanVien WHERE maNhanVien=? AND conLamViec=1 AND chucVu IN ('BAC_SI','LE_TAN','QUAN_LY')",nv);
            if(role==null) throw new IllegalArgumentException("Chọn nhân viên đang làm việc.");
            Sql.update(c,"INSERT LichLam(maNhanVien,ngay,ca,ghiChu,maPhong) VALUES(?,?,?,?,?)",nv,ngay,ca,note,"BAC_SI".equals(role)?phong:null); return null;
        });
    }
    public static Sql.Grid lichHen(SessionContext s,LocalDate ngay) {
        return lichHen(s,ngay,ngay);
    }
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
    /** Status changes do not silently rewrite the appointment time or create a visit. */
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
    public static void hen(SessionContext s,String id,String bn,String bs,LocalDateTime dau,LocalDateTime cuoi,String note) {
        hen(s,id,bn,bs,dau,cuoi,note,"Đặt lịch");
    }
    public static void hen(SessionContext s,String id,String bn,String bs,LocalDateTime dau,LocalDateTime cuoi,String note,String tt) {
        hen(s,id,bn,bs,dau,cuoi,note,tt,null);
    }
    public static void henTaiKhamCoGio(SessionContext s,String phieu,String bs,LocalDateTime dau,LocalDateTime cuoi,String note) {
        var p=KhamBenh_BUS.layPhieuCuaToi(s,phieu);
        hen(s,null,p.getMaBenhNhan(),bs,dau,cuoi,note,"Đặt lịch",phieu);
    }
    private static void hen(SessionContext s,String id,String bn,String bs,LocalDateTime dau,LocalDateTime cuoi,String note,String tt,String phieu) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.BAC_SI);
        if(s.getChucVu()==ChucVu.BAC_SI) {
            KhamBenh_BUS.kiemTraBenhNhan(s,bn);
            if(id!=null || !tt.equals("Đặt lịch")) throw new IllegalArgumentException("Bác sĩ chỉ tạo lịch tái khám cho bệnh nhân đã tiếp nhận.");
        }
        if(!Set.of("Đặt lịch","Đặt lịch trước","Đã tới quầy").contains(tt)) throw new IllegalArgumentException("Chọn trạng thái hẹn.");
        boolean truoc=tt.equals("Đặt lịch trước");
        String status=tt.equals("Đã tới quầy")?"DA_DEN":"DA_HEN";
        if(status.equals("DA_DEN") && !dau.toLocalDate().equals(LocalDate.now())) throw new IllegalArgumentException("Chỉ ghi nhận tới quầy trong ngày hẹn.");
        if(!cuoi.isAfter(dau) || !cuoi.toLocalDate().equals(dau.toLocalDate())) throw new IllegalArgumentException("Giờ kết thúc phải sau giờ bắt đầu trong cùng ngày.");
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
            if(target==null) Sql.update(c,"INSERT LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,ghiChu,datTruoc,trangThai,phieuChiDinh) VALUES(?,?,?,?,?,?,?,?,?)",
                    BoDem_DAO.layMaMoi(c,"LH",LocalDate.now()),bn,bs,dau,cuoi,note,truoc,status,phieu);
            else if(Sql.update(c,"UPDATE LichHen SET maBenhNhan=?,maBacSi=?,batDau=?,ketThuc=?,ghiChu=?,choGio=0,datTruoc=?,trangThai=? WHERE maLich=? AND maPhieuKham IS NULL AND trangThai IN ('DA_HEN','DA_DEN') AND (phieuChiDinh IS NULL OR maBenhNhan=?)",bn,bs,dau,cuoi,note,truoc,status,target,bn)!=1)
                throw new IllegalStateException("Chỉ sửa lịch đang hẹn.");
            if(phieu!=null) Sql.update(c,"UPDATE PhieuKham SET ngayHenTiep=? WHERE maPhieuKham=?",dau.toLocalDate(),phieu);
            return null;
        });
    }
    public static void dongHen(SessionContext s,String id,String tt) {
        leTan(s);
        if(!Set.of("DA_HUY","VANG_MAT").contains(tt)) throw new IllegalArgumentException("Trạng thái lịch không hợp lệ.");
        if(Sql.transaction(c->Sql.update(c,"UPDATE LichHen SET trangThai=? WHERE maLich=? AND maPhieuKham IS NULL AND trangThai='DA_HEN'",tt,id))!=1)
            throw new IllegalStateException("Lịch hẹn đã được xử lý.");
    }

    private static boolean coCa(java.sql.Connection c,String bs,LocalDateTime dau,LocalDateTime cuoi) throws java.sql.SQLException {
        if (!dau.toLocalDate().equals(cuoi.toLocalDate())) return false;
        String ca = TiepNhan_BUS.caLuc(dau.toLocalTime());
        if (!ca.equals(TiepNhan_BUS.caLuc(cuoi.minusNanos(1).toLocalTime()))) return false;
        return Sql.one(c,"SELECT maNhanVien FROM LichLam WHERE maNhanVien=? AND ngay=? AND ca=?",bs,dau.toLocalDate(),ca) != null;
    }

    public static String kiemTraLichTrong(SessionContext s,String id,String bs,LocalDateTime dau,LocalDateTime cuoi) {
        QuyenUtil.kiemTraQuyen(s,ChucVu.LE_TAN,ChucVu.BAC_SI);
        if (!cuoi.isAfter(dau) || dau.isBefore(LocalDateTime.now())) throw new IllegalArgumentException("Chọn khung giờ hợp lệ trong tương lai.");
        return Sql.transaction(c -> goiYTrong(c,id,bs,dau,cuoi));
    }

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
    static void henTaiKham(java.sql.Connection c,PhieuKham pk,LocalDate ngay) throws java.sql.SQLException {
        String id=Sql.one(c,"SELECT maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE phieuChiDinh=?",pk.getMaPhieuKham());
        if(id!=null) {
            if(ngay==null) Sql.update(c,"DELETE LichHen WHERE maLich=? AND choGio=1 AND trangThai='DA_HEN' AND maPhieuKham IS NULL",id);
            else Sql.update(c,"UPDATE LichHen SET batDau=?,ketThuc=? WHERE maLich=? AND choGio=1 AND trangThai='DA_HEN' AND maPhieuKham IS NULL",ngay.atStartOfDay(),ngay.atStartOfDay().plusMinutes(1),id);
        } else if(ngay!=null) {
            String cu=Sql.one(c,"SELECT TOP 1 maLich FROM LichHen WITH(UPDLOCK,HOLDLOCK) WHERE phieuChiDinh IS NULL AND maBenhNhan=? AND maBacSi=? AND CAST(batDau AS date)=? AND trangThai='DA_HEN' ORDER BY batDau,maLich",pk.getMaBenhNhan(),pk.getMaNhanVien(),ngay);
            if(cu!=null) Sql.update(c,"UPDATE LichHen SET phieuChiDinh=? WHERE maLich=?",pk.getMaPhieuKham(),cu);
            else Sql.update(c,"INSERT LichHen(maLich,maBenhNhan,maBacSi,batDau,ketThuc,ghiChu,phieuChiDinh,choGio) VALUES(?,?,?,?,?,N'Tái khám',?,1)",
                    BoDem_DAO.layMaMoi(c,"LH",LocalDate.now()),pk.getMaBenhNhan(),pk.getMaNhanVien(),ngay.atStartOfDay(),ngay.atStartOfDay().plusMinutes(1),pk.getMaPhieuKham());
        }
    }
    public static Sql.Grid hang(SessionContext s) {
        quanLy(s); return Sql.read("SELECT maHangHoa [Mã],tenHangHoa [Hàng hóa],donViTinh [ĐVT],soLuongTon [Tồn],loai [Loại],giaNhap [Giá nhập] FROM HangHoa ORDER BY tenHangHoa");
    }
    public record DongNhap(String hang,String loai,int sl,BigDecimal gia) {}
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
    public static void chi(SessionContext s,LocalDate ngay,String lyDo,BigDecimal tien) {
        quanLy(s);
        if(lyDo.isBlank() || tien.signum()<=0 || tien.scale()>2) throw new IllegalArgumentException("Nhập lý do và số tiền chi hợp lệ.");
        Sql.transaction(c->Sql.update(c,"INSERT PhieuChi VALUES(?,?,?,?,?)",BoDem_DAO.layMaMoi(c,"PC",LocalDate.now()),ngay,lyDo,tien,s.getMaNhanVien()));
    }
    private static final String CHI="""
        SELECT p.ngay,p.maPhieu,p.nhaCungCap noiDung,SUM(d.soLuong*d.donGia) tien FROM PhieuNhap p JOIN DongNhap d ON d.maPhieu=p.maPhieu GROUP BY p.ngay,p.maPhieu,p.nhaCungCap
        UNION ALL SELECT ngay,maPhieu,noiDung,soTien FROM PhieuChi
        """;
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
